import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

const API = 'http://localhost:8080/api';

export interface Plan {
  idPlan: number;
  codigo: string;
  nombre: string;
  descripcion?: string;
  precioMensual: number;
  maxEstudiantes: number | null;
  maxProfesores: number | null;
  maxCursos: number | null;
  destacado: boolean;
  caracteristicas: string[];
}

export interface RegistroAcademia {
  institucion: { nombreAcademia: string; correo: string; telefono?: string; pais: string; ciudad?: string; rnc?: string };
  propietario: { nombre: string; apellido: string; correo: string; clave: string };
  idPlan: number | null;
  pago: { metodo: string };
  aceptaTerminos: boolean;
}

export interface ResultadoRegistro {
  idAcademia: number;
  academia: string;
  propietario: string;
  correo: string;
  plan: string;
  estado: string;
  fechaFin: string;
  referencia: string;
}

export interface SuscripcionActual {
  idSuscripcion: number;
  plan: Plan;
  estado: string;
  fechaInicio: string;
  fechaFin: string;
  diasRestantes: number;
  metodoPago: string;
  referencia: string;
  fechaRegistro: string;
}

export interface DatosSuscripcion {
  academia: string;
  suscripcion: SuscripcionActual | null;
  uso: { estudiantes: number; profesores: number; cursos: number };
  planes: Plan[];
  historial: SuscripcionActual[];
}

@Injectable({ providedIn: 'root' })
export class SaasService {
  constructor(private http: HttpClient) {}

  planes(): Observable<Plan[]> { return this.http.get<Plan[]>(`${API}/publico/planes`); }

  registrar(datos: RegistroAcademia): Observable<ResultadoRegistro> {
    return this.http.post<ResultadoRegistro>(`${API}/publico/registro`, datos);
  }

  suscripcion(): Observable<DatosSuscripcion> { return this.http.get<DatosSuscripcion>(`${API}/suscripcion`); }

  cambiarPlan(idPlan: number, metodoPago: string): Observable<SuscripcionActual> {
    return this.http.put<SuscripcionActual>(`${API}/suscripcion/plan`, { idPlan, metodoPago });
  }
}
