package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Reúne el contexto que AptiaDoc AI entrega al modelo. Solo incluye datos de la
 * academia del usuario y del alcance de su rol, y omite los datos personales que
 * no aportan a la respuesta: nunca se envían contraseñas, cédulas, teléfonos,
 * direcciones, correos ni montos de pagos individuales. Las personas se nombran
 * solo por su nombre de pila.
 */
@Service
public class AptiaDocContextoService {

    private static final int MAX_BASE_CONOCIMIENTO = 12_000;
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EntityManager em;

    public AptiaDocContextoService(EntityManager em) {
        this.em = em;
    }

    // ------------------------------------------------------------------ panel

    @Transactional(readOnly = true)
    public String contextoPanel(AcademiaContextService.ContextoAcademia ctx) {
        Integer a = ctx.academia().getIdAcademia();
        StringBuilder sb = new StringBuilder();
        sb.append("ACADEMIA: ").append(ctx.academia().getNombreAcademia()).append('\n');
        sb.append("USUARIO: ").append(nombreDePila(ctx.usuario())).append(" (rol: ").append(rolPrincipal(ctx)).append(")\n");
        sb.append("FECHA DE HOY: ").append(LocalDate.now().format(F)).append("\n\n");

        if (tiene(ctx, "ESTUDIANTE")) sb.append(contextoEstudiante(ctx.usuario().getIdUsuario(), a));
        else if (tiene(ctx, "PROFESOR")) sb.append(contextoProfesor(ctx.usuario().getIdUsuario(), a));
        else if (tiene(ctx, "ADMIN", "SECRETARIA")) sb.append(contextoGestion(a));

        sb.append(avisos(a, ctx));
        sb.append(baseConocimiento(a, false));      // información propia de la academia
        sb.append(baseConocimiento(null, false));   // guías y reglas generales de la plataforma
        return sb.toString();
    }

    private String contextoEstudiante(Integer idUsuario, Integer a) {
        StringBuilder sb = new StringBuilder("CURSOS DEL ESTUDIANTE:\n");
        List<Estudiante> est = em.createQuery("select e from Estudiante e where e.idUsuario = :u", Estudiante.class)
                .setParameter("u", idUsuario).setMaxResults(1).getResultList();
        if (est.isEmpty()) return sb.append("- No tiene un perfil de estudiante registrado.\n\n").toString();
        Integer e = est.get(0).getIdEstudiante();
        List<Curso> cursos = em.createQuery("select m.curso from Matricula m where m.estudiante.idEstudiante = :e "
                        + "and m.curso.academia.idAcademia = :a", Curso.class)
                .setParameter("e", e).setParameter("a", a).getResultList();
        if (cursos.isEmpty()) sb.append("- No está inscrito en ningún curso.\n");
        for (Curso c : cursos) {
            sb.append("- ").append(descripcionCurso(c)).append('\n');
            double suma = 0, peso = 0;
            for (Object[] f : em.createQuery("select ev.nombreEvaluacion, ev.porcentaje, ev.fechaEvaluacion, "
                            + "(select ca.nota from Calificacion ca where ca.evaluacion = ev and ca.estudiante.idEstudiante = :e) "
                            + "from Evaluacion ev where ev.curso.idCurso = :c order by ev.fechaEvaluacion", Object[].class)
                    .setParameter("e", e).setParameter("c", c.getIdCurso()).getResultList()) {
                Double nota = (Double) f[3];
                Double pct = (Double) f[1];
                sb.append("    Evaluación: ").append(f[0]).append(" (").append(num(pct)).append("%");
                if (f[2] != null) sb.append(", ").append(((LocalDate) f[2]).format(F));
                sb.append("): ").append(nota == null ? "sin nota" : num(nota)).append('\n');
                if (nota != null && pct != null) { suma += nota * pct; peso += pct; }
            }
            if (peso > 0) sb.append("    Promedio ponderado actual: ").append(num(suma / peso)).append(" (aprobación: 70)\n");
            Map<String, Long> asis = new TreeMap<>();
            for (Object[] f : em.createQuery("select a.estado, count(a) from Asistencia a where a.estudiante.idEstudiante = :e "
                            + "and a.curso.idCurso = :c group by a.estado", Object[].class)
                    .setParameter("e", e).setParameter("c", c.getIdCurso()).getResultList()) {
                asis.put(String.valueOf(f[0]), (Long) f[1]);
            }
            if (!asis.isEmpty()) sb.append("    Asistencia: ").append(asis).append('\n');
            sb.append(tareasYMateriales(c.getIdCurso()));
        }
        return sb.append('\n').toString();
    }

