import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api/seguimiento';

export interface CursoResumen {
  idCurso: number;
  nombreCurso: string;
  idioma?: string | null;
  nivel?: string | null;
  profesor?: string | null;
  fechaInicio?: string | null;
  fechaFin?: string | null;
  estudiantes?: number;
  evaluaciones?: number;
  puedeEditar?: boolean;
}

export interface EvaluacionCurso {
  idEvaluacion?: number;
  nombreEvaluacion: string;
  descripcion?: string | null;
  fechaEvaluacion?: string | null;
  porcentaje: number | null;
}

export interface FilaEstudiante {
  idEstudiante: number;
  nombre: string;
  correo: string;
  notas: Record<string, number | null>;
  observaciones: Record<string, string>;
  promedio: number | null;
  acumulado: number;
  asistencia: number | null;
  clases: number;
  estado: 'SIN_NOTAS' | 'APROBADO' | 'REPROBADO' | 'EN_CURSO' | 'EN_RIESGO';
}

export interface DetalleCurso {
  curso: CursoResumen;
  puedeEditar: boolean;
  evaluaciones: EvaluacionCurso[];
  estudiantes: FilaEstudiante[];
  resumen: {
    promedioCurso: number | null;
    aprobados: number;
    enRiesgo: number;
    asistenciaPromedio: number | null;
    porcentajeAsignado: number;
    notaAprobacion: number;
  };
}

export interface RegistroAsistencia { idEstudiante: number; nombre: string; estado: string | null; observacion?: string | null; }

export interface AsistenciaDia {
  curso: CursoResumen;
  fecha: string;
  puedeEditar: boolean;
  registros: RegistroAsistencia[];
  historial: { fecha: string; registros: number; ausentes: number }[];
}

@Injectable({ providedIn: 'root' })
export class SeguimientoService {
  constructor(private http: HttpClient) {}

  cursos(): Observable<CursoResumen[]> { return this.http.get<CursoResumen[]>(`${API}/cursos`); }

  detalle(idCurso: number): Observable<DetalleCurso> { return this.http.get<DetalleCurso>(`${API}/cursos/${idCurso}`); }

  guardarEvaluacion(idCurso: number, ev: EvaluacionCurso): Observable<{ idEvaluacion: number }> {
    return ev.idEvaluacion
      ? this.http.put<{ idEvaluacion: number }>(`${API}/cursos/${idCurso}/evaluaciones/${ev.idEvaluacion}`, ev)
      : this.http.post<{ idEvaluacion: number }>(`${API}/cursos/${idCurso}/evaluaciones`, ev);
  }

  eliminarEvaluacion(idCurso: number, idEvaluacion: number): Observable<void> {
    return this.http.delete<void>(`${API}/cursos/${idCurso}/evaluaciones/${idEvaluacion}`);
  }

  guardarCalificaciones(idCurso: number, calificaciones: { idEstudiante: number; idEvaluacion: number; nota: number | null }[]): Observable<{ guardadas: number }> {
    return this.http.put<{ guardadas: number }>(`${API}/cursos/${idCurso}/calificaciones`, { calificaciones });
  }

  asistencia(idCurso: number, fecha: string): Observable<AsistenciaDia> {
    return this.http.get<AsistenciaDia>(`${API}/cursos/${idCurso}/asistencia`, { params: new HttpParams().set('fecha', fecha) });
  }

  guardarAsistencia(idCurso: number, fecha: string, registros: { idEstudiante: number; estado: string | null; observacion?: string | null }[]): Observable<{ guardados: number; ausentes: number }> {
    return this.http.put<{ guardados: number; ausentes: number }>(`${API}/cursos/${idCurso}/asistencia`, { fecha, registros });
  }
}
