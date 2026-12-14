package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.AulaVirtual;
import com.academia.academiaidiomas.model.Estudiante;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Portal del estudiante: cursos, aulas, calificaciones, asistencia, pagos y avisos propios. */
@Service
@Transactional(readOnly = true)
public class PortalService extends ServicioAcademiaBase {

    private final SeguimientoService seguimiento;
    private final ComunicacionService comunicacion;

    public PortalService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em,
                         SeguimientoService seguimiento, ComunicacionService comunicacion) {
        super(ctx, auditoria, em);
        this.seguimiento = seguimiento;
        this.comunicacion = comunicacion;
    }

    @Override
    protected String modulo() {
        return "PORTAL";
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> resumen() {
        var ctx = contextoConRol("ESTUDIANTE");
        Estudiante estudiante = em.createQuery("select e from Estudiante e where e.idUsuario = :u", Estudiante.class)
                .setParameter("u", ctx.usuario().getIdUsuario()).setMaxResults(1).getResultStream().findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Tu cuenta aún no tiene un perfil de estudiante. Contacta a la secretaría."));

        List<Map<String, Object>> progreso = seguimiento.progresoEstudiante(estudiante.getIdEstudiante());

        // Aulas virtuales de sus cursos
        List<Integer> idsCursos = progreso.stream().map(p -> (Integer) ((Map<String, Object>) p.get("curso")).get("idCurso")).toList();
        List<Map<String, Object>> aulas = new ArrayList<>();
        if (!idsCursos.isEmpty()) {
            for (AulaVirtual a : em.createQuery("select a from AulaVirtual a where a.curso.idCurso in :c and (a.estado is null or a.estado = true)", AulaVirtual.class)
                    .setParameter("c", idsCursos).getResultList()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("idAula", a.getIdAula());
                m.put("nombreAula", a.getNombreAula());
                m.put("descripcion", a.getDescripcion());
                m.put("enlace", a.getEnlace());
                m.put("plataforma", a.getPlataforma());
                m.put("curso", a.getCurso() == null ? null : a.getCurso().getNombreCurso());
                aulas.add(m);
            }
        }

        // Pagos propios
        List<Map<String, Object>> pagos = new ArrayList<>();
        BigDecimal pendiente = BigDecimal.ZERO, pagado = BigDecimal.ZERO;
        for (Object[] p : em.createQuery("select p.idPago, p.fechaPago, p.concepto, p.monto, p.metodoPago, p.estado, p.referencia "
                        + "from Pago p where p.estudiante.idEstudiante = :e order by p.fechaPago desc", Object[].class)
                .setParameter("e", estudiante.getIdEstudiante()).getResultList()) {
            BigDecimal monto = p[3] == null ? BigDecimal.ZERO : (BigDecimal) p[3];
            if ("PAGADO".equals(p[5])) pagado = pagado.add(monto);
            else if ("PENDIENTE".equals(p[5]) || "VENCIDO".equals(p[5])) pendiente = pendiente.add(monto);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idPago", p[0]);
            m.put("fechaPago", p[1]);
            m.put("concepto", p[2]);
            m.put("monto", monto);
            m.put("metodoPago", p[4]);
            m.put("estado", p[5]);
            m.put("referencia", p[6]);
            pagos.add(m);
        }

        // Indicadores
        double sumaProm = 0, sumaAsis = 0;
        int nProm = 0, nAsis = 0;
        for (Map<String, Object> p : progreso) {
            Map<String, Object> r = (Map<String, Object>) p.get("resultado");
            if (r == null) continue;
            if (r.get("promedio") instanceof Number n) { sumaProm += n.doubleValue(); nProm++; }
            if (r.get("asistencia") instanceof Number n) { sumaAsis += n.doubleValue(); nAsis++; }
        }
        Map<String, Object> indicadores = new LinkedHashMap<>();
        indicadores.put("cursos", progreso.size());
        indicadores.put("promedioGeneral", nProm > 0 ? SeguimientoService.redondear(sumaProm / nProm) : null);
        indicadores.put("asistencia", nAsis > 0 ? SeguimientoService.redondear(sumaAsis / nAsis) : null);
        indicadores.put("saldoPendiente", pendiente);
        indicadores.put("totalPagado", pagado);

        List<Map<String, Object>> avisos = comunicacion.avisos();

        Map<String, Object> perfil = new LinkedHashMap<>();
        perfil.put("nombre", nombreCompleto(ctx.usuario()));
        perfil.put("correo", ctx.usuario().getCorreo());
        perfil.put("telefono", estudiante.getTelefono());
        perfil.put("academia", ctx.academia().getNombreAcademia());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("perfil", perfil);
        r.put("indicadores", indicadores);
        r.put("cursos", progreso);
        r.put("aulas", aulas);
        r.put("pagos", pagos);
        r.put("avisos", avisos.size() > 5 ? avisos.subList(0, 5) : avisos);
        r.put("notaAprobacion", SeguimientoService.NOTA_APROBACION);
        r.put("generadoEn", LocalDateTime.now());
        return r;
    }
}
