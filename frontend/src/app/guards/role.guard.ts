import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router } from '@angular/router';

/**
 * Permite el acceso a una ruta solo a los roles indicados en
 * route.data['roles']. La autorización definitiva la aplica el backend.
 */
export const roleGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const router = inject(Router);
  const rolesPermitidos = (route.data?.['roles'] as string[] | undefined) ?? [];
  const rol = (localStorage.getItem('rol') || '').toUpperCase();

  if (rolesPermitidos.length === 0 || rolesPermitidos.includes(rol)) {
    return true;
  }

  return router.createUrlTree([rol === 'ESTUDIANTE' ? '/portal' : '/dashboard']);
};
