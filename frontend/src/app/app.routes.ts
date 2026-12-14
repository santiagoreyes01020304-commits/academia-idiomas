import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';

import { Login } from './pages/login/login';
import { Layout } from './layout/layout';
import { Dashboard } from './pages/dashboard/dashboard';
import { Academias } from './pages/academias/academias';
import { Usuarios } from './pages/usuarios/usuarios';
import { Estudiantes } from './pages/estudiantes/estudiantes';
import { Candidatos } from './pages/candidatos/candidatos';
import { Profesores } from './pages/profesores/profesores';
import { Idiomas } from './pages/idiomas/idiomas';
import { Cursos } from './pages/cursos/cursos';
import { Inscripciones } from './pages/inscripciones/inscripciones';
import { Pagos } from './pages/pagos/pagos';
import { Aulas } from './pages/aulas/aulas';
import { Auditoria } from './pages/auditoria/auditoria';
import { Mantenimiento } from './pages/mantenimiento/mantenimiento';
import { Mensajes } from './pages/mensajes/mensajes';
import { Seguimiento } from './pages/seguimiento/seguimiento';
import { Reportes } from './pages/reportes/reportes';
import { Suscripcion } from './pages/suscripcion/suscripcion';
import { AptiaDoc } from './pages/aptiadoc/aptiadoc';
import { Portal } from './pages/portal/portal';
import { Inicio } from './pages/inicio/inicio';
import { Registro } from './pages/registro/registro';

import { AuthGuard } from './guards/auth.guard';
import { roleGuard } from './guards/role.guard';

// El estudiante no usa el panel administrativo: se le envía a su portal.
const panelGuard: CanActivateFn = () =>
  (localStorage.getItem('rol') || '').toUpperCase() === 'ESTUDIANTE' ? inject(Router).createUrlTree(['/portal']) : true;

// Gestión de academias clientes: exclusiva de los propietarios de la plataforma.
const plataformaGuard: CanActivateFn = () =>
  localStorage.getItem('plataforma') === 'true' ? true : inject(Router).createUrlTree(['/dashboard']);

const SOLO_ADMIN = { roles: ['ADMIN'] };
const GESTION = { roles: ['ADMIN', 'SECRETARIA'] };
const DOCENCIA = { roles: ['ADMIN', 'SECRETARIA', 'PROFESOR'] };
const ESTUDIANTE = { roles: ['ESTUDIANTE'] };

export const routes: Routes = [
  // Portal público (modelo SaaS)
  { path: 'inicio', component: Inicio },
  { path: 'registro', component: Registro },
  { path: 'login', component: Login },

  // Todas las pantallas internas comparten el menú lateral y la barra superior.
  {
    path: '',
    component: Layout,
    canActivate: [AuthGuard],
    children: [
      { path: 'dashboard', component: Dashboard, canActivate: [panelGuard] },

      { path: 'academias', component: Academias, canActivate: [plataformaGuard] },
      { path: 'usuarios', component: Usuarios, canActivate: [roleGuard], data: SOLO_ADMIN },
      { path: 'portal', component: Portal, canActivate: [roleGuard], data: ESTUDIANTE },
      { path: 'mensajes', component: Mensajes },
      { path: 'estudiantes', component: Estudiantes, canActivate: [roleGuard], data: GESTION },
      { path: 'candidatos', component: Candidatos, canActivate: [roleGuard], data: GESTION },
      { path: 'profesores', component: Profesores, canActivate: [roleGuard], data: SOLO_ADMIN },

      { path: 'idiomas', component: Idiomas, canActivate: [roleGuard], data: SOLO_ADMIN },
      { path: 'cursos', component: Cursos },
      { path: 'calificaciones', component: Seguimiento, canActivate: [roleGuard], data: DOCENCIA },
      { path: 'inscripciones', component: Inscripciones, canActivate: [roleGuard], data: GESTION },
      { path: 'pagos', component: Pagos, canActivate: [roleGuard], data: GESTION },
      { path: 'aulas', component: Aulas },

      { path: 'reportes', component: Reportes, canActivate: [roleGuard], data: GESTION },
      { path: 'suscripcion', component: Suscripcion, canActivate: [roleGuard], data: SOLO_ADMIN },
      { path: 'aptiadoc', component: AptiaDoc, canActivate: [roleGuard], data: SOLO_ADMIN },
      { path: 'mantenimiento', component: Mantenimiento, canActivate: [roleGuard], data: SOLO_ADMIN },
      { path: 'auditoria', component: Auditoria, canActivate: [roleGuard], data: SOLO_ADMIN },

      { path: '', redirectTo: 'dashboard', pathMatch: 'full' }
    ]
  },

  { path: '**', redirectTo: 'dashboard' }
];
