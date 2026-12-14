import { Component, ChangeDetectionStrategy, OnDestroy, HostListener } from '@angular/core';
import { Icono } from '../shared/icono';
import { AptiaDocChat } from '../shared/aptiadoc-chat';
import { CommonModule } from '@angular/common';
import {
  NavigationEnd,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet
} from '@angular/router';
import { filter } from 'rxjs';

import { AuthService } from '../services/auth.service';
import { ComunicacionService, Notificacion } from '../services/comunicacion.service';

interface OpcionMenu {
  ruta: string;
  etiqueta: string;
  icono: string;
  titulo: string;
  descripcion: string;
  roles?: string[];
}

interface SeccionMenu {
  titulo: string;
  opciones: OpcionMenu[];
}

/**
 * Diseño común de la plataforma: menú lateral, barra superior
 * y área de contenido donde se cargan los módulos.
 */
@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-layout',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, Icono, AptiaDocChat],
  templateUrl: './layout.html',
  styleUrl: './layout.scss'
})
export class Layout implements OnDestroy {

  readonly correo = localStorage.getItem('correo') || 'usuario@academia';
  readonly rol = (localStorage.getItem('rol') || 'ADMIN').toUpperCase();
  readonly esPlataforma = localStorage.getItem('plataforma') === 'true';
  readonly nombreCorto = this.correo.split('@')[0];
  readonly inicial = this.nombreCorto.charAt(0).toUpperCase() || 'A';

