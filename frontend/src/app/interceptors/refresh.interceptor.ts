import { ApplicationRef, inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { finalize } from 'rxjs';

/**
 * La aplicación funciona sin zone.js (modo "zoneless" de Angular), por lo
 * que la vista no se actualiza sola cuando llega una respuesta HTTP.
 * Este interceptor solicita una detección de cambios al terminar cada
 * petición, después de que el componente procesó la respuesta.
 */
export const refreshInterceptor: HttpInterceptorFn = (req, next) => {
  const appRef = inject(ApplicationRef);

  return next(req).pipe(
    finalize(() => setTimeout(() => {
      // Revisa la vista raíz y sus componentes (estrategia Eager).
      for (const componente of appRef.components) {
        componente.changeDetectorRef.detectChanges();
      }
    }))
  );
};
