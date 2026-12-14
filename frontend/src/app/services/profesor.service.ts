
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Profesor {
  idProfesor?: number;
  idUsuario: number;
  academia?: {
    idAcademia: number;
  };
  especialidad?: string | null;
  telefono?: string | null;
  direccion?: string | null;
  fechaContratacion?: string | null;
  estado: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ProfesorService {

  private apiUrl = 'http://localhost:8080/api/profesores';

  constructor(private http: HttpClient) {}

  // Obtener el token de autenticación.
  private obtenerHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  // Listar profesores de la academia activa.
  listar(): Observable<Profesor[]> {
    return this.http.get<Profesor[]>(
      this.apiUrl,
      { headers: this.obtenerHeaders() }
    );
  }

  // Buscar profesor por ID.
  buscarPorId(id: number): Observable<Profesor> {
    return this.http.get<Profesor>(
      `${this.apiUrl}/${id}`,
      { headers: this.obtenerHeaders() }
    );
  }

  // Registrar profesor.
  registrar(profesor: Profesor): Observable<Profesor> {
    return this.http.post<Profesor>(
      this.apiUrl,
      profesor,
      { headers: this.obtenerHeaders() }
    );
  }

  // Actualizar profesor.
  actualizar(
    id: number,
    profesor: Profesor
  ): Observable<Profesor> {
    return this.http.put<Profesor>(
      `${this.apiUrl}/${id}`,
      profesor,
      { headers: this.obtenerHeaders() }
    );
  }

  // Desactivar profesor.
  desactivar(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/${id}`,
      { headers: this.obtenerHeaders() }
    );
  }

  // Especialidades del expediente docente.
  listarEspecialidades(idProfesor: number): Observable<ProfesorEspecialidad[]> {
    return this.http.get<ProfesorEspecialidad[]>(
      `${this.apiUrl}/${idProfesor}/especialidades`
    );
  }

  agregarEspecialidad(
    idProfesor: number,
    especialidad: ProfesorEspecialidad
  ): Observable<ProfesorEspecialidad> {
    return this.http.post<ProfesorEspecialidad>(
      `${this.apiUrl}/${idProfesor}/especialidades`,
      especialidad
    );
  }

  desactivarEspecialidad(idProfesor: number, idEspecialidad: number): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/${idProfesor}/especialidades/${idEspecialidad}`
    );
  }
}

export interface ProfesorEspecialidad {
  idProfesorEspecialidad?: number;
  nombreEspecialidad: string;
  estado?: boolean;
  fechaRegistro?: string;
}