  readonly fechaActual = new Intl.DateTimeFormat('es-DO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  }).format(new Date());

  menuAbierto = false;
  tituloActual = 'Panel de control';
  descripcionActual = 'Administración general de la plataforma';

  private readonly secciones: SeccionMenu[] = [
    {
      titulo: 'MENÚ PRINCIPAL',
      opciones: [
        { ruta: '/dashboard', etiqueta: 'Dashboard', icono: 'dashboard', titulo: 'Panel de control', descripcion: 'Resumen general de tu academia', roles: ['ADMIN', 'SECRETARIA', 'PROFESOR', 'CANDIDATO'] },
        { ruta: '/portal', etiqueta: 'Mi portal', icono: 'portal', titulo: 'Mi portal académico', descripcion: 'Tus cursos, calificaciones, asistencia y pagos', roles: ['ESTUDIANTE'] },
        { ruta: '/mensajes', etiqueta: 'Comunicación', icono: 'mensaje', titulo: 'Comunicación', descripcion: 'Mensajes internos y avisos de la academia' },
        { ruta: '/academias', etiqueta: 'Academias', icono: 'academia', titulo: 'Academias clientes', descripcion: 'Instituciones registradas en la plataforma', roles: ['PLATAFORMA'] },
        { ruta: '/usuarios', etiqueta: 'Usuarios', icono: 'usuarios', titulo: 'Gestión de usuarios', descripcion: 'Cuentas, roles y estados', roles: ['ADMIN'] },
        { ruta: '/estudiantes', etiqueta: 'Estudiantes', icono: 'estudiante', titulo: 'Gestión de estudiantes', descripcion: 'Perfiles de los estudiantes', roles: ['ADMIN', 'SECRETARIA'] },
        { ruta: '/candidatos', etiqueta: 'Candidatos', icono: 'candidato', titulo: 'Gestión de candidatos', descripcion: 'Selección y evaluación docente', roles: ['ADMIN', 'SECRETARIA'] },
        { ruta: '/profesores', etiqueta: 'Profesores', icono: 'profesor', titulo: 'Gestión de profesores', descripcion: 'Expedientes del cuerpo docente', roles: ['ADMIN'] }
      ]
    },
    {
      titulo: 'GESTIÓN ACADÉMICA',
      opciones: [
        { ruta: '/idiomas', etiqueta: 'Idiomas y niveles', icono: 'idioma', titulo: 'Idiomas y niveles', descripcion: 'Catálogo de idiomas y niveles MCER (A1–C2)', roles: ['ADMIN'] },
        { ruta: '/cursos', etiqueta: 'Cursos', icono: 'curso', titulo: 'Cursos', descripcion: 'Oferta académica de la academia' },
        { ruta: '/calificaciones', etiqueta: 'Calificaciones', icono: 'libreta', titulo: 'Calificaciones y asistencia', descripcion: 'Evaluaciones, notas y pase de lista por curso', roles: ['ADMIN', 'SECRETARIA', 'PROFESOR'] },
        { ruta: '/inscripciones', etiqueta: 'Inscripciones', icono: 'inscripcion', titulo: 'Inscripciones', descripcion: 'Matrícula de estudiantes en cursos', roles: ['ADMIN', 'SECRETARIA'] },
        { ruta: '/pagos', etiqueta: 'Pagos', icono: 'pago', titulo: 'Pagos', descripcion: 'Control de cobros y estados de pago', roles: ['ADMIN', 'SECRETARIA'] },
        { ruta: '/aulas', etiqueta: 'Aulas virtuales', icono: 'aula', titulo: 'Aulas virtuales', descripcion: 'Enlaces de clase y videoconferencia' }
      ]
    },
    {
      titulo: 'ADMINISTRACIÓN',
      opciones: [
        { ruta: '/reportes', etiqueta: 'Reportes', icono: 'reporte', titulo: 'Reportes', descripcion: 'Ingresos, morosidad, matrícula y rendimiento', roles: ['ADMIN', 'SECRETARIA'] },
        { ruta: '/suscripcion', etiqueta: 'Plan y suscripción', icono: 'tarjeta', titulo: 'Plan y suscripción', descripcion: 'Plan contratado, uso y facturación SaaS', roles: ['ADMIN'] },
        { ruta: '/aptiadoc', etiqueta: 'AptiaDoc AI', icono: 'ia', titulo: 'AptiaDoc AI', descripcion: 'Inteligencia artificial: estado, consumo y cuotas', roles: ['ADMIN'] },
        { ruta: '/mantenimiento', etiqueta: 'Mantenimiento', icono: 'ajustes', titulo: 'Mantenimiento', descripcion: 'Configuración, catálogos y salud de los datos', roles: ['ADMIN'] },
        { ruta: '/auditoria', etiqueta: 'Auditoría', icono: 'auditoria', titulo: 'Auditoría', descripcion: 'Registro de eventos de seguridad', roles: ['ADMIN'] }
      ]
    }
  ];

  // Notificaciones (campana de la barra superior)
  panelNotificaciones = false;
  notificaciones: Notificacion[] = [];
  notificacionesNoLeidas = 0;
  mensajesNoLeidos = 0;
  private temporizador?: ReturnType<typeof setInterval>;

  constructor(
    private router: Router,
    private authService: AuthService,
    private comunicacion: ComunicacionService
  ) {
    this.actualizarTitulo(this.router.url);
    this.actualizarNotificaciones();
    // Consulta periódica (cada 60 s) de mensajes y notificaciones nuevas.
    this.temporizador = setInterval(() => this.actualizarNotificaciones(), 60000);

    this.router.events
      .pipe(filter(evento => evento instanceof NavigationEnd))
      .subscribe(evento => {
        this.actualizarTitulo((evento as NavigationEnd).urlAfterRedirects);
        this.menuAbierto = false;
      });
  }

  // Solo se muestran las opciones permitidas para el rol del usuario.
  get seccionesVisibles(): SeccionMenu[] {
    return this.secciones
      .map(seccion => ({
        ...seccion,
        opciones: seccion.opciones.filter(
          opcion => !opcion.roles || opcion.roles.includes(this.rol) || (this.esPlataforma && opcion.roles.includes('PLATAFORMA'))
        )
      }))
      .filter(seccion => seccion.opciones.length > 0);
  }

  private actualizarTitulo(url: string): void {
    const ruta = '/' + (url.split('?')[0].split('/')[1] || 'dashboard');

    for (const seccion of this.secciones) {
      const opcion = seccion.opciones.find(o => o.ruta === ruta);

      if (opcion) {
        this.tituloActual = opcion.titulo;
        this.descripcionActual = opcion.descripcion;
        return;
      }
    }
  }

  ngOnDestroy(): void {
    if (this.temporizador) clearInterval(this.temporizador);
  }

  get totalAlertas(): number {
    return this.notificacionesNoLeidas + this.mensajesNoLeidos;
  }

  actualizarNotificaciones(): void {
    if (!localStorage.getItem('token')) return;
    this.comunicacion.resumen().subscribe({
      next: r => {
        this.notificaciones = r.notificaciones;
        this.notificacionesNoLeidas = r.notificacionesNoLeidas;
        this.mensajesNoLeidos = r.mensajesNoLeidos;
      },
      error: () => {}
    });
  }

  alternarNotificaciones(evento: Event): void {
    evento.stopPropagation();
    this.panelNotificaciones = !this.panelNotificaciones;
    if (this.panelNotificaciones) this.actualizarNotificaciones();
  }

  @HostListener('document:click')
  cerrarPanel(): void {
    this.panelNotificaciones = false;
  }

  abrirNotificacion(n: Notificacion): void {
    if (!n.leida) {
      n.leida = true;
      this.notificacionesNoLeidas = Math.max(0, this.notificacionesNoLeidas - 1);
      this.comunicacion.marcarLeida(n.idNotificacion).subscribe({ error: () => {} });
    }
    this.panelNotificaciones = false;
    if (n.ruta) this.router.navigateByUrl(n.ruta);
  }

  marcarTodas(evento: Event): void {
    evento.stopPropagation();
    this.comunicacion.marcarTodasLeidas().subscribe({
      next: () => {
        this.notificaciones.forEach(n => n.leida = true);
        this.notificacionesNoLeidas = 0;
      }
    });
  }

  iconoNotificacion(tipo: string): string {
    return ({ MENSAJE: 'mensaje', AVISO: 'megafono', CALIFICACION: 'estrella', ASISTENCIA: 'calendario', PAGO: 'dinero' } as Record<string, string>)[tipo] ?? 'campana';
  }

  alternarMenu(): void {
    this.menuAbierto = !this.menuAbierto;
  }

  cerrarSesion(): void {
    if (this.temporizador) clearInterval(this.temporizador);
    this.authService.logout();
    this.router.navigateByUrl('/login');
  }
}
