import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

/**
 * Agrega el token JWT a cada petición y, si el servidor responde 401
 * (token inválido o expirado), cierra la sesión y vuelve al login.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {

  const router = inject(Router);
  const token = localStorage.getItem('token');

  const peticion = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(peticion).pipe(
    catchError((error: HttpErrorResponse) => {
      const esLogin = req.url.includes('/api/auth/');

      if (error.status === 401 && !esLogin && token) {
        localStorage.removeItem('token');
        localStorage.removeItem('correo');
        localStorage.removeItem('rol');
        localStorage.removeItem('plataforma');
        router.navigateByUrl('/login');
      }

      return throwError(() => error);
    })
  );
};
