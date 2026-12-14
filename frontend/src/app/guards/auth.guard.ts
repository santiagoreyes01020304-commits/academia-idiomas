
import { Injectable } from '@angular/core';
import {
  CanActivate,
  Router,
  UrlTree
} from '@angular/router';

@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {

  constructor(private router: Router) {}

  canActivate(): boolean | UrlTree {

    // Obtener el token JWT almacenado
    const token = localStorage.getItem('token');

    // Si existe un token, permitir el acceso
    if (token) {
      return true;
    }

    // Si no existe, redirigir al Login
    return this.router.createUrlTree(['/login']);
  }
}