    private String contextoProfesor(Integer idUsuario, Integer a) {
        StringBuilder sb = new StringBuilder("CURSOS QUE IMPARTE EL PROFESOR:\n");
        List<Curso> cursos = em.createQuery("select c from Curso c where c.profesor.idUsuario = :u "
                        + "and c.academia.idAcademia = :a order by c.nombreCurso", Curso.class)
                .setParameter("u", idUsuario).setParameter("a", a).getResultList();
        if (cursos.isEmpty()) sb.append("- No tiene cursos asignados.\n");
        for (Curso c : cursos) {
            Long inscritos = em.createQuery("select count(m) from Matricula m where m.curso.idCurso = :c", Long.class)
                    .setParameter("c", c.getIdCurso()).getSingleResult();
            sb.append("- ").append(descripcionCurso(c)).append(" · estudiantes inscritos: ").append(inscritos).append('\n');
            List<String> evals = new ArrayList<>();
            for (Object[] f : em.createQuery("select ev.nombreEvaluacion, ev.porcentaje from Evaluacion ev "
                    + "where ev.curso.idCurso = :c order by ev.fechaEvaluacion", Object[].class).setParameter("c", c.getIdCurso()).getResultList()) {
                evals.add(f[0] + " (" + num((Double) f[1]) + "%)");
            }
            if (!evals.isEmpty()) sb.append("    Evaluaciones: ").append(String.join(", ", evals)).append('\n');
            // Promedio ponderado por estudiante; solo se nombran por su nombre de pila los que están en riesgo.
            Map<Integer, double[]> prom = new HashMap<>();
            Map<Integer, String> nombres = new HashMap<>();
            for (Object[] f : em.createQuery("select ca.estudiante.idEstudiante, u.nombre, ca.nota, ca.evaluacion.porcentaje "
                            + "from Calificacion ca, Usuario u where u.idUsuario = ca.estudiante.idUsuario "
                            + "and ca.evaluacion.curso.idCurso = :c", Object[].class)
                    .setParameter("c", c.getIdCurso()).getResultList()) {
                if (f[2] == null || f[3] == null) continue;
                double[] v = prom.computeIfAbsent((Integer) f[0], k -> new double[2]);
                v[0] += (Double) f[2] * (Double) f[3]; v[1] += (Double) f[3];
                nombres.put((Integer) f[0], primeraPalabra((String) f[1]));
            }
            if (!prom.isEmpty()) {
                double total = 0; List<String> riesgo = new ArrayList<>();
                for (var en : prom.entrySet()) {
                    double p = en.getValue()[0] / en.getValue()[1];
                    total += p;
                    if (p < 70) riesgo.add(nombres.get(en.getKey()) + " (" + num(p) + ")");
                }
                sb.append("    Promedio del grupo: ").append(num(total / prom.size())).append('\n');
                sb.append("    Estudiantes por debajo de 70: ").append(riesgo.isEmpty() ? "ninguno" : String.join(", ", riesgo)).append('\n');
            }
            sb.append(tareasYMateriales(c.getIdCurso()));
        }
        return sb.append('\n').toString();
    }

