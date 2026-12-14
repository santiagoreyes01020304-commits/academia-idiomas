import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api/comunicacion';

export interface Contacto { idUsuario: number; nombre: string; correo: string; rol: string; }

export interface Mensaje {
  idMensaje: number;
  asunto: string;
  contenido: string;
  fechaEnvio: string;
  leido: boolean;
  fechaLectura?: string | null;
  idRemitente: number;
  remitente: string;
  correoRemitente: string;
  idDestinatario: number;
  destinatario: string;
  correoDestinatario: string;
}

export interface Aviso {
  idAviso?: number;
  titulo: string;
  contenido: string;
  dirigidoA: string;
  prioridad: string;
  activo?: boolean;
  fechaPublicacion?: string;
  autor?: string;
}

export interface Notificacion {
  idNotificacion: number;
  tipo: string;
  titulo: string;
  mensaje?: string | null;
  ruta?: string | null;
  leida: boolean;
  fecha: string;
}

export interface ResumenComunicacion {
  mensajesNoLeidos: number;
  notificacionesNoLeidas: number;
  notificaciones: Notificacion[];
}

@Injectable({ providedIn: 'root' })
export class ComunicacionService {
  constructor(private http: HttpClient) {}

  contactos(): Observable<Contacto[]> { return this.http.get<Contacto[]>(`${API}/contactos`); }

  mensajes(carpeta: 'entrada' | 'enviados'): Observable<Mensaje[]> {
    return this.http.get<Mensaje[]>(`${API}/mensajes`, { params: new HttpParams().set('carpeta', carpeta) });
  }

  leer(id: number): Observable<Mensaje> { return this.http.get<Mensaje>(`${API}/mensajes/${id}`); }

  enviar(datos: { destinatarios: number[]; asunto: string; contenido: string }): Observable<{ enviados: number }> {
    return this.http.post<{ enviados: number }>(`${API}/mensajes`, datos);
  }

  eliminarMensaje(id: number): Observable<void> { return this.http.delete<void>(`${API}/mensajes/${id}`); }

  avisos(): Observable<Aviso[]> { return this.http.get<Aviso[]>(`${API}/avisos`); }

  guardarAviso(aviso: Aviso): Observable<{ idAviso: number }> {
    return aviso.idAviso
      ? this.http.put<{ idAviso: number }>(`${API}/avisos/${aviso.idAviso}`, aviso)
      : this.http.post<{ idAviso: number }>(`${API}/avisos`, aviso);
  }

  eliminarAviso(id: number): Observable<void> { return this.http.delete<void>(`${API}/avisos/${id}`); }

  resumen(): Observable<ResumenComunicacion> { return this.http.get<ResumenComunicacion>(`${API}/resumen`); }

  marcarLeida(id: number): Observable<void> { return this.http.post<void>(`${API}/notificaciones/${id}/leida`, {}); }

  marcarTodasLeidas(): Observable<void> { return this.http.post<void>(`${API}/notificaciones/leidas`, {}); }
}
