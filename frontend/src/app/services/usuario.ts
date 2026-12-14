import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Usuario {
  idUsuario: number;
  nombre: string;
  apellido: string;
  correo: string;
  estado: boolean;
  fechaRegistro: string;
  idRol: number;
  nombreRol: string;
  idAcademia: number;
  nombreAcademia: string;
}

export interface NuevoUsuario {
  nombre: string;
  apellido: string;
  correo: string;
  clave: string;
  estado: boolean;
  rol: {
    idRol: number;
  };
}

@Injectable({
  providedIn: 'root'
})
export class UsuarioService {

  private apiUrl = 'http://localhost:8080/api/usuarios';

  constructor(private http: HttpClient) {}

  private obtenerHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  listar(): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.apiUrl, {
      headers: this.obtenerHeaders()
    });
  }

  guardar(usuario: NuevoUsuario): Observable<Usuario> {
    return this.http.post<Usuario>(this.apiUrl, usuario, {
      headers: this.obtenerHeaders()
    });
  }

  eliminar(idUsuario: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${idUsuario}`, {
      headers: this.obtenerHeaders()
    });
  }

  actualizarEstado(idUsuario: number, estado: boolean, usuario: Usuario): Observable<Usuario> {
    const datos = {
      nombre: usuario.nombre,
      apellido: usuario.apellido,
      correo: usuario.correo,
      estado: estado,
      rol: {
        idRol: usuario.idRol
      }
    };

    return this.http.put<Usuario>(`${this.apiUrl}/${idUsuario}`, datos, {
      headers: this.obtenerHeaders()
    });
  }
}
