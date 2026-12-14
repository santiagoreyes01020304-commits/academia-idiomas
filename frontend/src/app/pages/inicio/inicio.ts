import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Icono } from '../../shared/icono';
import { AptiaDocChat } from '../../shared/aptiadoc-chat';
import { Plan, SaasService } from '../../services/saas.service';

/** Portal público y comercial de AcademiaIdiomas (modelo SaaS). */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-inicio',
  standalone: true,
  imports: [CommonModule, RouterLink, Icono, AptiaDocChat],
  templateUrl: './inicio.html',
  styleUrl: './inicio.scss'
})
export class Inicio implements OnInit {
  planes: Plan[] = [];
  errorPlanes = false;
  readonly anio = new Date().getFullYear();

  readonly funciones = [
    { icono: 'estudiante', titulo: 'Estudiantes e inscripciones', texto: 'Expedientes, matrícula por curso y nivel MCER, y control del estado de cada inscripción.' },
    { icono: 'libreta', titulo: 'Calificaciones y asistencia', texto: 'Plan de evaluación ponderado, planilla de notas y pase de lista con alertas de ausencia.' },
    { icono: 'dinero', titulo: 'Pagos y morosidad', texto: 'Cobros por concepto y método, estados de cuenta y seguimiento de pagos vencidos.' },
    { icono: 'aula', titulo: 'Aulas virtuales', texto: 'Enlaces de Google Meet, Zoom o Teams organizados por curso para clases en línea.' },
    { icono: 'mensaje', titulo: 'Mensajería y avisos', texto: 'Comunicación interna entre la administración, los profesores y los estudiantes.' },
    { icono: 'candidato', titulo: 'Selección docente', texto: 'Registro y evaluación de candidatos, y aprobación administrativa como profesor.' },
    { icono: 'reporte', titulo: 'Reportes', texto: 'Ingresos, morosidad, matrícula y rendimiento exportables a Excel y PDF.' },
    { icono: 'escudo', titulo: 'Seguridad y aislamiento', texto: 'JWT, contraseñas cifradas, roles por academia y auditoría de cada operación.' }
  ];

  readonly pasos = [
    { n: 1, titulo: 'Datos de la institución', texto: 'Nombre, correo y país de tu academia.' },
    { n: 2, titulo: 'Cuenta del propietario', texto: 'Tus datos y credenciales de administrador.' },
    { n: 3, titulo: 'Elige tu plan', texto: 'Básico, Profesional o Enterprise.' },
    { n: 4, titulo: 'Activa tu espacio', texto: '14 días de prueba y acceso inmediato.' }
  ];

  readonly roles = [
    { rol: 'Administrador', texto: 'Dirige la academia, su personal, cursos y operaciones.', icono: 'escudo' },
    { rol: 'Secretaría', texto: 'Registra estudiantes, inscripciones y pagos.', icono: 'inscripcion' },
    { rol: 'Profesor', texto: 'Gestiona sus cursos, notas, asistencia y clases.', icono: 'profesor' },
    { rol: 'Estudiante', texto: 'Consulta cursos, calificaciones, aulas y pagos.', icono: 'estudiante' }
  ];

  readonly mision = 'Ofrecer a las academias de idiomas una plataforma web segura e integrada que les permita gestionar sus procesos académicos, docentes, administrativos y financieros desde un solo lugar, con la información de cada institución aislada y protegida, para que puedan dedicar su tiempo a lo más importante: la enseñanza de idiomas.';
  readonly vision = 'Ser la plataforma de referencia en la República Dominicana y en América Latina para la gestión de academias virtuales de idiomas, reconocida por su seguridad, su facilidad de uso y su capacidad de crecer junto con las instituciones que la utilizan.';
  readonly valores = [
    { icono: 'candado', titulo: 'Seguridad y confidencialidad', texto: 'Protegemos los datos de cada academia y limitamos el acceso de cada usuario a lo que le corresponde.' },
    { icono: 'auditoria', titulo: 'Integridad', texto: 'Información exacta, coherente y trazable, con el registro de cada operación.' },
    { icono: 'estrella', titulo: 'Calidad', texto: 'Software confiable, verificado mediante pruebas y buenas prácticas de ingeniería.' },
    { icono: 'cohete', titulo: 'Innovación', texto: 'Tecnologías actuales al servicio de la enseñanza y la gestión académica.' },
    { icono: 'estudiante', titulo: 'Compromiso con la educación', texto: 'Facilitamos el trabajo de quienes enseñan y aprenden idiomas.' },
    { icono: 'ojo', titulo: 'Transparencia', texto: 'Información clara sobre cursos, calificaciones, pagos y suscripciones.' },
    { icono: 'usuarios', titulo: 'Orientación al usuario', texto: 'Cada función nace de las necesidades reales de administradores, secretarías, profesores y estudiantes.' }
  ];

  constructor(private saas: SaasService) {}

  ngOnInit(): void {
    this.saas.planes().subscribe({ next: p => this.planes = p, error: () => this.errorPlanes = true });
  }

  irA(id: string): void { document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' }); }
}
