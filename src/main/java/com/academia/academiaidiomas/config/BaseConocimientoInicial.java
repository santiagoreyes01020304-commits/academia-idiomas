package com.academia.academiaidiomas.config;

import com.academia.academiaidiomas.model.IaBaseConocimiento;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base de conocimiento inicial de AptiaDoc AI para la plataforma (IdAcademia nulo).
 * Se crea una sola vez, cuando la plataforma aún no tiene entradas; después la
 * administra el rol PLATAFORMA desde la página AptiaDoc AI. Su contenido describe
 * el funcionamiento real de AcademiaIdiomas: módulos, reglas académicas, procesos
 * y seguridad. Las entradas públicas las usa el asistente del portal; las internas,
 * solo el asistente del panel.
 */
@Component
@Order(20)
public class BaseConocimientoInicial implements ApplicationRunner {

    private final EntityManager em;

    public BaseConocimientoInicial(EntityManager em) {
        this.em = em;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long existentes = em.createQuery("select count(b) from IaBaseConocimiento b where b.academia is null", Long.class)
                .getSingleResult();
        if (existentes > 0) return;

        crear(true, "Quiénes somos", """
                AcademiaIdiomas Enterprise es una plataforma web en la nube (software como servicio) para gestionar academias de idiomas, presenciales o virtuales. Cada academia trabaja en un espacio propio e independiente: sus datos están aislados de los de las demás instituciones.
                Misión: ofrecer a las academias de idiomas una plataforma web segura e integrada que les permita gestionar sus procesos académicos, docentes, administrativos y financieros desde un solo lugar, con la información de cada institución aislada y protegida, para que puedan dedicar su tiempo a lo más importante: la enseñanza de idiomas.
                Visión: ser la plataforma de referencia en la República Dominicana y en América Latina para la gestión de academias virtuales de idiomas, reconocida por su seguridad, su facilidad de uso y su capacidad de crecer junto con las instituciones que la utilizan.
                Valores: seguridad y confidencialidad; integridad; calidad; innovación; compromiso con la educación; transparencia; orientación al usuario.""");

        crear(true, "Funcionalidades de la plataforma", """
                - Estudiantes e inscripciones: expedientes, matrícula por curso y nivel MCER (A1 a C2) y control del estado de cada inscripción.
                - Calificaciones y asistencia: plan de evaluación ponderado por curso, planilla de notas de 0 a 100 y pase de lista con alertas de ausencia.
                - Pagos y morosidad: cobros por concepto y método, estados de cuenta y seguimiento de pagos pendientes y vencidos.
                - Aulas virtuales: enlaces de Google Meet, Zoom o Microsoft Teams organizados por curso.
                - Comunicación: mensajes internos, avisos de la academia y notificaciones.
                - Selección docente: registro y evaluación de candidatos a profesor y aprobación por la administración.
                - Reportes: ingresos, morosidad, matrícula y rendimiento, exportables a Excel y PDF.
                - Portal del estudiante: cursos, notas, promedio, asistencia, aulas y estado de cuenta.
                - AptiaDoc AI: asistente de inteligencia artificial para estudiantes, profesores y administración.
                - Seguridad: inicio de sesión con token JWT, contraseñas cifradas, roles por academia y auditoría de las operaciones.
                Funciona desde el navegador; no requiere instalar programas.""");

        crear(true, "Cómo registrar una academia", """
                El registro se hace en línea, en la página Registrar mi academia (/registro), en cuatro pasos:
                1. Datos de la institución: nombre, correo institucional y país (también ciudad y RNC, opcionales).
                2. Cuenta del propietario: nombre, correo de acceso y contraseña (al menos 8 caracteres, con letras y números). El propietario queda como administrador de la academia.
                3. Elección del plan: Básico, Profesional o Enterprise.
                4. Activación: la academia queda activa de inmediato con un período de prueba de 14 días.
                Después del registro, el administrador entra en /login con su correo y contraseña. Desde la página Plan y suscripción puede consultar la vigencia, el uso de su plan y cambiar de plan.""");

        crear(true, "Roles de usuario", """
                - Administrador: dirige la academia; gestiona usuarios, profesores, cursos, configuración, suscripción, auditoría y AptiaDoc AI.
                - Secretaría: registra estudiantes, inscripciones y pagos, publica avisos y genera reportes; no administra usuarios ni la configuración.
                - Profesor: gestiona las evaluaciones, notas y asistencia de sus cursos, sus materiales y aulas virtuales.
                - Estudiante: consulta en su portal sus cursos, notas, promedio, asistencia, aulas virtuales, pagos y avisos.
                Cada usuario solo ve la información de su academia y de su rol.""");

        crear(true, "Seguridad y privacidad", """
                - Los datos de cada academia están aislados: ningún usuario puede consultar ni modificar información de otra institución.
                - Las contraseñas se guardan cifradas (BCrypt) y el acceso usa tokens JWT con vencimiento.
                - Cada operación importante y cada intento de acceso no autorizado queda registrado en la auditoría.
                - La plataforma se diseñó conforme a la Ley No. 172-13 sobre Protección de Datos de Carácter Personal de la República Dominicana.
                - El asistente AptiaDoc AI no recibe contraseñas, cédulas, teléfonos, direcciones ni datos de pago, y no puede modificar ningún dato: solo informa y orienta.""");

        crear(true, "Preguntas frecuentes", """
                ¿Necesito instalar algo? No. La plataforma funciona en el navegador, en computadora, tableta o teléfono.
                ¿Qué idiomas puedo gestionar? Cualquier idioma; los cursos se organizan por idioma y nivel del Marco Común Europeo de Referencia (A1, A2, B1, B2, C1 y C2).
                ¿Sirve para clases en línea? Sí. Cada curso puede tener sus aulas virtuales con enlaces de Google Meet, Zoom o Teams.
                ¿Cuántos estudiantes admite? Depende del plan: el Básico admite hasta 50 estudiantes, el Profesional hasta 300 y el Enterprise no tiene límite.
                ¿Puedo cambiar de plan? Sí, en cualquier momento, desde la página Plan y suscripción.
                ¿Cuánto dura la prueba? 14 días desde el registro.
                ¿Qué pasa con mis datos? Pertenecen a tu academia, están aislados de las demás instituciones y protegidos con cifrado, roles y auditoría.""");

        crear(false, "Guía de uso para administración y secretaría", """
                - Registrar un estudiante: menú Estudiantes, botón para agregar. La secretaría solo puede crear cuentas con rol de estudiante.
                - Inscribir en un curso: menú Inscripciones; se elige el estudiante y el curso.
                - Registrar un pago: menú Pagos; los estados posibles son PENDIENTE, PAGADO, VENCIDO y ANULADO.
                - Crear cursos: menú Cursos (idioma, nivel, profesor, fechas y duración).
                - Aulas virtuales: menú Aulas virtuales, con el enlace de la videoconferencia por curso.
                - Avisos y mensajes: menú Comunicación.
                - Reportes de ingresos, morosidad, matrícula y rendimiento: menú Reportes.
                - Solo el administrador: Usuarios, Profesores (y aprobación de candidatos), Mantenimiento, Auditoría, Plan y suscripción y AptiaDoc AI.""");

        crear(false, "Guía de uso para profesores", """
                - Calificaciones: menú Calificaciones; primero se crea el plan de evaluación del curso (cada evaluación con su porcentaje; la suma no puede superar el 100 %) y luego se registran las notas de 0 a 100. Los estudiantes reciben una notificación cuando se publican sus notas.
                - Asistencia: en la misma página, pestaña de asistencia; los estados son PRESENTE, AUSENTE, TARDE y JUSTIFICADO. Cada ausencia genera una notificación al estudiante.
                - Comunicación: menú Comunicación para mensajes y avisos.
                - Aulas virtuales: menú Aulas virtuales para consultar los enlaces de clase.""");

        crear(false, "Guía de uso para estudiantes", """
                - Mi portal: muestra los cursos inscritos, las notas de cada evaluación, el promedio, el estado académico, la asistencia, las aulas virtuales, el estado de cuenta y los avisos.
                - Estados académicos: SIN NOTAS (aún no hay calificaciones), EN CURSO (promedio de 70 o más con evaluaciones pendientes), EN RIESGO (promedio menor de 70 con evaluaciones pendientes), APROBADO y REPROBADO (cuando ya se calificó el 100 % del plan de evaluación).
                - Mensajes: menú Comunicación, para escribir a la administración o a los profesores.
                - Para corregir una nota, un pago o una inscripción hay que dirigirse al profesor o a la administración de la academia.""");

        crear(false, "Reglas académicas de la plataforma", """
                - Las notas van de 0 a 100 y la nota mínima de aprobación es 70.
                - El promedio de un curso es ponderado: cada evaluación pesa según su porcentaje dentro del plan de evaluación del curso.
                - Un curso se considera aprobado o reprobado cuando se ha calificado el 100 % de su plan de evaluación.
                - Niveles MCER: A1 y A2 (usuario básico), B1 y B2 (usuario independiente), C1 y C2 (usuario competente).
                Cada academia puede complementar estas reglas con su propio reglamento en su base de conocimiento.""");
    }

    private void crear(boolean publico, String titulo, String contenido) {
        IaBaseConocimiento b = new IaBaseConocimiento();
        b.setTitulo(titulo);
        b.setContenido(contenido.strip());
        b.setPublico(publico);
        b.setActivo(true);
        em.persist(b);
    }
}
