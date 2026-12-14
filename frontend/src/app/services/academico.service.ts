import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api';

// =====================================================
// MODELOS
// =====================================================

export interface IdiomaRef {
  idIdioma: number;
  nombreIdioma?: string;
  descripcion?: string;
}

export interface Nivel {
  idNivel?: number;
  idioma: IdiomaRef | null;
  nombreNivel: string;
  descripcion?: string | null;
}

export interface ProfesorRef {
  idProfesor: number;
  idUsuario?: number;
  especialidad?: string | null;
}

export interface Curso {
  idCurso?: number;
  nombreCurso: string;
  descripcion?: string | null;
  idioma: IdiomaRef | null;
  nivel: { idNivel: number; nombreNivel?: string } | null;
  profesor: ProfesorRef | null;
  duracionHoras?: number | null;
  fechaInicio?: string | null;
  fechaFin?: string | null;
}

export interface EstudianteRef {
  idEstudiante: number;
  idUsuario?: number;
  telefono?: string | null;
}

export interface Matricula {
  idMatricula?: number;
  estudiante: EstudianteRef | null;
  curso: Curso | { idCurso: number } | null;
  fechaMatricula?: string | null;
  estado?: string | null;
}

export interface Pago {
  idPago?: number;
  estudiante: EstudianteRef | null;
  matricula: Matricula | { idMatricula: number } | null;
  monto: number | null;
  fechaPago?: string | null;
  metodoPago: string;
  concepto?: string | null;
  estado: string;
  referencia?: string | null;
}

export interface AulaVirtual {
  idAula?: number;
  curso: Curso | { idCurso: number } | null;
  nombreAula: string;
  descripcion?: string | null;
  enlace: string;
  plataforma: string;
  fechaCreacion?: string | null;
  estado?: boolean;
}

export interface RegistroAuditoria {
  idAuditoria: number;
  usuario: string;
  correo: string | null;
  accion: string;
  modulo: string;
  descripcion: string;
  fechaHora: string;
  direccionIP: string | null;
}

export interface EvaluacionCandidato {
  idEvaluacion?: number;
  candidato: { idCandidato: number };
  puntuacionIdioma: number;
  puntuacionDocente: number;
  puntuacionMetodologia: number;
  puntuacionFinal?: number;
  resultado?: string;
  observaciones?: string | null;
  fechaEvaluacion?: string;
}

/**
 * Servicio HTTP de los módulos académicos. El token JWT lo agrega
 * automáticamente el interceptor de autenticación.
 */
@Injectable({
  providedIn: 'root'
})
export class AcademicoService {

  constructor(private http: HttpClient) {}

  // ---------- Idiomas ----------
  listarIdiomas(): Observable<IdiomaRef[]> {
    return this.http.get<IdiomaRef[]>(`${API}/idiomas`);
  }

  guardarIdioma(idioma: Partial<IdiomaRef>): Observable<IdiomaRef> {
    return idioma.idIdioma
      ? this.http.put<IdiomaRef>(`${API}/idiomas/${idioma.idIdioma}`, idioma)
      : this.http.post<IdiomaRef>(`${API}/idiomas`, idioma);
  }

  eliminarIdioma(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/idiomas/${id}`);
  }

  // ---------- Niveles ----------
  listarNiveles(): Observable<Nivel[]> {
    return this.http.get<Nivel[]>(`${API}/niveles`);
  }

  guardarNivel(nivel: Nivel): Observable<Nivel> {
    return nivel.idNivel
      ? this.http.put<Nivel>(`${API}/niveles/${nivel.idNivel}`, nivel)
      : this.http.post<Nivel>(`${API}/niveles`, nivel);
  }

  eliminarNivel(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/niveles/${id}`);
  }

  // ---------- Cursos ----------
  listarCursos(): Observable<Curso[]> {
    return this.http.get<Curso[]>(`${API}/cursos`);
  }

  guardarCurso(curso: Curso): Observable<Curso> {
    return curso.idCurso
      ? this.http.put<Curso>(`${API}/cursos/${curso.idCurso}`, curso)
      : this.http.post<Curso>(`${API}/cursos`, curso);
  }

  eliminarCurso(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/cursos/${id}`);
  }

  // ---------- Matrículas (inscripciones) ----------
  listarMatriculas(): Observable<Matricula[]> {
    return this.http.get<Matricula[]>(`${API}/matriculas`);
  }

  guardarMatricula(matricula: Matricula): Observable<Matricula> {
    return matricula.idMatricula
      ? this.http.put<Matricula>(`${API}/matriculas/${matricula.idMatricula}`, matricula)
      : this.http.post<Matricula>(`${API}/matriculas`, matricula);
  }

  eliminarMatricula(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/matriculas/${id}`);
  }

  // ---------- Pagos ----------
  listarPagos(): Observable<Pago[]> {
    return this.http.get<Pago[]>(`${API}/pagos`);
  }

  guardarPago(pago: Pago): Observable<Pago> {
    return pago.idPago
      ? this.http.put<Pago>(`${API}/pagos/${pago.idPago}`, pago)
      : this.http.post<Pago>(`${API}/pagos`, pago);
  }

  eliminarPago(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/pagos/${id}`);
  }

  // ---------- Aulas virtuales ----------
  listarAulas(): Observable<AulaVirtual[]> {
    return this.http.get<AulaVirtual[]>(`${API}/aulas-virtuales`);
  }

  guardarAula(aula: AulaVirtual): Observable<AulaVirtual> {
    return aula.idAula
      ? this.http.put<AulaVirtual>(`${API}/aulas-virtuales/${aula.idAula}`, aula)
      : this.http.post<AulaVirtual>(`${API}/aulas-virtuales`, aula);
  }

  eliminarAula(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/aulas-virtuales/${id}`);
  }

  // ---------- Auditoría ----------
  listarAuditoria(): Observable<RegistroAuditoria[]> {
    return this.http.get<RegistroAuditoria[]>(`${API}/auditoria`);
  }

  // ---------- Evaluación y conversión de candidatos ----------
  evaluacionesDeCandidato(idCandidato: number): Observable<EvaluacionCandidato[]> {
    return this.http.get<EvaluacionCandidato[]>(
      `${API}/evaluaciones-candidato/candidato/${idCandidato}`
    );
  }

  evaluarCandidato(evaluacion: EvaluacionCandidato): Observable<EvaluacionCandidato> {
    return this.http.post<EvaluacionCandidato>(`${API}/evaluaciones-candidato`, evaluacion);
  }

  convertirEnProfesor(idCandidato: number): Observable<unknown> {
    return this.http.post(`${API}/candidatos/${idCandidato}/convertir-profesor`, {});
  }
}

/** Obtiene un mensaje legible de un error HTTP del backend. */
export function mensajeDeError(error: any, porDefecto: string): string {
  if (error?.status === 0) {
    return 'No hay conexión con el servidor. Verifica que el backend esté en ejecución.';
  }

  if (error?.status === 401) {
    return 'Tu sesión expiró. Inicia sesión nuevamente.';
  }

  return error?.error?.message
    || error?.error?.mensaje
    || (error?.status === 403 ? 'No tienes permiso para realizar esta acción.' : '')
    || porDefecto;
}
