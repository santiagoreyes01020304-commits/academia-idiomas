
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Academia {
  idAcademia?: number;
  nombreAcademia: string;
  rnc?: string | null;
  correo: string;
  telefono?: string | null;
  direccion?: string | null;
  logoUrl?: string | null;
  estado: boolean;
  fechaRegistro?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AcademiaService {

  private apiUrl = 'http://localhost:8080/api/academias';

  constructor(private http: HttpClient) {}

  // Obtener el token de autenticación
  private obtenerHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');

    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }

  // Listar todas las academias
  listar(): Observable<Academia[]> {
    return this.http.get<Academia[]>(
      this.apiUrl,
      { headers: this.obtenerHeaders() }
    );
  }

  // Buscar una academia por ID
  buscarPorId(id: number): Observable<Academia> {
    return this.http.get<Academia>(
      `${this.apiUrl}/${id}`,
      { headers: this.obtenerHeaders() }
    );
  }

  // Registrar una nueva academia
  registrar(academia: Academia): Observable<Academia> {
    return this.http.post<Academia>(
      this.apiUrl,
      academia,
      { headers: this.obtenerHeaders() }
    );
  }

  // Actualizar una academia
  actualizar(
    id: number,
    academia: Academia
  ): Observable<Academia> {
    return this.http.put<Academia>(
      `${this.apiUrl}/${id}`,
      academia,
      { headers: this.obtenerHeaders() }
    );
  }

  // Activar o desactivar una academia
  cambiarEstado(
    id: number,
    estado: boolean
  ): Observable<Academia> {
    return this.http.patch<Academia>(
      `${this.apiUrl}/${id}/estado`,
      { estado },
      { headers: this.obtenerHeaders() }
    );
  }
}
