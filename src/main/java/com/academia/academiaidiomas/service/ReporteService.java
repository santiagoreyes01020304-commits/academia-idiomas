package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Curso;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Reportes gerenciales de la academia (solo lectura). Cada reporte devuelve
 * columnas, filas y totales para mostrarse en tabla y exportarse.
 */
@Service
@Transactional(readOnly = true)
public class ReporteService extends ServicioAcademiaBase {

    private static final String PAGO_DE_ACADEMIA =
            " p.estudiante.idEstudiante in (select e.idEstudiante from Estudiante e, Usuario u "
                    + "where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a) ";

    private final SeguimientoService seguimiento;

    public ReporteService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em,
                          SeguimientoService seguimiento) {
        super(ctx, auditoria, em);
        this.seguimiento = seguimiento;
    }

    @Override
    protected String modulo() {
        return "REPORTES";
    }

    public Map<String, Object> generar(String tipo, String desde, String hasta) {
        var ctx = contextoConRol("ADMIN", "SECRETARIA");
        Integer a = ctx.academia().getIdAcademia();
        LocalDate inicio = desde == null || desde.isBlank() ? LocalDate.now().withDayOfYear(1) : LocalDate.parse(desde);
        LocalDate fin = hasta == null || hasta.isBlank() ? LocalDate.now() : LocalDate.parse(hasta);
        if (fin.isBefore(inicio)) throw error(HttpStatus.BAD_REQUEST, "La fecha final no puede ser anterior a la inicial");

        Map<String, Object> r = switch (tipo == null ? "" : tipo) {
            case "ingresos" -> ingresos(a, inicio, fin);
            case "morosidad" -> morosidad(a);
            case "matricula" -> matricula(a);
            case "rendimiento" -> rendimiento(ctx);
            case "estudiantes" -> estudiantes(a);
            default -> throw error(HttpStatus.BAD_REQUEST, "Tipo de reporte no válido");
        };
        r.put("tipo", tipo);
        r.put("academia", ctx.academia().getNombreAcademia());
        r.put("generadoEn", LocalDateTime.now());
        r.put("generadoPor", nombreCompleto(ctx.usuario()));
        if ("ingresos".equals(tipo)) {
            r.put("desde", inicio);
            r.put("hasta", fin);
        }
        return r;
    }

    private Map<String, Object> ingresos(Integer a, LocalDate inicio, LocalDate fin) {
        List<Object[]> pagos = em.createQuery("select p.fechaPago, p.monto, p.metodoPago, p.concepto, u.nombre, u.apellido, p.referencia "
                        + "from Pago p, Usuario u where u.idUsuario = p.estudiante.idUsuario and p.estado = 'PAGADO' "
                        + "and p.fechaPago >= :i and p.fechaPago < :f and" + PAGO_DE_ACADEMIA + "order by p.fechaPago desc", Object[].class)
                .setParameter("a", a).setParameter("i", inicio.atStartOfDay()).setParameter("f", fin.plusDays(1).atStartOfDay())
                .getResultList();

        BigDecimal total = BigDecimal.ZERO;
        Map<String, BigDecimal> porMes = new TreeMap<>();
        Map<String, BigDecimal> porMetodo = new TreeMap<>();
        List<Map<String, Object>> filas = new ArrayList<>();
        for (Object[] p : pagos) {
            LocalDateTime fecha = (LocalDateTime) p[0];
            BigDecimal monto = p[1] == null ? BigDecimal.ZERO : (BigDecimal) p[1];
            total = total.add(monto);
            porMes.merge(fecha.getYear() + "-" + String.format("%02d", fecha.getMonthValue()), monto, BigDecimal::add);
            porMetodo.merge(p[2] == null ? "SIN MÉTODO" : p[2].toString(), monto, BigDecimal::add);
            filas.add(fila("fecha", fecha.toLocalDate(), "estudiante", (s(p[4]) + " " + s(p[5])).trim(),
                    "concepto", p[3], "metodo", p[2], "referencia", p[6], "monto", monto));
        }
        Map<String, Object> r = base("Ingresos por período",
                columnas("fecha:Fecha:fecha", "estudiante:Estudiante", "concepto:Concepto", "metodo:Método", "referencia:Referencia", "monto:Monto:dinero"),
                filas);
        r.put("totales", fila("Total cobrado", total, "Pagos", pagos.size(),
                "Ticket promedio", pagos.isEmpty() ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(pagos.size()), 2, java.math.RoundingMode.HALF_UP)));
        r.put("grafico", serie("Ingresos por mes", porMes));
        r.put("grafico2", serie("Ingresos por método de pago", porMetodo));
        return r;
    }

    private Map<String, Object> morosidad(Integer a) {
        List<Object[]> pagos = em.createQuery("select p.fechaPago, p.monto, p.estado, p.concepto, u.nombre, u.apellido, u.correo "
                        + "from Pago p, Usuario u where u.idUsuario = p.estudiante.idUsuario and p.estado in ('PENDIENTE','VENCIDO') and"
                        + PAGO_DE_ACADEMIA + "order by p.fechaPago", Object[].class)
                .setParameter("a", a).getResultList();
        BigDecimal total = BigDecimal.ZERO, vencido = BigDecimal.ZERO;
        List<Map<String, Object>> filas = new ArrayList<>();
        Map<String, BigDecimal> antiguedad = new LinkedHashMap<>();
        antiguedad.put("0-30 días", BigDecimal.ZERO);
        antiguedad.put("31-60 días", BigDecimal.ZERO);
        antiguedad.put("61-90 días", BigDecimal.ZERO);
        antiguedad.put("Más de 90 días", BigDecimal.ZERO);
        for (Object[] p : pagos) {
            LocalDateTime fecha = (LocalDateTime) p[0];
            BigDecimal monto = p[1] == null ? BigDecimal.ZERO : (BigDecimal) p[1];
            long dias = Math.max(0, ChronoUnit.DAYS.between(fecha.toLocalDate(), LocalDate.now()));
            total = total.add(monto);
            if ("VENCIDO".equals(p[2])) vencido = vencido.add(monto);
            String tramo = dias <= 30 ? "0-30 días" : dias <= 60 ? "31-60 días" : dias <= 90 ? "61-90 días" : "Más de 90 días";
            antiguedad.merge(tramo, monto, BigDecimal::add);
            filas.add(fila("estudiante", (s(p[4]) + " " + s(p[5])).trim(), "correo", p[6], "concepto", p[3],
                    "fecha", fecha.toLocalDate(), "dias", dias, "estado", p[2], "monto", monto));
        }
        Map<String, Object> r = base("Morosidad y cuentas por cobrar",
                columnas("estudiante:Estudiante", "correo:Correo", "concepto:Concepto", "fecha:Fecha:fecha", "dias:Días:numero", "estado:Estado:estado", "monto:Monto:dinero"),
                filas);
        r.put("totales", fila("Total por cobrar", total, "Vencido", vencido, "Pagos pendientes", pagos.size()));
        r.put("grafico", serie("Antigüedad de la deuda", antiguedad));
        return r;
    }

    private Map<String, Object> matricula(Integer a) {
        List<Curso> cursos = em.createQuery("select c from Curso c where c.academia.idAcademia = :a order by c.nombreCurso", Curso.class)
                .setParameter("a", a).getResultList();
        List<Map<String, Object>> filas = new ArrayList<>();
        Map<String, BigDecimal> porIdioma = new TreeMap<>();
        long totalInscritos = 0;
        for (Curso c : cursos) {
            long inscritos = em.createQuery("select count(m) from Matricula m where m.curso.idCurso = :c", Long.class)
                    .setParameter("c", c.getIdCurso()).getSingleResult();
            long activos = seguimiento.estudiantesDelCurso(c).size();
            Map<String, Object> dc = seguimiento.datosCurso(c);
            totalInscritos += inscritos;
            porIdioma.merge(dc.get("idioma") == null ? "Sin idioma" : dc.get("idioma").toString(), BigDecimal.valueOf(activos), BigDecimal::add);
            filas.add(fila("curso", c.getNombreCurso(), "idioma", dc.get("idioma"), "nivel", dc.get("nivel"),
                    "profesor", dc.get("profesor"), "inscritos", inscritos, "activos", activos));
        }
        Map<String, Object> r = base("Matrícula por curso",
                columnas("curso:Curso", "idioma:Idioma", "nivel:Nivel", "profesor:Profesor", "inscritos:Inscripciones:numero", "activos:Activos:numero"),
                filas);
        r.put("totales", fila("Cursos", cursos.size(), "Inscripciones", totalInscritos));
        r.put("grafico", serie("Estudiantes activos por idioma", porIdioma));
        return r;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> rendimiento(AcademiaContextService.ContextoAcademia ctx) {
        List<Map<String, Object>> filas = new ArrayList<>();
        Map<String, BigDecimal> promedios = new LinkedHashMap<>();
        for (Curso c : seguimiento.cursosVisibles(ctx)) {
            Map<String, Object> d = seguimiento.construirDetalle(c, null, false);
            Map<String, Object> res = (Map<String, Object>) d.get("resumen");
            Map<String, Object> dc = (Map<String, Object>) d.get("curso");
            List<?> est = (List<?>) d.get("estudiantes");
            Object prom = res.get("promedioCurso");
            if (prom != null) promedios.put(c.getNombreCurso(), BigDecimal.valueOf(((Number) prom).doubleValue()));
            filas.add(fila("curso", c.getNombreCurso(), "profesor", dc.get("profesor"), "estudiantes", est.size(),
                    "promedio", prom, "aprobados", res.get("aprobados"), "enRiesgo", res.get("enRiesgo"),
                    "asistencia", res.get("asistenciaPromedio")));
        }
        Map<String, Object> r = base("Rendimiento académico",
                columnas("curso:Curso", "profesor:Profesor", "estudiantes:Estudiantes:numero", "promedio:Promedio:numero",
                        "aprobados:≥ 70:numero", "enRiesgo:< 70:numero", "asistencia:Asistencia %:porcentaje"),
                filas);
        r.put("totales", fila("Cursos evaluados", promedios.size(), "Nota de aprobación", SeguimientoService.NOTA_APROBACION));
        r.put("grafico", serie("Promedio por curso", promedios));
        return r;
    }

    private Map<String, Object> estudiantes(Integer a) {
        List<Object[]> datos = em.createQuery("select e.idEstudiante, u.nombre, u.apellido, u.correo, e.telefono, u.estado, u.fechaRegistro "
                        + "from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a order by u.nombre, u.apellido", Object[].class)
                .setParameter("a", a).getResultList();
        Map<Integer, Long> cursos = new HashMap<>();
        for (Object[] f : em.createQuery("select m.estudiante.idEstudiante, count(m) from Matricula m where m.curso.academia.idAcademia = :a "
                        + "and (m.estado is null or upper(m.estado) not in ('CANCELADA','RETIRADA')) group by m.estudiante.idEstudiante", Object[].class)
                .setParameter("a", a).getResultList()) cursos.put((Integer) f[0], (Long) f[1]);
        Map<Integer, BigDecimal> saldo = new HashMap<>();
        for (Object[] f : em.createQuery("select p.estudiante.idEstudiante, sum(p.monto) from Pago p where p.estado in ('PENDIENTE','VENCIDO') and"
                        + PAGO_DE_ACADEMIA + "group by p.estudiante.idEstudiante", Object[].class)
                .setParameter("a", a).getResultList()) saldo.put((Integer) f[0], (BigDecimal) f[1]);

        List<Map<String, Object>> filas = new ArrayList<>();
        long activos = 0;
        BigDecimal totalSaldo = BigDecimal.ZERO;
        for (Object[] f : datos) {
            Integer id = (Integer) f[0];
            BigDecimal s = saldo.getOrDefault(id, BigDecimal.ZERO);
            totalSaldo = totalSaldo.add(s);
            if (Boolean.TRUE.equals(f[5])) activos++;
            filas.add(fila("estudiante", (s(f[1]) + " " + s(f[2])).trim(), "correo", f[3], "telefono", f[4],
                    "cursos", cursos.getOrDefault(id, 0L), "saldo", s, "estado", Boolean.TRUE.equals(f[5]) ? "ACTIVO" : "INACTIVO",
                    "registro", f[6] == null ? null : ((LocalDateTime) f[6]).toLocalDate()));
        }
        Map<String, Object> r = base("Listado de estudiantes",
                columnas("estudiante:Estudiante", "correo:Correo", "telefono:Teléfono", "cursos:Cursos activos:numero",
                        "saldo:Saldo pendiente:dinero", "estado:Estado:estado", "registro:Registro:fecha"),
                filas);
        r.put("totales", fila("Estudiantes", datos.size(), "Activos", activos, "Saldo pendiente total", totalSaldo));
        return r;
    }

    // ----- apoyo -----

    private static Map<String, Object> base(String titulo, List<Map<String, String>> columnas, List<Map<String, Object>> filas) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("titulo", titulo);
        r.put("columnas", columnas);
        r.put("filas", filas);
        return r;
    }

    private static List<Map<String, String>> columnas(String... defs) {
        List<Map<String, String>> lista = new ArrayList<>();
        for (String d : defs) {
            String[] p = d.split(":");
            lista.add(Map.of("clave", p[0], "titulo", p[1], "tipo", p.length > 2 ? p[2] : "texto"));
        }
        return lista;
    }

    private static Map<String, Object> fila(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i].toString(), kv[i + 1]);
        return m;
    }

    private static Map<String, Object> serie(String titulo, Map<String, BigDecimal> datos) {
        List<Map<String, Object>> puntos = new ArrayList<>();
        datos.forEach((k, v) -> puntos.add(Map.of("etiqueta", k, "valor", v)));
        return Map.of("titulo", titulo, "puntos", puntos);
    }

    private static String s(Object o) {
        return o == null ? "" : o.toString();
    }
}
