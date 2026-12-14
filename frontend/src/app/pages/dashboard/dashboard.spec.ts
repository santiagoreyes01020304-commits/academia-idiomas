
import { Component } from '@angular/core';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard {

  nombre = localStorage.getItem('correo') || 'Administrador';
  rol = localStorage.getItem('rol') || 'ADMIN';

  cerrarSesion(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('correo');
    localStorage.removeItem('rol');

    window.location.href = '/';
  }
}

