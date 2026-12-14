
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

export interface LoginRequest {
  correo: string;
  clave: string;
}

export interface LoginResponse {
  mensaje: string;
  correo: string;
  rol: string;
  token: string;
  plataforma?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private apiUrl = 'http://localhost:8080/api/auth';

  constructor(private http: HttpClient) {}

  login(datos: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(
      `${this.apiUrl}/login`,
      datos
    ).pipe(
      tap(respuesta => {
        localStorage.setItem('token', respuesta.token);
        localStorage.setItem('correo', respuesta.correo);
        localStorage.setItem('rol', respuesta.rol);
        localStorage.setItem('plataforma', String(!!respuesta.plataforma));
      })
    );
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('correo');
    localStorage.removeItem('rol');
    localStorage.removeItem('plataforma');
  }

  obtenerToken(): string | null {
    return localStorage.getItem('token');
  }
}
