import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CursoResumen, EvaluacionCurso, FilaEstudiante } from './seguimiento.service';
import { Aviso } from './comunicacion.service';

export interface CursoPortal {
  curso: CursoResumen;
  evaluaciones: EvaluacionCurso[];
  resultado: FilaEstudiante | null;
  historialAsistencia: { fecha: string; estado: string; observacion?: string | null }[];
}

export interface ResumenPortal {
  perfil: { nombre: string; correo: string; telefono?: string | null; academia: string };
  indicadores: { cursos: number; promedioGeneral: number | null; asistencia: number | null; saldoPendiente: number; totalPagado: number };
  cursos: CursoPortal[];
  aulas: { idAula: number; nombreAula: string; descripcion?: string; enlace: string; plataforma?: string; curso?: string }[];
  pagos: { idPago: number; fechaPago: string; concepto?: string; monto: number; metodoPago?: string; estado: string; referencia?: string }[];
  avisos: Aviso[];
  notaAprobacion: number;
}

@Injectable({ providedIn: 'root' })
export class PortalService {
  constructor(private http: HttpClient) {}

  resumen(): Observable<ResumenPortal> { return this.http.get<ResumenPortal>('http://localhost:8080/api/portal/resumen'); }
}
