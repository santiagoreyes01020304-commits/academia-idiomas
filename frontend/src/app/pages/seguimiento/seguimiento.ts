import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import {
  AsistenciaDia, CursoResumen, DetalleCurso, EvaluacionCurso, FilaEstudiante, SeguimientoService
} from '../../services/seguimiento.service';
import { mensajeDeError } from '../../services/academico.service';

type Vista = 'calificaciones' | 'asistencia' | 'evaluaciones';

export const ESTADOS_ASISTENCIA = [
  { valor: 'PRESENTE', corto: 'P', etiqueta: 'Presente', clase: 'presente' },
  { valor: 'TARDE', corto: 'T', etiqueta: 'Tarde', clase: 'tarde' },
  { valor: 'AUSENTE', corto: 'A', etiqueta: 'Ausente', clase: 'ausente' },
  { valor: 'JUSTIFICADO', corto: 'J', etiqueta: 'Justificado', clase: 'justificado' }
];

/** Seguimiento académico: planilla de calificaciones, asistencia y evaluaciones por curso. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-seguimiento',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './seguimiento.html',
  styleUrl: './seguimiento.scss'
})
export class Seguimiento implements OnInit {
  readonly estadosAsistencia = ESTADOS_ASISTENCIA;

  cursos: CursoResumen[] = [];
  cargando = true;
  error = '';
  mensaje = '';
  guardando = false;

  cursoActual: CursoResumen | null = null;
  vista: Vista = 'calificaciones';
  detalle: DetalleCurso | null = null;
  notas: Record<string, number | null> = {};
  cambios = new Set<string>();

  asistencia: AsistenciaDia | null = null;
  fecha = this.hoy();
  asistenciaModificada = false;

  evaluacionEditada: EvaluacionCurso | null = null;

  constructor(private servicio: SeguimientoService) {}

  ngOnInit(): void {
    this.servicio.cursos().subscribe({
      next: l => {
        this.cursos = l;
        this.cargando = false;
        if (l.length === 1) this.elegir(l[0]);
      },
      error: e => this.fallo(e)
    });
  }

  elegir(c: CursoResumen): void {
    if (this.cambios.size > 0 && !confirm('Hay calificaciones sin guardar. ¿Cambiar de curso?')) return;
    this.cursoActual = c;
    this.vista = 'calificaciones';
    this.asistencia = null;
    this.cargarDetalle();
  }

  volver(): void {
    if (this.cambios.size > 0 && !confirm('Hay calificaciones sin guardar. ¿Salir?')) return;
    this.cursoActual = null;
    this.detalle = null;
    this.cambios.clear();
  }

  irA(v: Vista): void {
    this.vista = v;
    if (v === 'asistencia' && !this.asistencia) this.cargarAsistencia();
  }

  cargarDetalle(): void {
    if (!this.cursoActual) return;
    this.servicio.detalle(this.cursoActual.idCurso).subscribe({
      next: d => {
        this.detalle = d;
        this.notas = {};
        for (const e of d.estudiantes) {
          for (const ev of d.evaluaciones) this.notas[this.clave(e.idEstudiante, ev.idEvaluacion!)] = e.notas[String(ev.idEvaluacion)] ?? null;
        }
        this.cambios.clear();
      },
      error: e => this.fallo(e)
    });
  }

  // ---------- Calificaciones ----------

  clave(idEstudiante: number, idEvaluacion: number): string { return idEstudiante + ':' + idEvaluacion; }

  cambiarNota(idEstudiante: number, idEvaluacion: number, valor: number | string | null): void {
    const k = this.clave(idEstudiante, idEvaluacion);
    let nota: number | null = valor === '' || valor === null ? null : Number(valor);
    if (nota !== null && (isNaN(nota) || nota < 0 || nota > 100)) nota = Math.min(100, Math.max(0, nota || 0));
    this.notas[k] = nota;
    this.cambios.add(k);
  }

  notaInvalida(k: string): boolean {
    const n = this.notas[k];
    return n !== null && n !== undefined && (n < 0 || n > 100);
  }

  /** Promedio ponderado recalculado en vivo mientras se editan las notas. */
  promedioVivo(e: FilaEstudiante): number | null {
    if (!this.detalle) return null;
    let suma = 0, peso = 0;
    for (const ev of this.detalle.evaluaciones) {
      const n = this.notas[this.clave(e.idEstudiante, ev.idEvaluacion!)];
      if (n !== null && n !== undefined && !isNaN(n)) { suma += n * (ev.porcentaje || 0); peso += ev.porcentaje || 0; }
    }
    return peso > 0 ? Math.round((suma / peso) * 100) / 100 : null;
  }

  estadoVivo(e: FilaEstudiante): string {
    const p = this.promedioVivo(e);
    if (!this.detalle || p === null) return 'SIN_NOTAS';
    const completo = this.detalle.resumen.porcentajeAsignado >= 99.99 && this.detalle.evaluaciones.every(ev =>
      this.notas[this.clave(e.idEstudiante, ev.idEvaluacion!)] !== null && this.notas[this.clave(e.idEstudiante, ev.idEvaluacion!)] !== undefined);
    const aprueba = p >= this.detalle.resumen.notaAprobacion;
    return completo ? (aprueba ? 'APROBADO' : 'REPROBADO') : (aprueba ? 'EN_CURSO' : 'EN_RIESGO');
  }

  guardarNotas(): void {
    if (!this.cursoActual || this.cambios.size === 0) return;
    const calificaciones = [...this.cambios].map(k => {
      const [idEstudiante, idEvaluacion] = k.split(':').map(Number);
      return { idEstudiante, idEvaluacion, nota: this.notas[k] ?? null };
    });
    this.guardando = true;
    this.servicio.guardarCalificaciones(this.cursoActual.idCurso, calificaciones).subscribe({
      next: r => { this.guardando = false; this.aviso(`${r.guardadas} calificaciones guardadas. Los estudiantes fueron notificados.`); this.cargarDetalle(); },
      error: e => { this.guardando = false; this.fallo(e); }
    });
  }

  exportarPlanilla(): void {
    if (!this.detalle) return;
    const d = this.detalle;
    const encabezado = ['Estudiante', 'Correo', ...d.evaluaciones.map(e => `${e.nombreEvaluacion} (${e.porcentaje}%)`), 'Promedio', 'Asistencia %', 'Estado'];
    const filas = d.estudiantes.map(e => [e.nombre, e.correo, ...d.evaluaciones.map(ev => e.notas[String(ev.idEvaluacion)] ?? ''),
      e.promedio ?? '', e.asistencia ?? '', this.etiquetaEstado(e.estado)]);
    descargarCsv(`calificaciones_${d.curso.nombreCurso}.csv`, [encabezado, ...filas]);
  }

  etiquetaEstado(estado: string): string {
    return ({ SIN_NOTAS: 'Sin notas', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', EN_CURSO: 'En curso', EN_RIESGO: 'En riesgo' } as Record<string, string>)[estado] ?? estado;
  }

  colorEstado(estado: string): string {
    return ({ APROBADO: 'verde', REPROBADO: 'rojo', EN_CURSO: 'azul', EN_RIESGO: 'ambar' } as Record<string, string>)[estado] ?? '';
  }

  colorNota(n: number | null | undefined): string {
    if (n === null || n === undefined) return '';
    return n >= 90 ? 'excelente' : n >= 70 ? 'bien' : n >= 60 ? 'regular' : 'bajo';
  }

  // ---------- Asistencia ----------

  cargarAsistencia(fecha = this.fecha): void {
    if (!this.cursoActual) return;
    this.fecha = fecha;
    this.servicio.asistencia(this.cursoActual.idCurso, fecha).subscribe({
      next: a => { this.asistencia = a; this.asistenciaModificada = false; },
      error: e => this.fallo(e)
    });
  }

  marcar(idx: number, estado: string): void {
    if (!this.asistencia?.puedeEditar) return;
    const r = this.asistencia.registros[idx];
    r.estado = r.estado === estado ? null : estado;
    this.asistenciaModificada = true;
  }

  marcarTodos(estado: string): void {
    if (!this.asistencia) return;
    this.asistencia.registros.forEach(r => r.estado = estado);
    this.asistenciaModificada = true;
  }

  conteo(estado: string): number { return this.asistencia?.registros.filter(r => r.estado === estado).length ?? 0; }

  get sinMarcar(): number { return this.asistencia?.registros.filter(r => !r.estado).length ?? 0; }

  guardarAsistencia(): void {
    if (!this.cursoActual || !this.asistencia) return;
    this.guardando = true;
    this.servicio.guardarAsistencia(this.cursoActual.idCurso, this.fecha,
      this.asistencia.registros.map(r => ({ idEstudiante: r.idEstudiante, estado: r.estado, observacion: r.observacion }))).subscribe({
      next: r => {
        this.guardando = false;
        this.aviso(`Asistencia guardada: ${r.guardados} registros${r.ausentes ? ', ' + r.ausentes + ' ausentes' : ''}.`);
        this.cargarAsistencia();
        this.cargarDetalle();
      },
      error: e => { this.guardando = false; this.fallo(e); }
    });
  }

  // ---------- Evaluaciones ----------

  get porcentajeDisponible(): number {
    const usado = (this.detalle?.evaluaciones ?? []).filter(e => e.idEvaluacion !== this.evaluacionEditada?.idEvaluacion)
      .reduce((s, e) => s + (e.porcentaje || 0), 0);
    return Math.max(0, Math.round((100 - usado) * 100) / 100);
  }

  nuevaEvaluacion(): void {
    this.error = '';
    this.evaluacionEditada = { nombreEvaluacion: '', descripcion: '', fechaEvaluacion: this.hoy(), porcentaje: null };
    setTimeout(() => this.evaluacionEditada && (this.evaluacionEditada.porcentaje = this.porcentajeDisponible || null));
  }

  editarEvaluacion(ev: EvaluacionCurso): void { this.error = ''; this.evaluacionEditada = { ...ev }; }

  guardarEvaluacion(): void {
    if (!this.cursoActual || !this.evaluacionEditada) return;
    this.guardando = true;
    this.servicio.guardarEvaluacion(this.cursoActual.idCurso, this.evaluacionEditada).subscribe({
      next: () => { this.guardando = false; this.evaluacionEditada = null; this.aviso('Evaluación guardada.'); this.cargarDetalle(); },
      error: e => { this.guardando = false; this.fallo(e); }
    });
  }

  eliminarEvaluacion(ev: EvaluacionCurso): void {
    if (!this.cursoActual || !ev.idEvaluacion) return;
    if (!confirm(`¿Eliminar «${ev.nombreEvaluacion}»? También se borrarán sus calificaciones.`)) return;
    this.servicio.eliminarEvaluacion(this.cursoActual.idCurso, ev.idEvaluacion).subscribe({
      next: () => { this.aviso('Evaluación eliminada.'); this.cargarDetalle(); },
      error: e => this.fallo(e)
    });
  }

  // ---------- Apoyo ----------

  private hoy(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  get hoyTexto(): string { return this.hoy(); }

  private aviso(texto: string): void {
    this.mensaje = texto;
    this.error = '';
    setTimeout(() => this.mensaje = '', 4000);
  }

  private fallo(e: unknown): void {
    this.cargando = false;
    this.error = mensajeDeError(e, 'No se pudo completar la operación.');
  }
}

/** Descarga un CSV compatible con Excel (UTF-8 con BOM y separador «;»). */
export function descargarCsv(nombre: string, filas: (string | number | null | undefined)[][]): void {
  const escapar = (v: string | number | null | undefined) => {
    const s = v === null || v === undefined ? '' : String(v);
    return /[";\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
  };
  const contenido = '﻿' + filas.map(f => f.map(escapar).join(';')).join('\r\n');
  const url = URL.createObjectURL(new Blob([contenido], { type: 'text/csv;charset=utf-8' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = nombre.replace(/[\\/:*?"<>|]+/g, '_');
  a.click();
  URL.revokeObjectURL(url);
}
