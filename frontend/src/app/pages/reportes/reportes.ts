import { ChangeDetectionStrategy, Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Icono } from '../../shared/icono';
import { ColumnaReporte, Reporte, ReporteService, SerieReporte, TipoReporte } from '../../services/reporte.service';
import { mensajeDeError } from '../../services/academico.service';
import { descargarCsv } from '../seguimiento/seguimiento';

interface OpcionReporte { tipo: TipoReporte; titulo: string; descripcion: string; icono: string; tono: string; }

/** Reportes gerenciales con gráfico, exportación a Excel (CSV) e impresión a PDF. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-reportes',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono],
  templateUrl: './reportes.html',
  styleUrl: './reportes.scss'
})
export class Reportes {
  readonly opciones: OpcionReporte[] = [
    { tipo: 'ingresos', titulo: 'Ingresos', descripcion: 'Cobros por período, mes y método de pago', icono: 'dinero', tono: 'verde' },
    { tipo: 'morosidad', titulo: 'Morosidad', descripcion: 'Pagos pendientes y vencidos por antigüedad', icono: 'alerta', tono: 'rojo' },
    { tipo: 'matricula', titulo: 'Matrícula', descripcion: 'Inscritos y activos por curso e idioma', icono: 'inscripcion', tono: 'azul' },
    { tipo: 'rendimiento', titulo: 'Rendimiento', descripcion: 'Promedios, aprobados y asistencia por curso', icono: 'estrella', tono: 'morado' },
    { tipo: 'estudiantes', titulo: 'Estudiantes', descripcion: 'Listado con cursos activos y saldo pendiente', icono: 'estudiante', tono: 'ambar' }
  ];

  tipo: TipoReporte = 'ingresos';
  desde = new Date().getFullYear() + '-01-01';
  hasta = this.hoy();
  reporte: Reporte | null = null;
  cargando = false;
  error = '';
  busqueda = '';
  orden: { clave: string; asc: boolean } | null = null;

  constructor(private servicio: ReporteService) {
    this.generar();
  }

  elegir(t: TipoReporte): void {
    this.tipo = t;
    this.busqueda = '';
    this.orden = null;
    this.generar();
  }

  generar(): void {
    this.cargando = true;
    this.error = '';
    this.servicio.generar(this.tipo, this.desde, this.hasta).subscribe({
      next: r => { this.reporte = r; this.cargando = false; },
      error: e => { this.cargando = false; this.reporte = null; this.error = mensajeDeError(e, 'No se pudo generar el reporte.'); }
    });
  }

  get opcionActual(): OpcionReporte { return this.opciones.find(o => o.tipo === this.tipo)!; }

  get filas(): Record<string, any>[] {
    if (!this.reporte) return [];
    const q = this.busqueda.trim().toLowerCase();
    let filas = q ? this.reporte.filas.filter(f => Object.values(f).some(v => String(v ?? '').toLowerCase().includes(q))) : [...this.reporte.filas];
    if (this.orden) {
      const { clave, asc } = this.orden;
      filas.sort((a, b) => {
        const x = a[clave], y = b[clave];
        const r = typeof x === 'number' && typeof y === 'number' ? x - y : String(x ?? '').localeCompare(String(y ?? ''), 'es', { numeric: true });
        return asc ? r : -r;
      });
    }
    return filas;
  }

  ordenar(c: ColumnaReporte): void {
    this.orden = this.orden?.clave === c.clave ? { clave: c.clave, asc: !this.orden.asc } : { clave: c.clave, asc: true };
  }

  get totales(): { etiqueta: string; valor: number; dinero: boolean }[] {
    if (!this.reporte?.totales) return [];
    return Object.entries(this.reporte.totales).map(([etiqueta, valor]) => ({
      etiqueta, valor: Number(valor), dinero: /total|cobrado|vencido|saldo|ticket/i.test(etiqueta) && !/pagos|cursos|estudiantes|activos|inscrip/i.test(etiqueta)
    }));
  }

  maximo(s: SerieReporte): number { return Math.max(1, ...s.puntos.map(p => Number(p.valor))); }

  formato(valor: any, c: ColumnaReporte): string {
    if (valor === null || valor === undefined || valor === '') return '—';
    switch (c.tipo) {
      case 'dinero': return 'RD$ ' + Number(valor).toLocaleString('es-DO', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      case 'porcentaje': return Number(valor).toLocaleString('es-DO', { maximumFractionDigits: 1 }) + '%';
      case 'numero': return Number(valor).toLocaleString('es-DO', { maximumFractionDigits: 2 });
      case 'fecha': return new Date(valor + 'T00:00:00').toLocaleDateString('es-DO');
      default: return String(valor);
    }
  }

  colorEstado(v: string): string {
    return ({ ACTIVO: 'verde', PAGADO: 'verde', PENDIENTE: 'ambar', VENCIDO: 'rojo', INACTIVO: '' } as Record<string, string>)[v] ?? '';
  }

  exportar(): void {
    if (!this.reporte) return;
    const r = this.reporte;
    const filas: (string | number | null)[][] = [
      [r.titulo], [r.academia], ['Generado: ' + new Date(r.generadoEn).toLocaleString('es-DO') + ' por ' + r.generadoPor], [],
      r.columnas.map(c => c.titulo),
      ...this.filas.map(f => r.columnas.map(c => c.tipo === 'dinero' || c.tipo === 'numero' || c.tipo === 'porcentaje' ? (f[c.clave] ?? '') : (f[c.clave] ?? ''))),
      [], ...Object.entries(r.totales).map(([k, v]) => [k, v as number])
    ];
    descargarCsv(`reporte_${r.tipo}_${this.hoy()}.csv`, filas);
  }

  imprimir(): void { window.print(); }

  private hoy(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }
}
