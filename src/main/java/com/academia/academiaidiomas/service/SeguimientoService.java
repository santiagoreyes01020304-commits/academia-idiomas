package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.*;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Seguimiento académico: evaluaciones, calificaciones y asistencia por curso.
 * <ul>
 *   <li>ADMIN y SECRETARIA consultan todos los cursos de la academia.</li>
 *   <li>El PROFESOR consulta y edita solo los cursos que tiene asignados.</li>
 *   <li>El ESTUDIANTE consulta únicamente su propio progreso.</li>
 * </ul>
 * La nota mínima de aprobación es 70 sobre 100.
 */
@Service
@Transactional
public class SeguimientoService extends ServicioAcademiaBase {

    public static final double NOTA_APROBACION = 70.0;
    private static final Set<String> ESTADOS_ASISTENCIA = Set.of("PRESENTE", "AUSENTE", "TARDE", "JUSTIFICADO");

    private final ComunicacionService comunicacion;

    public SeguimientoService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em,
                              ComunicacionService comunicacion) {
        super(ctx, auditoria, em);
        this.comunicacion = comunicacion;
    }

    @Override
    protected String modulo() {
        return "SEGUIMIENTO";
    }

    // =====================================================
    // Cursos visibles
    // =====================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> cursos() {
        var ctx = contexto();
        List<Curso> cursos = cursosVisibles(ctx);
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Curso c : cursos) {
            Map<String, Object> m = datosCurso(c);
            m.put("estudiantes", estudiantesDelCurso(c).size());
            m.put("evaluaciones", evaluaciones(c).size());
            m.put("puedeEditar", puedeEditar(ctx, c));
            lista.add(m);
        }
        return lista;
    }

    // =====================================================
    // Detalle de un curso (planilla de calificaciones)
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> detalle(Integer idCurso) {
        var ctx = contexto();
        Curso curso = cursoVisible(ctx, idCurso);
        if (soloEstudiante(ctx)) {
            throw error(HttpStatus.FORBIDDEN, "Consulta tu progreso desde el portal del estudiante");
        }
        return construirDetalle(curso, null, puedeEditar(ctx, curso));
    }

    /** Construye la planilla. Si soloEstudiante no es null, filtra a ese estudiante. */
    Map<String, Object> construirDetalle(Curso curso, Integer soloEstudiante, boolean puedeEditar) {
        List<Evaluacion> evaluaciones = evaluaciones(curso);
        List<Object[]> estudiantes = estudiantesDelCurso(curso);

        Map<String, Double> notas = new HashMap<>();
        Map<String, String> observaciones = new HashMap<>();
        if (!evaluaciones.isEmpty()) {
            for (Calificacion cal : em.createQuery("select c from Calificacion c where c.evaluacion.curso.idCurso = :c", Calificacion.class)
                    .setParameter("c", curso.getIdCurso()).getResultList()) {
                String clave = cal.getEstudiante().getIdEstudiante() + ":" + cal.getEvaluacion().getIdEvaluacion();
                notas.put(clave, cal.getNota());
                if (cal.getObservacion() != null) observaciones.put(clave, cal.getObservacion());
            }
        }
        Map<Integer, int[]> asistencia = conteoAsistencia(curso);

        double porcentajeTotal = evaluaciones.stream().mapToDouble(e -> e.getPorcentaje() == null ? 0 : e.getPorcentaje()).sum();
        List<Map<String, Object>> filas = new ArrayList<>();
        double sumaPromedios = 0;
        int conPromedio = 0, aprobados = 0, enRiesgo = 0;
        double sumaAsistencia = 0;
        int conAsistencia = 0;

        for (Object[] fila : estudiantes) {
            Estudiante e = (Estudiante) fila[0];
            Usuario u = (Usuario) fila[1];
            if (soloEstudiante != null && !soloEstudiante.equals(e.getIdEstudiante())) continue;

            Map<String, Object> notasEstudiante = new LinkedHashMap<>();
            Map<String, Object> obsEstudiante = new LinkedHashMap<>();
            double ponderado = 0, porcentajeCalificado = 0;
            for (Evaluacion ev : evaluaciones) {
                String clave = e.getIdEstudiante() + ":" + ev.getIdEvaluacion();
                Double nota = notas.get(clave);
                notasEstudiante.put(String.valueOf(ev.getIdEvaluacion()), nota);
                if (observaciones.containsKey(clave)) obsEstudiante.put(String.valueOf(ev.getIdEvaluacion()), observaciones.get(clave));
                if (nota != null) {
                    double p = ev.getPorcentaje() == null ? 0 : ev.getPorcentaje();
                    ponderado += nota * p;
                    porcentajeCalificado += p;
                }
            }
            Double promedio = porcentajeCalificado > 0 ? redondear(ponderado / porcentajeCalificado) : null;
            double acumulado = redondear(ponderado / 100.0);
            boolean completo = porcentajeTotal >= 99.99 && porcentajeCalificado >= 99.99;
            String estado;
            if (promedio == null) estado = "SIN_NOTAS";
            else if (completo) estado = promedio >= NOTA_APROBACION ? "APROBADO" : "REPROBADO";
            else estado = promedio >= NOTA_APROBACION ? "EN_CURSO" : "EN_RIESGO";

            int[] a = asistencia.getOrDefault(e.getIdEstudiante(), new int[]{0, 0});
            Double porcentajeAsistencia = a[1] > 0 ? redondear(a[0] * 100.0 / a[1]) : null;

            Map<String, Object> f = new LinkedHashMap<>();
            f.put("idEstudiante", e.getIdEstudiante());
            f.put("nombre", nombreCompleto(u));
            f.put("correo", u.getCorreo());
            f.put("notas", notasEstudiante);
            f.put("observaciones", obsEstudiante);
            f.put("promedio", promedio);
            f.put("acumulado", acumulado);
            f.put("asistencia", porcentajeAsistencia);
            f.put("clases", a[1]);
            f.put("estado", estado);
            filas.add(f);

            if (promedio != null) {
                sumaPromedios += promedio;
                conPromedio++;
                if (promedio >= NOTA_APROBACION) aprobados++; else enRiesgo++;
            }
            if (porcentajeAsistencia != null) {
                sumaAsistencia += porcentajeAsistencia;
                conAsistencia++;
            }
        }

        List<Map<String, Object>> evals = new ArrayList<>();
        for (Evaluacion ev : evaluaciones) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idEvaluacion", ev.getIdEvaluacion());
            m.put("nombreEvaluacion", ev.getNombreEvaluacion());
            m.put("descripcion", ev.getDescripcion());
            m.put("fechaEvaluacion", ev.getFechaEvaluacion());
            m.put("porcentaje", ev.getPorcentaje());
            evals.add(m);
        }

        Map<String, Object> resumen = new LinkedHashMap<>();
        resumen.put("promedioCurso", conPromedio > 0 ? redondear(sumaPromedios / conPromedio) : null);
        resumen.put("aprobados", aprobados);
        resumen.put("enRiesgo", enRiesgo);
        resumen.put("asistenciaPromedio", conAsistencia > 0 ? redondear(sumaAsistencia / conAsistencia) : null);
        resumen.put("porcentajeAsignado", redondear(porcentajeTotal));
        resumen.put("notaAprobacion", NOTA_APROBACION);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("curso", datosCurso(curso));
        r.put("puedeEditar", puedeEditar);
        r.put("evaluaciones", evals);
        r.put("estudiantes", filas);
        r.put("resumen", resumen);
        return r;
    }

    // =====================================================
    // Evaluaciones
    // =====================================================

    public Map<String, Object> guardarEvaluacion(Integer idCurso, Integer idEvaluacion, Map<String, Object> datos) {
        var ctx = contexto();
        Curso curso = cursoEditable(ctx, idCurso);
        String nombre = requerido(datos.get("nombreEvaluacion"), "Nombre de la evaluación", 100);
        Double porcentaje = decimal(datos.get("porcentaje"));
        if (porcentaje == null || porcentaje <= 0 || porcentaje > 100) {
            throw error(HttpStatus.BAD_REQUEST, "El porcentaje debe estar entre 1 y 100");
        }
        double otros = evaluaciones(curso).stream()
                .filter(e -> !e.getIdEvaluacion().equals(idEvaluacion))
                .mapToDouble(e -> e.getPorcentaje() == null ? 0 : e.getPorcentaje()).sum();
        if (otros + porcentaje > 100.0001) {
            throw error(HttpStatus.CONFLICT, "La suma de porcentajes no puede superar 100 % (disponible: " + redondear(100 - otros) + " %)");
        }

        Evaluacion ev;
        if (idEvaluacion == null) {
            ev = new Evaluacion();
            ev.setCurso(curso);
        } else {
            ev = em.find(Evaluacion.class, idEvaluacion);
            if (ev == null || !ev.getCurso().getIdCurso().equals(curso.getIdCurso())) {
                throw error(HttpStatus.NOT_FOUND, "Evaluación no encontrada");
            }
        }
        ev.setNombreEvaluacion(nombre);
        ev.setDescripcion(texto(datos.get("descripcion")));
        ev.setPorcentaje(porcentaje);
        String fecha = texto(datos.get("fechaEvaluacion"));
        ev.setFechaEvaluacion(fecha == null ? null : fecha(fecha));
        if (idEvaluacion == null) em.persist(ev);

        auditar(ctx.usuario(), idEvaluacion == null ? "CREAR" : "ACTUALIZAR",
                "Evaluación «" + nombre + "» (" + porcentaje + " %) en " + curso.getNombreCurso());
        return Map.of("idEvaluacion", ev.getIdEvaluacion());
    }

    public void eliminarEvaluacion(Integer idCurso, Integer idEvaluacion) {
        var ctx = contexto();
        Curso curso = cursoEditable(ctx, idCurso);
        Evaluacion ev = em.find(Evaluacion.class, idEvaluacion);
        if (ev == null || !ev.getCurso().getIdCurso().equals(curso.getIdCurso())) {
            throw error(HttpStatus.NOT_FOUND, "Evaluación no encontrada");
        }
        em.createQuery("delete from Calificacion c where c.evaluacion.idEvaluacion = :e").setParameter("e", idEvaluacion).executeUpdate();
        em.remove(ev);
        auditar(ctx.usuario(), "ELIMINAR", "Evaluación eliminada: " + ev.getNombreEvaluacion() + " en " + curso.getNombreCurso());
    }

    // =====================================================
    // Calificaciones
    // =====================================================

    @SuppressWarnings("unchecked")
    public Map<String, Object> guardarCalificaciones(Integer idCurso, Map<String, Object> datos) {
        var ctx = contexto();
        Curso curso = cursoEditable(ctx, idCurso);
        if (!(datos.get("calificaciones") instanceof List<?> lista)) {
            throw error(HttpStatus.BAD_REQUEST, "No se recibieron calificaciones");
        }
        Map<Integer, Evaluacion> evals = new HashMap<>();
        for (Evaluacion e : evaluaciones(curso)) evals.put(e.getIdEvaluacion(), e);
        Map<Integer, Object[]> estudiantes = new HashMap<>();
        for (Object[] fila : estudiantesDelCurso(curso)) estudiantes.put(((Estudiante) fila[0]).getIdEstudiante(), fila);

        Map<String, Calificacion> existentes = new HashMap<>();
        for (Calificacion c : em.createQuery("select c from Calificacion c where c.evaluacion.curso.idCurso = :c", Calificacion.class)
                .setParameter("c", curso.getIdCurso()).getResultList()) {
            existentes.put(c.getEstudiante().getIdEstudiante() + ":" + c.getEvaluacion().getIdEvaluacion(), c);
        }

        int guardadas = 0;
        Set<Integer> notificar = new HashSet<>();
        for (Object o : lista) {
            if (!(o instanceof Map<?, ?> item)) continue;
            Map<String, Object> c = (Map<String, Object>) item;
            Integer idEst = entero(c.get("idEstudiante"));
            Integer idEval = entero(c.get("idEvaluacion"));
            Evaluacion ev = evals.get(idEval);
            Object[] est = estudiantes.get(idEst);
            if (ev == null || est == null) {
                throw error(HttpStatus.BAD_REQUEST, "La calificación no corresponde a un estudiante o evaluación del curso");
            }
            Double nota = decimal(c.get("nota"));
            String clave = idEst + ":" + idEval;
            Calificacion cal = existentes.get(clave);
            if (nota == null) {
                if (cal != null) { em.remove(cal); guardadas++; }
                continue;
            }
            if (nota < 0 || nota > 100) throw error(HttpStatus.BAD_REQUEST, "Las notas deben estar entre 0 y 100");
            nota = redondear(nota);
            String obs = texto(c.get("observacion"));
            if (obs != null && obs.length() > 250) obs = obs.substring(0, 250);
            if (cal == null) {
                cal = new Calificacion();
                cal.setEstudiante((Estudiante) est[0]);
                cal.setEvaluacion(ev);
                cal.setNota(nota);
                cal.setObservacion(obs);
                em.persist(cal);
                notificar.add(idEst);
                guardadas++;
            } else if (!Objects.equals(cal.getNota(), nota) || !Objects.equals(cal.getObservacion(), obs)) {
                cal.setNota(nota);
                cal.setObservacion(obs);
                notificar.add(idEst);
                guardadas++;
            }
        }
        for (Integer idEst : notificar) {
            Usuario u = (Usuario) estudiantes.get(idEst)[1];
            comunicacion.notificar(ctx.academia(), u, "CALIFICACION", "Calificaciones actualizadas",
                    "Hay nuevas calificaciones en " + curso.getNombreCurso(), "/portal");
        }
        if (guardadas > 0) {
            auditar(ctx.usuario(), "ACTUALIZAR", guardadas + " calificaciones registradas en " + curso.getNombreCurso());
        }
        return Map.of("guardadas", guardadas);
    }

    // =====================================================
    // Asistencia
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> asistencia(Integer idCurso, String fechaTexto) {
        var ctx = contexto();
        Curso curso = cursoVisible(ctx, idCurso);
        if (soloEstudiante(ctx)) throw error(HttpStatus.FORBIDDEN, "Consulta tu asistencia desde el portal del estudiante");
        LocalDate fecha = fechaTexto == null || fechaTexto.isBlank() ? LocalDate.now() : fecha(fechaTexto);

        Map<Integer, Asistencia> delDia = new HashMap<>();
        for (Asistencia a : em.createQuery("select a from Asistencia a where a.curso.idCurso = :c and a.fecha = :f", Asistencia.class)
                .setParameter("c", curso.getIdCurso()).setParameter("f", fecha).getResultList()) {
            delDia.put(a.getEstudiante().getIdEstudiante(), a);
        }
        List<Map<String, Object>> registros = new ArrayList<>();
        for (Object[] fila : estudiantesDelCurso(curso)) {
            Estudiante e = (Estudiante) fila[0];
            Asistencia a = delDia.get(e.getIdEstudiante());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("idEstudiante", e.getIdEstudiante());
            r.put("nombre", nombreCompleto((Usuario) fila[1]));
            r.put("estado", a == null ? null : a.getEstado());
            r.put("observacion", a == null ? null : a.getObservacion());
            registros.add(r);
        }

        List<Map<String, Object>> fechas = new ArrayList<>();
        for (Object[] f : em.createQuery("select a.fecha, count(a), sum(case when a.estado = 'AUSENTE' then 1 else 0 end) "
                        + "from Asistencia a where a.curso.idCurso = :c group by a.fecha order by a.fecha desc", Object[].class)
                .setParameter("c", curso.getIdCurso()).setMaxResults(30).getResultList()) {
            fechas.add(Map.of("fecha", f[0], "registros", f[1], "ausentes", f[2] == null ? 0 : f[2]));
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("curso", datosCurso(curso));
        r.put("fecha", fecha);
        r.put("puedeEditar", puedeEditar(ctx, curso));
        r.put("registros", registros);
        r.put("historial", fechas);
        return r;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> guardarAsistencia(Integer idCurso, Map<String, Object> datos) {
        var ctx = contexto();
        Curso curso = cursoEditable(ctx, idCurso);
        LocalDate fecha = fecha(requerido(datos.get("fecha"), "Fecha", 10));
        if (fecha.isAfter(LocalDate.now())) throw error(HttpStatus.BAD_REQUEST, "No se puede registrar asistencia en una fecha futura");
        if (!(datos.get("registros") instanceof List<?> lista)) throw error(HttpStatus.BAD_REQUEST, "No se recibieron registros");

        Map<Integer, Object[]> estudiantes = new HashMap<>();
        for (Object[] fila : estudiantesDelCurso(curso)) estudiantes.put(((Estudiante) fila[0]).getIdEstudiante(), fila);
        Map<Integer, Asistencia> delDia = new HashMap<>();
        for (Asistencia a : em.createQuery("select a from Asistencia a where a.curso.idCurso = :c and a.fecha = :f", Asistencia.class)
                .setParameter("c", curso.getIdCurso()).setParameter("f", fecha).getResultList()) {
            delDia.put(a.getEstudiante().getIdEstudiante(), a);
        }

        int guardados = 0, ausentes = 0;
        for (Object o : lista) {
            if (!(o instanceof Map<?, ?> item)) continue;
            Map<String, Object> r = (Map<String, Object>) item;
            Integer idEst = entero(r.get("idEstudiante"));
            Object[] est = estudiantes.get(idEst);
            if (est == null) throw error(HttpStatus.BAD_REQUEST, "Un estudiante no está inscrito en el curso");
            String estado = texto(r.get("estado"));
            if (estado == null) continue;
            estado = estado.toUpperCase();
            if (!ESTADOS_ASISTENCIA.contains(estado)) throw error(HttpStatus.BAD_REQUEST, "Estado de asistencia no válido: " + estado);
            String obs = texto(r.get("observacion"));
            Asistencia a = delDia.get(idEst);
            boolean nuevaAusencia = "AUSENTE".equals(estado) && (a == null || !"AUSENTE".equals(a.getEstado()));
            if (a == null) {
                a = new Asistencia();
                a.setEstudiante((Estudiante) est[0]);
                a.setCurso(curso);
                a.setFecha(fecha);
                a.setHora(LocalTime.now().withNano(0));
                a.setEstado(estado);
                a.setObservacion(obs);
                em.persist(a);
            } else {
                a.setEstado(estado);
                a.setObservacion(obs);
            }
            guardados++;
            if ("AUSENTE".equals(estado)) ausentes++;
            if (nuevaAusencia) {
                comunicacion.notificar(ctx.academia(), (Usuario) est[1], "ASISTENCIA", "Ausencia registrada",
                        "Se registró una ausencia el " + fecha + " en " + curso.getNombreCurso(), "/portal");
            }
        }
        auditar(ctx.usuario(), "ACTUALIZAR", "Asistencia del " + fecha + " en " + curso.getNombreCurso()
                + ": " + guardados + " registros, " + ausentes + " ausentes");
        return Map.of("guardados", guardados, "ausentes", ausentes);
    }

    // =====================================================
    // Progreso del estudiante (portal)
    // =====================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> progresoEstudiante(Integer idEstudiante) {
        List<Curso> cursos = em.createQuery("select distinct m.curso from Matricula m where m.estudiante.idEstudiante = :e "
                        + "and (m.estado is null or upper(m.estado) not in ('CANCELADA','RETIRADA'))", Curso.class)
                .setParameter("e", idEstudiante).getResultList();
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Curso c : cursos) {
            Map<String, Object> detalle = construirDetalle(c, idEstudiante, false);
            List<?> filas = (List<?>) detalle.get("estudiantes");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("curso", detalle.get("curso"));
            m.put("evaluaciones", detalle.get("evaluaciones"));
            m.put("resultado", filas.isEmpty() ? null : filas.get(0));
            m.put("historialAsistencia", em.createQuery("select a.fecha, a.estado, a.observacion from Asistencia a "
                            + "where a.curso.idCurso = :c and a.estudiante.idEstudiante = :e order by a.fecha desc", Object[].class)
                    .setParameter("c", c.getIdCurso()).setParameter("e", idEstudiante).setMaxResults(30).getResultList()
                    .stream().map(f -> {
                        Map<String, Object> x = new LinkedHashMap<>();
                        x.put("fecha", f[0]);
                        x.put("estado", f[1]);
                        x.put("observacion", f[2]);
                        return x;
                    }).toList());
            lista.add(m);
        }
        return lista;
    }

    // =====================================================
    // Apoyo
    // =====================================================

    List<Curso> cursosVisibles(AcademiaContextService.ContextoAcademia ctx) {
        Integer a = ctx.academia().getIdAcademia();
        if (tieneRol(ctx, "ADMIN", "SECRETARIA")) {
            return em.createQuery("select c from Curso c where c.academia.idAcademia = :a order by c.nombreCurso", Curso.class)
                    .setParameter("a", a).getResultList();
        }
        if (tieneRol(ctx, "PROFESOR")) {
            return em.createQuery("select c from Curso c where c.academia.idAcademia = :a and c.profesor.idUsuario = :u order by c.nombreCurso", Curso.class)
                    .setParameter("a", a).setParameter("u", ctx.usuario().getIdUsuario()).getResultList();
        }
        return em.createQuery("select distinct m.curso from Matricula m, Estudiante e where m.estudiante = e and e.idUsuario = :u "
                        + "and m.curso.academia.idAcademia = :a", Curso.class)
                .setParameter("a", a).setParameter("u", ctx.usuario().getIdUsuario()).getResultList();
    }

    private Curso cursoVisible(AcademiaContextService.ContextoAcademia ctx, Integer idCurso) {
        return cursosVisibles(ctx).stream().filter(c -> c.getIdCurso().equals(idCurso)).findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Curso no encontrado o sin acceso"));
    }

    private Curso cursoEditable(AcademiaContextService.ContextoAcademia ctx, Integer idCurso) {
        Curso curso = cursoVisible(ctx, idCurso);
        if (!puedeEditar(ctx, curso)) throw error(HttpStatus.FORBIDDEN, "Solo el profesor del curso o un administrador pueden modificarlo");
        return curso;
    }

    private static boolean puedeEditar(AcademiaContextService.ContextoAcademia ctx, Curso c) {
        if (tieneRol(ctx, "ADMIN")) return true;
        return tieneRol(ctx, "PROFESOR") && c.getProfesor() != null
                && ctx.usuario().getIdUsuario().equals(c.getProfesor().getIdUsuario());
    }

    private static boolean soloEstudiante(AcademiaContextService.ContextoAcademia ctx) {
        return !tieneRol(ctx, "ADMIN", "SECRETARIA", "PROFESOR");
    }

    private List<Evaluacion> evaluaciones(Curso c) {
        return em.createQuery("select e from Evaluacion e where e.curso.idCurso = :c order by e.fechaEvaluacion, e.idEvaluacion", Evaluacion.class)
                .setParameter("c", c.getIdCurso()).getResultList();
    }

    /** Pares [Estudiante, Usuario] inscritos en el curso (excluye inscripciones canceladas o retiradas). */
    List<Object[]> estudiantesDelCurso(Curso c) {
        return em.createQuery("select distinct e, u from Matricula m join m.estudiante e, Usuario u where u.idUsuario = e.idUsuario "
                        + "and m.curso.idCurso = :c and (m.estado is null or upper(m.estado) not in ('CANCELADA','RETIRADA')) "
                        + "order by u.nombre, u.apellido", Object[].class)
                .setParameter("c", c.getIdCurso()).getResultList();
    }

    /** Por estudiante: [clases asistidas (presente, tarde o justificado), clases registradas]. */
    private Map<Integer, int[]> conteoAsistencia(Curso c) {
        Map<Integer, int[]> r = new HashMap<>();
        for (Object[] f : em.createQuery("select a.estudiante.idEstudiante, a.estado, count(a) from Asistencia a "
                        + "where a.curso.idCurso = :c group by a.estudiante.idEstudiante, a.estado", Object[].class)
                .setParameter("c", c.getIdCurso()).getResultList()) {
            int[] v = r.computeIfAbsent((Integer) f[0], k -> new int[2]);
            int n = ((Number) f[2]).intValue();
            v[1] += n;
            if (!"AUSENTE".equals(f[1])) v[0] += n;
        }
        return r;
    }

    Map<String, Object> datosCurso(Curso c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("idCurso", c.getIdCurso());
        m.put("nombreCurso", c.getNombreCurso());
        m.put("idioma", c.getIdioma() == null ? null : c.getIdioma().getNombreIdioma());
        m.put("nivel", c.getNivel() == null ? null : c.getNivel().getNombreNivel());
        m.put("fechaInicio", c.getFechaInicio());
        m.put("fechaFin", c.getFechaFin());
        String profesor = null;
        if (c.getProfesor() != null && c.getProfesor().getIdUsuario() != null) {
            Usuario u = em.find(Usuario.class, c.getProfesor().getIdUsuario());
            profesor = u == null ? null : nombreCompleto(u);
        }
        m.put("profesor", profesor);
        return m;
    }

    private static LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto.length() > 10 ? texto.substring(0, 10) : texto);
        } catch (DateTimeParseException e) {
            throw error(HttpStatus.BAD_REQUEST, "Fecha no válida: " + texto);
        }
    }

    static double redondear(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
