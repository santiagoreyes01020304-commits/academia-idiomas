import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { mensajeDeError } from '../../services/academico.service';
import {
  ConceptoPago,
  DatosAcademia,
  Diagnostico,
  MantenimientoService,
  MetodoPago,
  PeriodoAcademico
} from '../../services/mantenimiento.service';

type Seccion = 'academia' | 'periodos' | 'conceptos' | 'metodos' | 'diagnostico';
type Modal = 'periodo' | 'concepto' | 'metodo' | null;

export const TIPOS_CONCEPTO = [
  { valor: 'INSCRIPCION', etiqueta: 'Inscripción' },
  { valor: 'MENSUALIDAD', etiqueta: 'Mensualidad' },
  { valor: 'MATERIAL', etiqueta: 'Material' },
  { valor: 'EXAMEN', etiqueta: 'Examen' },
  { valor: 'OTRO', etiqueta: 'Otro' }
];

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-mantenimiento',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, Icono, Contador],
  templateUrl: './mantenimiento.html',
  styleUrl: './mantenimiento.scss'
})
export class Mantenimiento implements OnInit {

  readonly secciones: { clave: Seccion; titulo: string; icono: string; descripcion: string }[] = [
    { clave: 'academia', titulo: 'Datos de la academia', icono: 'academia', descripcion: 'Identidad y contacto institucional' },
    { clave: 'periodos', titulo: 'Períodos académicos', icono: 'calendario', descripcion: 'Ciclos y período en curso' },
    { clave: 'conceptos', titulo: 'Conceptos de cobro', icono: 'dinero', descripcion: 'Tarifas de inscripción y mensualidad' },
    { clave: 'metodos', titulo: 'Métodos de pago', icono: 'pago', descripcion: 'Formas de pago aceptadas' },
    { clave: 'diagnostico', titulo: 'Diagnóstico y respaldo', icono: 'escudo', descripcion: 'Salud de los datos y copia de seguridad' }
  ];
  readonly tipos = TIPOS_CONCEPTO;

  seccion: Seccion = 'academia';
  modal: Modal = null;
  guardando = false;
  mensaje = '';
  error = '';

  academia: DatosAcademia | null = null;
  formAcademia: DatosAcademia = { nombreAcademia: '', correo: '' };

  periodos: PeriodoAcademico[] = [];
  formPeriodo: PeriodoAcademico = this.periodoVacio();

  conceptos: ConceptoPago[] = [];
  formConcepto: ConceptoPago = this.conceptoVacio();

  metodos: MetodoPago[] = [];
  formMetodo: MetodoPago = this.metodoVacio();

  diagnostico: Diagnostico | null = null;
  diasVencimiento = 30;
  cargandoDiagnostico = false;

  constructor(private servicio: MantenimientoService) {}

  ngOnInit(): void {
    this.cargarAcademia();
    this.cargarPeriodos();
    this.cargarConceptos();
    this.cargarMetodos();
    this.cargarDiagnostico();
  }

  // ---------- Navegación ----------

  irA(seccion: Seccion): void {
    this.seccion = seccion;
    this.limpiarMensajes();
    if (seccion === 'diagnostico') {
      this.cargarDiagnostico();
    }
  }

  // ---------- Datos de la academia ----------

  cargarAcademia(): void {
    this.servicio.obtenerAcademia().subscribe({
      next: a => {
        this.academia = a;
        this.formAcademia = { ...a };
      },
      error: e => (this.error = mensajeDeError(e, 'No se pudieron cargar los datos de la academia.'))
    });
  }

  get academiaModificada(): boolean {
    if (!this.academia) return false;
    const campos: (keyof DatosAcademia)[] = ['nombreAcademia', 'rnc', 'correo', 'telefono', 'direccion', 'logoUrl'];
    return campos.some(c => (this.academia?.[c] ?? '') !== (this.formAcademia[c] ?? ''));
  }

  get logoValido(): boolean {
    const logo = (this.formAcademia.logoUrl || '').trim();
    return !logo || logo.startsWith('https://');
  }

  guardarAcademia(): void {
    if (!this.formAcademia.nombreAcademia?.trim() || !this.formAcademia.correo?.trim()) {
      this.error = 'El nombre y el correo institucional son obligatorios.';
      return;
    }
    if (!this.logoValido) {
      this.error = 'El enlace del logo debe comenzar con https://';
      return;
    }
    this.guardando = true;
    this.servicio.actualizarAcademia(this.formAcademia).subscribe({
      next: a => {
        this.academia = a;
        this.formAcademia = { ...a };
        this.exito('Datos de la academia actualizados.');
      },
      error: e => this.fallo(e, 'No se pudieron guardar los datos.')
    });
  }

  descartarAcademia(): void {
    if (this.academia) this.formAcademia = { ...this.academia };
  }

  // ---------- Períodos ----------

  cargarPeriodos(): void {
    this.servicio.listarPeriodos().subscribe({
      next: p => (this.periodos = p),
      error: () => (this.periodos = [])
    });
  }

