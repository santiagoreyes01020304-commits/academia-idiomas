
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Estudiante {
  idEstudiante: number;
  idUsuario: number;
  fechaNacimiento: string | null;
  telefono: string | null;
  direccion: string | null;
}

export interface NuevoEstudiante {
  idUsuario: number;
  fechaNacimiento: string | null;
  telefono: string | null;
  direccion: string | null;
}

@Injectable({
  providedIn: 'root'
})
export class EstudianteService {

  private apiUrl = 'http://localhost:8080/api/estudiantes';

  constructor(private http: HttpClient) {}

  private obtenerHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  listar(): Observable<Estudiante[]> {
    return this.http.get<Estudiante[]>(this.apiUrl, {
      headers: this.obtenerHeaders()
    });
  }

  guardar(datos: NuevoEstudiante): Observable<Estudiante> {
    return this.http.post<Estudiante>(this.apiUrl, datos, {
      headers: this.obtenerHeaders()
    });
  }

  actualizar(id: number, datos: NuevoEstudiante): Observable<Estudiante> {
    return this.http.put<Estudiante>(`${this.apiUrl}/${id}`, datos, {
      headers: this.obtenerHeaders()
    });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, {
      headers: this.obtenerHeaders()
    });
  }
}