    private String contextoGestion(Integer a) {
        StringBuilder sb = new StringBuilder("RESUMEN OPERATIVO DE LA ACADEMIA:\n");
        Long estudiantes = em.createQuery("select count(e) from Estudiante e, Usuario u where u.idUsuario = e.idUsuario "
                + "and u.academia.idAcademia = :a", Long.class).setParameter("a", a).getSingleResult();
        Long profesores = em.createQuery("select count(p) from Profesor p where p.academia.idAcademia = :a and p.estado = true", Long.class)
                .setParameter("a", a).getSingleResult();
        Long pendientes = em.createQuery("select count(p) from Pago p, Usuario u where u.idUsuario = p.estudiante.idUsuario "
                + "and u.academia.idAcademia = :a and upper(p.estado) = 'PENDIENTE'", Long.class).setParameter("a", a).getSingleResult();
        sb.append("- Estudiantes: ").append(estudiantes).append(" · profesores activos: ").append(profesores)
                .append(" · pagos pendientes: ").append(pendientes).append('\n');
        sb.append("CURSOS:\n");
        for (Curso c : em.createQuery("select c from Curso c where c.academia.idAcademia = :a order by c.nombreCurso", Curso.class)
                .setParameter("a", a).setMaxResults(40).getResultList()) {
            Long inscritos = em.createQuery("select count(m) from Matricula m where m.curso.idCurso = :c", Long.class)
                    .setParameter("c", c.getIdCurso()).getSingleResult();
            sb.append("- ").append(descripcionCurso(c)).append(" · inscritos: ").append(inscritos).append('\n');
        }
        return sb.append('\n').toString();
    }

    private String tareasYMateriales(Integer idCurso) {
        StringBuilder sb = new StringBuilder();
        List<Tarea> tareas = em.createQuery("select t from Tarea t where t.curso.idCurso = :c order by t.fechaEntrega desc", Tarea.class)
                .setParameter("c", idCurso).setMaxResults(8).getResultList();
        for (Tarea t : tareas) {
            sb.append("    Tarea: ").append(t.getTitulo());
            if (t.getFechaEntrega() != null) sb.append(" (entrega ").append(t.getFechaEntrega().format(F)).append(')');
            if (t.getEstado() != null) sb.append(" [").append(t.getEstado()).append(']');
            sb.append('\n');
        }
        List<String> materiales = em.createQuery("select m.titulo from Material m where m.curso.idCurso = :c order by m.fechaPublicacion desc", String.class)
                .setParameter("c", idCurso).setMaxResults(8).getResultList();
        if (!materiales.isEmpty()) sb.append("    Materiales: ").append(String.join("; ", materiales)).append('\n');
        return sb.toString();
    }

    private String avisos(Integer a, AcademiaContextService.ContextoAcademia ctx) {
        List<Aviso> avisos = em.createQuery("select v from Aviso v where v.academia.idAcademia = :a and v.activo = true "
                        + "order by v.fechaPublicacion desc", Aviso.class)
                .setParameter("a", a).setMaxResults(10).getResultList();
        StringBuilder sb = new StringBuilder();
        String rol = rolPrincipal(ctx);
        for (Aviso v : avisos) {
            String dirigido = v.getDirigidoA() == null ? "TODOS" : v.getDirigidoA().toUpperCase();
            if (!"TODOS".equals(dirigido) && !dirigido.contains(rol)) continue;
            if (sb.isEmpty()) sb.append("AVISOS RECIENTES DE LA ACADEMIA:\n");
            sb.append("- ").append(v.getTitulo()).append(": ").append(recortar(v.getContenido(), 300)).append('\n');
            if (sb.length() > 2500) break;
        }
        return sb.isEmpty() ? "" : sb.append('\n').toString();
    }

    // ------------------------------------------------------------------ portal público

