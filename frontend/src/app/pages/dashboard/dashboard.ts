import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, catchError, of } from 'rxjs';

import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { AcademiaService } from '../../services/academia.service';
import { UsuarioService } from '../../services/usuario.service';
import { EstudianteService } from '../../services/estudiante';
import { ProfesorService } from '../../services/profesor.service';
import { CandidatoService } from '../../services/candidato.service';
import {
  AcademicoService,
  Matricula,
  Pago,
  RegistroAuditoria
} from '../../services/academico.service';

type Tono = 'azul' | 'verde' | 'morado' | 'ambar' | 'rosa' | 'cian';

interface Indicador {
  clave: string;
  titulo: string;
  icono: string;
  detalle: string;
  valor: number | string | null;
  ruta: string;
  tono: Tono;
}

interface Modulo {
  ruta: string;
  icono: string;
  titulo: string;
  descripcion: string;
  soloAdmin: boolean;
  tono: Tono;
}

interface Barra {
  etiqueta: string;
  valor: number;
  porcentaje: number;
}

interface Segmento {
  etiqueta: string;
  valor: number;
  color: string;
  desfase: number;
  longitud: number;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, Icono, Contador],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard implements OnInit {

  readonly rol = (localStorage.getItem('rol') || 'ADMIN').toUpperCase();
  readonly esAdmin = this.rol === 'ADMIN';
  readonly esPlataforma = localStorage.getItem('plataforma') === 'true';
  readonly nombreCorto = (localStorage.getItem('correo') || 'usuario').split('@')[0];
  readonly saludo = this.obtenerSaludo();
  readonly hoy = new Date();
  readonly fechaTexto = this.hoy.toLocaleDateString('es-DO', { weekday: 'long', day: 'numeric', month: 'long' });

  // Circunferencia del anillo (r = 15.9155 → 100 unidades)
  readonly circunferencia = 100;

  indicadores: Indicador[] = [];
  actividad: RegistroAuditoria[] = [];
  totalCobrado: number | null = null;
  pagosPendientes: number | null = null;
  porcentajeCobrado = 0;

  ingresosMensuales: Barra[] = [];
  maximoMensual = 0;
  estadoPagos: Segmento[] = [];
  totalPagos = 0;
  inscripcionesPorCurso: Barra[] = [];
  cargandoGraficos = true;

  readonly modulos: Modulo[] = [
    { ruta: '/academias', icono: 'academia', titulo: 'Academias', descripcion: 'Instituciones vinculadas a la plataforma.', soloAdmin: true, tono: 'azul' },
    { ruta: '/usuarios', icono: 'usuarios', titulo: 'Usuarios', descripcion: 'Cuentas, estados y roles.', soloAdmin: true, tono: 'cian' },
    { ruta: '/estudiantes', icono: 'estudiante', titulo: 'Estudiantes', descripcion: 'Perfiles de los estudiantes.', soloAdmin: true, tono: 'verde' },
    { ruta: '/candidatos', icono: 'candidato', titulo: 'Candidatos', descripcion: 'Evaluación APTO / NO APTO.', soloAdmin: true, tono: 'ambar' },
    { ruta: '/profesores', icono: 'profesor', titulo: 'Profesores', descripcion: 'Expedientes y especialidades.', soloAdmin: true, tono: 'morado' },
    { ruta: '/idiomas', icono: 'idioma', titulo: 'Idiomas y niveles', descripcion: 'Catálogo MCER A1–C2.', soloAdmin: true, tono: 'cian' },
    { ruta: '/cursos', icono: 'curso', titulo: 'Cursos', descripcion: 'Oferta por idioma, nivel y profesor.', soloAdmin: false, tono: 'azul' },
    { ruta: '/inscripciones', icono: 'inscripcion', titulo: 'Inscripciones', descripcion: 'Matrícula de estudiantes.', soloAdmin: true, tono: 'verde' },
    { ruta: '/pagos', icono: 'pago', titulo: 'Pagos', descripcion: 'Cobros y pagos pendientes.', soloAdmin: true, tono: 'rosa' },
    { ruta: '/aulas', icono: 'aula', titulo: 'Aulas virtuales', descripcion: 'Zoom, Google Meet o Jitsi.', soloAdmin: false, tono: 'morado' },
    { ruta: '/mantenimiento', icono: 'ajustes', titulo: 'Mantenimiento', descripcion: 'Configuración y salud de los datos.', soloAdmin: true, tono: 'cian' },
    { ruta: '/auditoria', icono: 'auditoria', titulo: 'Auditoría', descripcion: 'Eventos de seguridad.', soloAdmin: true, tono: 'ambar' }
  ];

  constructor(
    private academiaService: AcademiaService,
    private usuarioService: UsuarioService,
    private estudianteService: EstudianteService,
    private profesorService: ProfesorService,
    private candidatoService: CandidatoService,
    private academico: AcademicoService
  ) {}

  ngOnInit(): void {
    if (this.esAdmin) {
      this.indicadores = [
        { clave: 'estudiantes', titulo: 'Estudiantes', icono: 'estudiante', detalle: 'Perfiles registrados', valor: null, ruta: '/estudiantes', tono: 'azul' },
        { clave: 'profesores', titulo: 'Profesores', icono: 'profesor', detalle: 'Cuerpo docente', valor: null, ruta: '/profesores', tono: 'morado' },
        { clave: 'cursos', titulo: 'Cursos', icono: 'curso', detalle: 'Oferta académica', valor: null, ruta: '/cursos', tono: 'cian' },
        { clave: 'inscripciones', titulo: 'Inscripciones', icono: 'inscripcion', detalle: 'Matrículas registradas', valor: null, ruta: '/inscripciones', tono: 'verde' },
        { clave: 'candidatos', titulo: 'Candidatos', icono: 'candidato', detalle: 'En selección', valor: null, ruta: '/candidatos', tono: 'ambar' },
        { clave: 'aulas', titulo: 'Aulas virtuales', icono: 'aula', detalle: 'Aulas creadas', valor: null, ruta: '/aulas', tono: 'rosa' },
        { clave: 'usuarios', titulo: 'Usuarios', icono: 'usuarios', detalle: 'Cuentas activas', valor: null, ruta: '/usuarios', tono: 'azul' },
        ...(this.esPlataforma ? [{ clave: 'academias', titulo: 'Academias', icono: 'academia', detalle: 'Academias clientes', valor: null, ruta: '/academias', tono: 'morado' }] : [])
      ] as Indicador[];

      if (this.esPlataforma) this.contar('academias', this.academiaService.listar());
      this.contar('usuarios', this.usuarioService.listar());
      this.contar('estudiantes', this.estudianteService.listar());
      this.contar('profesores', this.profesorService.listar());
      this.contar('candidatos', this.candidatoService.listar());
      this.contar('cursos', this.academico.listarCursos());
      this.contar('aulas', this.academico.listarAulas());

      this.academico.listarMatriculas().pipe(catchError(() => of(null))).subscribe(matriculas => {
        this.fijar('inscripciones', matriculas);
        this.calcularInscripciones(matriculas ?? []);
      });

      this.academico.listarPagos().pipe(catchError(() => of([] as Pago[]))).subscribe(pagos => {
        this.calcularPagos(pagos);
        this.cargandoGraficos = false;
      });

      this.academico.listarAuditoria().pipe(catchError(() => of([] as RegistroAuditoria[]))).subscribe(registros => {
        this.actividad = registros.slice(0, 7);
      });
    } else {
      this.indicadores = [
        { clave: 'cursos', titulo: 'Cursos', icono: 'curso', detalle: 'Cursos disponibles', valor: null, ruta: '/cursos', tono: 'azul' },
        { clave: 'aulas', titulo: 'Aulas virtuales', icono: 'aula', detalle: 'Clases en línea', valor: null, ruta: '/aulas', tono: 'morado' }
      ];

      this.contar('cursos', this.academico.listarCursos());
      this.contar('aulas', this.academico.listarAulas());
      this.cargandoGraficos = false;
    }
  }

  get modulosVisibles(): Modulo[] {
    return this.modulos.filter(m => (m.ruta !== '/academias' || this.esPlataforma) && (this.esAdmin || !m.soloAdmin));
  }

  esNumero(valor: unknown): boolean {
    return typeof valor === 'number';
  }

  esFallido(registro: RegistroAuditoria): boolean {
    return (registro.accion || '').toUpperCase().includes('FALLID');
  }

  // ---------- Cálculos para los gráficos ----------

  private calcularPagos(pagos: Pago[]): void {
    const pagados = pagos.filter(p => p.estado === 'PAGADO');
    this.totalCobrado = pagados.reduce((t, p) => t + Number(p.monto || 0), 0);
    this.pagosPendientes = pagos.filter(p => p.estado === 'PENDIENTE' || p.estado === 'VENCIDO').length;

    const totalEsperado = pagos
      .filter(p => p.estado !== 'ANULADO')
      .reduce((t, p) => t + Number(p.monto || 0), 0);
    this.porcentajeCobrado = totalEsperado > 0 ? Math.round((this.totalCobrado / totalEsperado) * 100) : 0;

    // Ingresos de los últimos 6 meses
    const meses: Barra[] = [];
    for (let i = 5; i >= 0; i--) {
      const fecha = new Date(this.hoy.getFullYear(), this.hoy.getMonth() - i, 1);
      const valor = pagados
        .filter(p => {
          const f = p.fechaPago ? new Date(p.fechaPago) : null;
          return f && f.getFullYear() === fecha.getFullYear() && f.getMonth() === fecha.getMonth();
        })
        .reduce((t, p) => t + Number(p.monto || 0), 0);
      const etiqueta = fecha.toLocaleDateString('es-DO', { month: 'short' }).replace('.', '');
      meses.push({ etiqueta: etiqueta.charAt(0).toUpperCase() + etiqueta.slice(1), valor, porcentaje: 0 });
    }
    this.maximoMensual = Math.max(...meses.map(m => m.valor), 0);
    meses.forEach(m => (m.porcentaje = this.maximoMensual > 0 ? Math.max((m.valor / this.maximoMensual) * 100, m.valor > 0 ? 6 : 0) : 0));
    this.ingresosMensuales = meses;

    // Distribución por estado (anillo)
    const estados = [
      { etiqueta: 'Pagados', clave: 'PAGADO', color: '#10b981' },
      { etiqueta: 'Pendientes', clave: 'PENDIENTE', color: '#f59e0b' },
      { etiqueta: 'Vencidos', clave: 'VENCIDO', color: '#ef4444' },
      { etiqueta: 'Anulados', clave: 'ANULADO', color: '#94a3b8' }
    ];
    this.totalPagos = pagos.length;
    let acumulado = 0;
    this.estadoPagos = estados.map(e => {
      const valor = pagos.filter(p => p.estado === e.clave).length;
      const longitud = this.totalPagos > 0 ? (valor / this.totalPagos) * this.circunferencia : 0;
      const segmento: Segmento = { etiqueta: e.etiqueta, valor, color: e.color, desfase: -acumulado, longitud };
      acumulado += longitud;
      return segmento;
    });
  }

  private calcularInscripciones(matriculas: Matricula[]): void {
    const conteo = new Map<string, number>();

    for (const m of matriculas) {
      const nombre = (m.curso as { nombreCurso?: string } | null)?.nombreCurso || 'Sin curso';
      conteo.set(nombre, (conteo.get(nombre) || 0) + 1);
    }

    const lista = [...conteo.entries()]
      .map(([etiqueta, valor]) => ({ etiqueta, valor, porcentaje: 0 }))
      .sort((a, b) => b.valor - a.valor)
      .slice(0, 5);
    const maximo = Math.max(...lista.map(l => l.valor), 1);
    lista.forEach(l => (l.porcentaje = (l.valor / maximo) * 100));
    this.inscripcionesPorCurso = lista;
  }

  // Cuenta los registros de un módulo; si falla, muestra un guion.
  private contar(clave: string, origen: Observable<unknown[]>): void {
    origen.pipe(catchError(() => of(null))).subscribe(lista => this.fijar(clave, lista));
  }

  private fijar(clave: string, lista: unknown[] | null): void {
    const indicador = this.indicadores.find(i => i.clave === clave);

    if (indicador) {
      indicador.valor = lista ? lista.length : '—';
    }
  }

  private obtenerSaludo(): string {
    const hora = new Date().getHours();

    if (hora < 12) {
      return 'Buenos días';
    }

    return hora < 18 ? 'Buenas tardes' : 'Buenas noches';
  }
}
