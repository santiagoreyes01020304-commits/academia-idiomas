import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api/mantenimiento';

export interface DatosAcademia {
  idAcademia?: number;
  nombreAcademia: string;
  rnc?: string | null;
  correo: string;
  telefono?: string | null;
  direccion?: string | null;
  logoUrl?: string | null;
  estado?: boolean;
  fechaRegistro?: string;
}

export interface PeriodoAcademico {
  idPeriodo?: number;
  nombre: string;
  fechaInicio: string | null;
  fechaFin: string | null;
  estado: 'PLANIFICADO' | 'ACTIVO' | 'CERRADO';
  descripcion?: string | null;
}

export interface ConceptoPago {
  idConcepto?: number;
  nombre: string;
  tipo: string;
  monto: number | null;
  descripcion?: string | null;
  activo: boolean;
}

export interface MetodoPago {
  idMetodoPago?: number;
  nombre: string;
  descripcion?: string | null;
  activo: boolean;
}

export interface RevisionDiagnostico {
  clave: string;
  titulo: string;
  valor: number;
  nivel: 'ok' | 'advertencia' | 'critico' | 'info';
  recomendacion: string;
  ruta: string | null;
}

export interface Diagnostico {
  generadoEn: string;
  puntuacion: number;
  criticos: number;
  advertencias: number;
  conteos: { usuarios: number; estudiantes: number; cursos: number; pagosPendientes: number };
  revisiones: RevisionDiagnostico[];
}

@Injectable({ providedIn: 'root' })
export class MantenimientoService {

  constructor(private http: HttpClient) {}

  // Datos de la academia
  obtenerAcademia(): Observable<DatosAcademia> {
    return this.http.get<DatosAcademia>(`${API}/academia`);
  }

  actualizarAcademia(datos: DatosAcademia): Observable<DatosAcademia> {
    return this.http.put<DatosAcademia>(`${API}/academia`, datos);
  }

  // Períodos
  listarPeriodos(): Observable<PeriodoAcademico[]> {
    return this.http.get<PeriodoAcademico[]>(`${API}/periodos`);
  }

  guardarPeriodo(periodo: PeriodoAcademico): Observable<PeriodoAcademico> {
    return periodo.idPeriodo
      ? this.http.put<PeriodoAcademico>(`${API}/periodos/${periodo.idPeriodo}`, periodo)
      : this.http.post<PeriodoAcademico>(`${API}/periodos`, periodo);
  }

  eliminarPeriodo(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/periodos/${id}`);
  }

  // Conceptos de cobro
  listarConceptos(): Observable<ConceptoPago[]> {
    return this.http.get<ConceptoPago[]>(`${API}/conceptos`);
  }

  guardarConcepto(concepto: ConceptoPago): Observable<ConceptoPago> {
    return concepto.idConcepto
      ? this.http.put<ConceptoPago>(`${API}/conceptos/${concepto.idConcepto}`, concepto)
      : this.http.post<ConceptoPago>(`${API}/conceptos`, concepto);
  }

  eliminarConcepto(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/conceptos/${id}`);
  }

  // Métodos de pago
  listarMetodos(soloActivos = false): Observable<MetodoPago[]> {
    return this.http.get<MetodoPago[]>(`${API}/metodos-pago`, { params: new HttpParams().set('soloActivos', soloActivos) });
  }

  guardarMetodo(metodo: MetodoPago): Observable<MetodoPago> {
    return metodo.idMetodoPago
      ? this.http.put<MetodoPago>(`${API}/metodos-pago/${metodo.idMetodoPago}`, metodo)
      : this.http.post<MetodoPago>(`${API}/metodos-pago`, metodo);
  }

  agregarMetodosPredeterminados(): Observable<MetodoPago[]> {
    return this.http.post<MetodoPago[]>(`${API}/metodos-pago/predeterminados`, {});
  }

  eliminarMetodo(id: number): Observable<void> {
    return this.http.delete<void>(`${API}/metodos-pago/${id}`);
  }

  // Diagnóstico, tareas y respaldo
  diagnostico(): Observable<Diagnostico> {
    return this.http.get<Diagnostico>(`${API}/diagnostico`);
  }

  marcarPagosVencidos(dias: number): Observable<{ actualizados: number; dias: number }> {
    return this.http.post<{ actualizados: number; dias: number }>(
      `${API}/tareas/marcar-pagos-vencidos`, {}, { params: new HttpParams().set('dias', dias) });
  }

  respaldo(): Observable<Record<string, unknown>> {
    return this.http.get<Record<string, unknown>>(`${API}/respaldo`);
  }
}