  get periodoActivo(): PeriodoAcademico | undefined {
    return this.periodos.find(p => p.estado === 'ACTIVO');
  }

  avancePeriodo(p: PeriodoAcademico): number {
    if (!p.fechaInicio || !p.fechaFin) return 0;
    const inicio = new Date(p.fechaInicio).getTime();
    const fin = new Date(p.fechaFin).getTime();
    const hoy = Date.now();
    if (hoy <= inicio) return 0;
    if (hoy >= fin) return 100;
    return Math.round(((hoy - inicio) / (fin - inicio)) * 100);
  }

  diasRestantes(p: PeriodoAcademico): number {
    if (!p.fechaFin) return 0;
    return Math.max(0, Math.ceil((new Date(p.fechaFin).getTime() - Date.now()) / 86400000));
  }

  nuevoPeriodo(): void {
    this.formPeriodo = this.periodoVacio();
    this.abrirModal('periodo');
  }

  editarPeriodo(p: PeriodoAcademico): void {
    this.formPeriodo = { ...p };
    this.abrirModal('periodo');
  }

  guardarPeriodo(): void {
    const f = this.formPeriodo;
    if (!f.nombre?.trim() || !f.fechaInicio || !f.fechaFin) {
      this.error = 'Completa el nombre y las fechas del período.';
      return;
    }
    if (f.fechaFin <= f.fechaInicio) {
      this.error = 'La fecha de fin debe ser posterior a la de inicio.';
      return;
    }
    this.guardando = true;
    this.servicio.guardarPeriodo(f).subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarPeriodos();
        this.exito(f.idPeriodo ? 'Período actualizado.' : 'Período creado.');
      },
      error: e => this.fallo(e, 'No se pudo guardar el período.')
    });
  }

  cambiarEstadoPeriodo(p: PeriodoAcademico, estado: PeriodoAcademico['estado']): void {
    this.servicio.guardarPeriodo({ ...p, estado }).subscribe({
      next: () => {
        this.cargarPeriodos();
        this.exito(`Período ${estado === 'ACTIVO' ? 'activado' : estado === 'CERRADO' ? 'cerrado' : 'actualizado'}.`);
      },
      error: e => this.fallo(e, 'No se pudo cambiar el estado del período.')
    });
  }

  eliminarPeriodo(p: PeriodoAcademico): void {
    if (!p.idPeriodo || !confirm(`¿Eliminar el período "${p.nombre}"?`)) return;
    this.servicio.eliminarPeriodo(p.idPeriodo).subscribe({
      next: () => {
        this.cargarPeriodos();
        this.exito('Período eliminado.');
      },
      error: e => this.fallo(e, 'No se pudo eliminar el período.')
    });
  }

  // ---------- Conceptos ----------

  cargarConceptos(): void {
    this.servicio.listarConceptos().subscribe({
      next: c => (this.conceptos = c),
      error: () => (this.conceptos = [])
    });
  }

  etiquetaTipo(tipo: string): string {
    return this.tipos.find(t => t.valor === tipo)?.etiqueta ?? tipo;
  }

  get totalTarifasActivas(): number {
    return this.conceptos.filter(c => c.activo).length;
  }

  nuevoConcepto(): void {
    this.formConcepto = this.conceptoVacio();
    this.abrirModal('concepto');
  }

  editarConcepto(c: ConceptoPago): void {
    this.formConcepto = { ...c };
    this.abrirModal('concepto');
  }

  guardarConcepto(): void {
    const f = this.formConcepto;
    if (!f.nombre?.trim() || f.monto === null || f.monto === undefined || f.monto < 0) {
      this.error = 'Indica el nombre y un monto mayor o igual que cero.';
      return;
    }
    this.guardando = true;
    this.servicio.guardarConcepto(f).subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarConceptos();
        this.exito(f.idConcepto ? 'Concepto actualizado.' : 'Concepto creado.');
      },
      error: e => this.fallo(e, 'No se pudo guardar el concepto.')
    });
  }

  alternarConcepto(c: ConceptoPago): void {
    this.servicio.guardarConcepto({ ...c, activo: !c.activo }).subscribe({
      next: () => this.cargarConceptos(),
      error: e => this.fallo(e, 'No se pudo cambiar el estado.')
    });
  }

  eliminarConcepto(c: ConceptoPago): void {
    if (!c.idConcepto || !confirm(`¿Eliminar el concepto "${c.nombre}"?`)) return;
    this.servicio.eliminarConcepto(c.idConcepto).subscribe({
      next: () => {
        this.cargarConceptos();
        this.exito('Concepto eliminado.');
      },
      error: e => this.fallo(e, 'No se pudo eliminar el concepto.')
    });
  }

  // ---------- Métodos de pago ----------

  cargarMetodos(): void {
    this.servicio.listarMetodos().subscribe({
      next: m => (this.metodos = m),
      error: () => (this.metodos = [])
    });
  }

  nuevoMetodo(): void {
    this.formMetodo = this.metodoVacio();
    this.abrirModal('metodo');
  }

  editarMetodo(m: MetodoPago): void {
    this.formMetodo = { ...m };
    this.abrirModal('metodo');
  }

  guardarMetodo(): void {
    if (!this.formMetodo.nombre?.trim()) {
      this.error = 'Indica el nombre del método de pago.';
      return;
    }
    this.guardando = true;
    this.servicio.guardarMetodo(this.formMetodo).subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarMetodos();
        this.exito('Método de pago guardado.');
      },
      error: e => this.fallo(e, 'No se pudo guardar el método de pago.')
    });
  }

  agregarPredeterminados(): void {
    this.guardando = true;
    this.servicio.agregarMetodosPredeterminados().subscribe({
      next: m => {
        this.metodos = m;
        this.exito('Métodos predeterminados agregados.');
      },
      error: e => this.fallo(e, 'No se pudieron agregar los métodos.')
    });
  }

  alternarMetodo(m: MetodoPago): void {
    this.servicio.guardarMetodo({ ...m, activo: !m.activo }).subscribe({
      next: () => this.cargarMetodos(),
      error: e => this.fallo(e, 'No se pudo cambiar el estado.')
    });
  }

  eliminarMetodo(m: MetodoPago): void {
    if (!m.idMetodoPago || !confirm(`¿Eliminar el método "${m.nombre}"?`)) return;
    this.servicio.eliminarMetodo(m.idMetodoPago).subscribe({
      next: () => {
        this.cargarMetodos();
        this.exito('Método de pago eliminado.');
      },
      error: e => this.fallo(e, 'No se pudo eliminar el método.')
    });
  }

  iconoMetodo(nombre: string): string {
    const n = nombre.toUpperCase();
    if (n.includes('TARJETA')) return 'pago';
    if (n.includes('TRANSF') || n.includes('DEPÓSITO') || n.includes('DEPOSITO')) return 'tendencia';
    return 'dinero';
  }

  // ---------- Diagnóstico y respaldo ----------

  cargarDiagnostico(): void {
    this.cargandoDiagnostico = true;
    this.servicio.diagnostico().subscribe({
      next: d => {
        this.diagnostico = d;
        this.cargandoDiagnostico = false;
      },
      error: e => {
        this.cargandoDiagnostico = false;
        this.error = mensajeDeError(e, 'No se pudo obtener el diagnóstico.');
      }
    });
  }

  get colorPuntuacion(): string {
    const p = this.diagnostico?.puntuacion ?? 0;
    return p >= 85 ? '#10b981' : p >= 60 ? '#f59e0b' : '#ef4444';
  }

  marcarVencidos(): void {
    if (!confirm(`¿Marcar como VENCIDO cada pago PENDIENTE con más de ${this.diasVencimiento} días?`)) return;
    this.guardando = true;
    this.servicio.marcarPagosVencidos(this.diasVencimiento).subscribe({
      next: r => {
        this.exito(`${r.actualizados} pago(s) marcados como vencidos.`);
        this.cargarDiagnostico();
      },
      error: e => this.fallo(e, 'No se pudo ejecutar la tarea.')
    });
  }

  descargarRespaldo(): void {
    this.guardando = true;
    this.servicio.respaldo().subscribe({
      next: datos => {
        const blob = new Blob([JSON.stringify(datos, null, 2)], { type: 'application/json' });
        const enlace = document.createElement('a');
        const fecha = new Date().toISOString().slice(0, 10);
        enlace.href = URL.createObjectURL(blob);
        enlace.download = `respaldo-academia-${fecha}.json`;
        enlace.click();
        URL.revokeObjectURL(enlace.href);
        this.exito('Respaldo descargado.');
      },
      error: e => this.fallo(e, 'No se pudo generar el respaldo.')
    });
  }

  // ---------- Utilidades ----------

  abrirModal(tipo: Modal): void {
    this.limpiarMensajes();
    this.modal = tipo;
  }

  cerrarModal(): void {
    this.modal = null;
  }

  private exito(texto: string): void {
    this.guardando = false;
    this.error = '';
    this.mensaje = texto;
    setTimeout(() => {
      if (this.mensaje === texto) this.mensaje = '';
    }, 3500);
  }

  private fallo(e: unknown, porDefecto: string): void {
    this.guardando = false;
    this.mensaje = '';
    this.error = mensajeDeError(e, porDefecto);
  }

  private limpiarMensajes(): void {
    this.mensaje = '';
    this.error = '';
  }

  private periodoVacio(): PeriodoAcademico {
    return { nombre: '', fechaInicio: null, fechaFin: null, estado: 'PLANIFICADO', descripcion: '' };
  }

  private conceptoVacio(): ConceptoPago {
    return { nombre: '', tipo: 'MENSUALIDAD', monto: null, descripcion: '', activo: true };
  }

  private metodoVacio(): MetodoPago {
    return { nombre: '', descripcion: '', activo: true };
  }
}
