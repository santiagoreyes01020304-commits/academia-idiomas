package com.academia.academiaidiomas.config;

import com.academia.academiaidiomas.model.Plan;
import com.academia.academiaidiomas.model.Rol;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Crea, solo si no existen, los datos de catálogo que la plataforma necesita:
 * los roles SECRETARIA y PLATAFORMA, los planes de suscripción SaaS y la
 * cuota mensual de AptiaDoc AI de cada plan.
 */
@Component
public class DatosInicialesConfig implements ApplicationRunner {

    private final EntityManager em;

    public DatosInicialesConfig(EntityManager em) {
        this.em = em;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crearRolSiFalta("SECRETARIA", "Personal administrativo: estudiantes, inscripciones y pagos");
        crearRolSiFalta("PLATAFORMA", "Propietario de AcademiaIdiomas: administra todas las academias clientes");

        Long planes = em.createQuery("select count(p) from Plan p", Long.class).getSingleResult();
        if (planes == 0) {
            crearPlan(1, "BASICO", "Básico", "Para academias que están comenzando.", "1500", 50, 3, 5, false,
                    "Hasta 50 estudiantes|Hasta 3 profesores|Cursos, inscripciones y pagos|Aulas virtuales|Soporte por correo");
            crearPlan(2, "PROFESIONAL", "Profesional", "Para academias en crecimiento.", "3500", 300, 15, 40, true,
                    "Hasta 300 estudiantes|Hasta 15 profesores|Calificaciones y asistencia|Mensajería y avisos|Reportes exportables|Portal del estudiante");
            crearPlan(3, "ENTERPRISE", "Enterprise", "Para instituciones con varias sedes.", "7500", null, null, null, false,
                    "Estudiantes ilimitados|Profesores ilimitados|Todos los módulos|Auditoría avanzada|Soporte prioritario");
        }
        asignarCuotaIaSiFalta("BASICO", 200_000);
        asignarCuotaIaSiFalta("PROFESIONAL", 1_000_000);
        asignarCuotaIaSiFalta("ENTERPRISE", 5_000_000);
    }

    /** Cuota mensual de tokens de AptiaDoc AI por plan; respeta un valor ya configurado. */
    private void asignarCuotaIaSiFalta(String codigo, int tokens) {
        em.createQuery("update Plan p set p.cuotaIaTokensMes = :t where p.codigo = :c and p.cuotaIaTokensMes is null")
                .setParameter("t", tokens).setParameter("c", codigo).executeUpdate();
    }

    private void crearRolSiFalta(String nombre, String descripcion) {
        Long existe = em.createQuery("select count(r) from Rol r where upper(r.nombre) = :n", Long.class)
                .setParameter("n", nombre).getSingleResult();
        if (existe == 0) {
            Rol rol = new Rol();
            rol.setNombre(nombre);
            rol.setDescripcion(descripcion);
            rol.setEstado(true);
            rol.setFechaCreacion(LocalDateTime.now());
            em.persist(rol);
        }
    }

    private void crearPlan(int orden, String codigo, String nombre, String descripcion, String precio,
                           Integer maxEst, Integer maxProf, Integer maxCursos, boolean destacado, String caracteristicas) {
        Plan plan = new Plan();
        plan.setOrden(orden);
        plan.setCodigo(codigo);
        plan.setNombre(nombre);
        plan.setDescripcion(descripcion);
        plan.setPrecioMensual(new BigDecimal(precio));
        plan.setMaxEstudiantes(maxEst);
        plan.setMaxProfesores(maxProf);
        plan.setMaxCursos(maxCursos);
        plan.setDestacado(destacado);
        plan.setCaracteristicas(caracteristicas);
        plan.setActivo(true);
        em.persist(plan);
    }
}
