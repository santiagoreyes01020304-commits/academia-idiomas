import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api/aptiadoc';
const PUBLICO = 'http://localhost:8080/api/publico/aptiadoc';

export interface EstadoIa {
  configurado: boolean;
  habilitado: boolean;
  disponible: boolean;
  proveedor: string;
  variableClave: string;
  modelo: string;
  limiteHora: number;
  mensajesUltimaHora: number;
  usoMes?: number;
  cuotaMes?: number;
  origenCuota?: string;
  porcentaje?: number;
}

export interface ConsumoIa extends EstadoIa {
  academia: string;
  porFuncion: { funcion: string; llamadas: number; tokens: number; errores: number }[];
  historial: { anio: number; mes: number; llamadas: number; tokens: number }[];
  ultimos: { fecha: string; funcion: string; usuario: string; tokens: number; exito: boolean; codigoError?: string; duracionMs?: number }[];
}

export interface AcademiaIa {
  idAcademia: number;
  academia: string;
  activa: boolean;
  habilitado: boolean;
  usoMes: number;
  cuotaMes: number;
  cuotaPropia: number | null;
  origenCuota: string;
  limiteHora: number | null;
  porcentaje: number;
}

export interface ConsumoPlataforma {
  configurado: boolean;
  proveedor: string;
  modelo: string;
  usoPublicoMes: number;
  cuotaPublicaMes: number;
  academias: AcademiaIa[];
}

export interface ConversacionIa { idConversacion: number; titulo: string; tipo: 'ASISTENTE' | 'PRACTICA'; fechaActualizacion: string; }
export interface MensajeChat { emisor: 'USUARIO' | 'ASISTENTE'; contenido: string; fecha?: string; }
export interface ConversacionDetalle extends ConversacionIa { mensajes: MensajeChat[]; }
export interface RespuestaChat extends ConversacionIa { respuesta: string; modelo: string; }
export interface EntradaConocimiento { idDocumento?: number; titulo: string; contenido: string; publico: boolean; activo: boolean; fechaActualizacion?: string; }

export interface PruebaIa { respuesta: string; proveedor: string; modelo: string; tokens: number; milisegundos: number; }

/** AptiaDoc AI: estado, consumo, cuotas y prueba de conexión (Fase 3). */
@Injectable({ providedIn: 'root' })
export class AptiaDocService {
  constructor(private http: HttpClient) {}

  estado(): Observable<EstadoIa> { return this.http.get<EstadoIa>(`${API}/estado`); }
  consumo(): Observable<ConsumoIa> { return this.http.get<ConsumoIa>(`${API}/consumo`); }
  consumoAcademias(): Observable<ConsumoPlataforma> { return this.http.get<ConsumoPlataforma>(`${API}/consumo/academias`); }
  actualizarAcademia(id: number, datos: { cuotaTokensMes: number | null; limiteMensajesHora: number | null }): Observable<unknown> {
    return this.http.put(`${API}/consumo/academias/${id}`, datos);
  }
  configurar(habilitado: boolean): Observable<{ habilitado: boolean }> {
    return this.http.put<{ habilitado: boolean }>(`${API}/configuracion`, { habilitado });
  }
  probar(): Observable<PruebaIa> { return this.http.post<PruebaIa>(`${API}/prueba`, {}); }

  // Asistente (Fase 4)
  conversaciones(): Observable<ConversacionIa[]> { return this.http.get<ConversacionIa[]>(`${API}/asistente/conversaciones`); }
  conversacion(id: number): Observable<ConversacionDetalle> { return this.http.get<ConversacionDetalle>(`${API}/asistente/conversaciones/${id}`); }
  enviar(mensaje: string, idConversacion: number | null, tipo: string): Observable<RespuestaChat> {
    return this.http.post<RespuestaChat>(`${API}/asistente/mensajes`, { mensaje, idConversacion, tipo });
  }
  eliminarConversacion(id: number): Observable<void> { return this.http.delete<void>(`${API}/asistente/conversaciones/${id}`); }
  chatPublico(mensajes: { rol: 'user' | 'assistant'; contenido: string }[]): Observable<{ respuesta: string }> {
    return this.http.post<{ respuesta: string }>(`${PUBLICO}/chat`, { mensajes });
  }

  // Base de conocimiento
  conocimiento(ambito: string): Observable<EntradaConocimiento[]> {
    return this.http.get<EntradaConocimiento[]>(`${API}/conocimiento`, { params: { ambito } });
  }
  guardarConocimiento(e: EntradaConocimiento, ambito: string): Observable<EntradaConocimiento> {
    const cuerpo = { ...e, ambito };
    return e.idDocumento
      ? this.http.put<EntradaConocimiento>(`${API}/conocimiento/${e.idDocumento}`, cuerpo)
      : this.http.post<EntradaConocimiento>(`${API}/conocimiento`, cuerpo);
  }
  eliminarConocimiento(id: number, ambito: string): Observable<void> {
    return this.http.delete<void>(`${API}/conocimiento/${id}`, { params: { ambito } });
  }
}
