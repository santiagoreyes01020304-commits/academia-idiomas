import { HttpInterceptorFn } from '@angular/common/http';

const BACKEND_LOCAL = 'http://localhost:8080';

/**
 * Cuando la aplicación se abre desde otro equipo de la red (por ejemplo, un teléfono),
 * "localhost" apuntaría a ese equipo. En ese caso las llamadas al backend se envían
 * a la misma dirección desde la que se cargó la página y el servidor de Angular las
 * reenvía al backend (proxy.conf.json). En el equipo de desarrollo no cambia nada.
 */
export const servidorInterceptor: HttpInterceptorFn = (req, next) => {
  const host = window.location.hostname;
  const esLocal = host === 'localhost' || host === '127.0.0.1';
  if (esLocal || !req.url.startsWith(BACKEND_LOCAL)) return next(req);
  return next(req.clone({ url: req.url.substring(BACKEND_LOCAL.length) }));
};
