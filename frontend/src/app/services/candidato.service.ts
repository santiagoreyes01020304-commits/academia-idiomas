
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Idioma {
  idIdioma: number;
  nombreIdioma?: string;
  descripcion?: string;
}

export interface Candidato {
  idCandidato?: number;
  nombre: string;
  apellido: string;
  correo: string;
  telefono: string;
  direccion: string;
  idioma: Idioma | null;
  nivelAcademico: string;
  experienciaDocente: string;
  fechaRegistro?: string;
  estado?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class CandidatoService {

  private readonly apiUrl = 'http://localhost:8080/api/candidatos';

  constructor(private http: HttpClient) {}

  listar(): Observable<Candidato[]> {
    return this.http.get<Candidato[]>(this.apiUrl);
  }

  buscar(id: number): Observable<Candidato> {
    return this.http.get<Candidato>(`${this.apiUrl}/${id}`);
  }

  guardar(candidato: Candidato): Observable<Candidato> {
    return this.http.post<Candidato>(this.apiUrl, candidato);
  }

  actualizar(id: number, candidato: Candidato): Observable<Candidato> {
    return this.http.put<Candidato>(`${this.apiUrl}/${id}`, candidato);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
