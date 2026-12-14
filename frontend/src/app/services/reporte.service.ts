import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api/reportes';

export type TipoReporte = 'ingresos' | 'morosidad' | 'matricula' | 'rendimiento' | 'estudiantes';

export interface ColumnaReporte { clave: string; titulo: string; tipo: 'texto' | 'fecha' | 'dinero' | 'numero' | 'porcentaje' | 'estado'; }

export interface SerieReporte { titulo: string; puntos: { etiqueta: string; valor: number }[]; }

export interface Reporte {
  tipo: TipoReporte;
  titulo: string;
  academia: string;
  generadoEn: string;
  generadoPor: string;
  desde?: string;
  hasta?: string;
  columnas: ColumnaReporte[];
  filas: Record<string, any>[];
  totales: Record<string, number>;
  grafico?: SerieReporte;
  grafico2?: SerieReporte;
}

@Injectable({ providedIn: 'root' })
export class ReporteService {
  constructor(private http: HttpClient) {}

  generar(tipo: TipoReporte, desde?: string, hasta?: string): Observable<Reporte> {
    let params = new HttpParams();
    if (desde) params = params.set('desde', desde);
    if (hasta) params = params.set('hasta', hasta);
    return this.http.get<Reporte>(`${API}/${tipo}`, { params });
  }
}