    @Transactional(readOnly = true)
    public String contextoPublico() {
        StringBuilder sb = new StringBuilder();
        sb.append("PLATAFORMA: AcademiaIdiomas Enterprise, software como servicio para academias de idiomas.\n");
        sb.append("FUNCIONES: gestión de estudiantes, profesores y candidatos; cursos por idioma y nivel MCER (A1 a C2); ")
                .append("inscripciones y pagos; calificaciones y asistencia; aulas virtuales; mensajería y avisos; reportes; ")
                .append("portal del estudiante; asistente de inteligencia artificial AptiaDoc AI.\n");
        sb.append("REGISTRO: la academia se registra en línea en /registro en cuatro pasos (institución, propietario, plan y activación).\n\n");
        sb.append("PLANES:\n");
        for (Plan p : em.createQuery("select p from Plan p where p.activo = true order by p.orden", Plan.class).getResultList()) {
            sb.append("- ").append(p.getNombre()).append(": RD$ ").append(p.getPrecioMensual().stripTrailingZeros().toPlainString())
                    .append(" al mes. ").append(p.getDescripcion() == null ? "" : p.getDescripcion());
            if (p.getCaracteristicas() != null) sb.append(" Incluye: ").append(p.getCaracteristicas().replace("|", "; ")).append('.');
            sb.append('\n');
        }
        sb.append('\n').append(baseConocimiento(null, true));
        return sb.toString();
    }

    // ------------------------------------------------------------------ base de conocimiento

    /** Base de conocimiento: de la academia (panel) o de la plataforma (portal público, solo entradas públicas). */
    private String baseConocimiento(Integer a, boolean soloPublicas) {
        String jpql = a == null
                ? "select b from IaBaseConocimiento b where b.academia is null and b.activo = true" + (soloPublicas ? " and b.publico = true" : "")
                : "select b from IaBaseConocimiento b where b.academia.idAcademia = :a and b.activo = true";
        var q = em.createQuery(jpql + " order by b.fechaActualizacion desc", IaBaseConocimiento.class);
        if (a != null) q.setParameter("a", a);
        StringBuilder sb = new StringBuilder();
        for (IaBaseConocimiento b : q.getResultList()) {
            if (sb.isEmpty()) sb.append(a == null ? "INFORMACIÓN INSTITUCIONAL DE LA PLATAFORMA:\n" : "INFORMACIÓN INSTITUCIONAL DE LA ACADEMIA:\n");
            sb.append("## ").append(b.getTitulo()).append('\n').append(b.getContenido().trim()).append("\n\n");
            if (sb.length() > MAX_BASE_CONOCIMIENTO) { sb.setLength(MAX_BASE_CONOCIMIENTO); sb.append("\n[...]\n"); break; }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ utilidades

    private String descripcionCurso(Curso c) {
        StringBuilder sb = new StringBuilder(c.getNombreCurso());
        if (c.getIdioma() != null) sb.append(" · ").append(c.getIdioma().getNombreIdioma());
        if (c.getNivel() != null) sb.append(" ").append(c.getNivel().getNombreNivel());
        if (c.getProfesor() != null && c.getProfesor().getIdUsuario() != null) {
            Usuario u = em.find(Usuario.class, c.getProfesor().getIdUsuario());
            if (u != null) sb.append(" · profesor(a): ").append(nombreDePila(u));
        }
        if (c.getFechaInicio() != null && c.getFechaFin() != null) {
            sb.append(" · del ").append(c.getFechaInicio().format(F)).append(" al ").append(c.getFechaFin().format(F));
        }
        return sb.toString();
    }

    static String rolPrincipal(AcademiaContextService.ContextoAcademia ctx) {
        for (String r : List.of("ADMIN", "SECRETARIA", "PROFESOR", "ESTUDIANTE")) if (tiene(ctx, r)) return r;
        return "USUARIO";
    }

    static boolean tiene(AcademiaContextService.ContextoAcademia ctx, String... roles) {
        for (String r : roles) for (String p : ctx.roles()) if (p.equalsIgnoreCase(r)) return true;
        return false;
    }

    private static String nombreDePila(Usuario u) { return primeraPalabra(u.getNombre()); }

    private static String primeraPalabra(String s) {
        if (s == null || s.isBlank()) return "usuario";
        return s.trim().split("\\s+")[0];
    }

    private static String num(Double d) {
        if (d == null) return "-";
        return d % 1 == 0 ? String.valueOf(d.intValue()) : String.format(Locale.US, "%.1f", d);
    }

    private static String num(double d) { return num(Double.valueOf(d)); }

    private static String recortar(String s, int max) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }
}
