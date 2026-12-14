import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  AcademicoService,
  RegistroAuditoria,
  mensajeDeError
} from '../../services/academico.service';

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-auditoria',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './auditoria.html'
})
export class Auditoria implements OnInit {

  registros: RegistroAuditoria[] = [];

  cargando = false;
  error = '';

  busqueda = '';
  filtroModulo = '';
  filtroAccion = '';

  pagina = 1;
  readonly porPagina = 15;

  constructor(private academico: AcademicoService) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    this.academico.listarAuditoria().subscribe({
      next: datos => {
        this.registros = datos;
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar la auditoría.');
        this.cargando = false;
      }
    });
  }

  get modulos(): string[] {
    return [...new Set(this.registros.map(r => r.modulo).filter(Boolean))].sort();
  }

  get acciones(): string[] {
    return [...new Set(this.registros.map(r => r.accion).filter(Boolean))].sort();
  }

  get filtrados(): RegistroAuditoria[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.registros.filter(r =>
      (!this.filtroModulo || r.modulo === this.filtroModulo) &&
      (!this.filtroAccion || r.accion === this.filtroAccion) &&
      (!termino ||
        `${r.usuario} ${r.correo ?? ''} ${r.descripcion ?? ''} ${r.direccionIP ?? ''}`
          .toLowerCase()
          .includes(termino))
    );
  }

  get paginados(): RegistroAuditoria[] {
    const inicio = (this.pagina - 1) * this.porPagina;
    return this.filtrados.slice(inicio, inicio + this.porPagina);
  }

  get totalPaginas(): number {
    return Math.max(1, Math.ceil(this.filtrados.length / this.porPagina));
  }

  get eventosHoy(): number {
    const hoy = new Date().toISOString().slice(0, 10);
    return this.registros.filter(r => (r.fechaHora || '').startsWith(hoy)).length;
  }

  get intentosFallidos(): number {
    return this.registros.filter(r => (r.accion || '').toUpperCase().includes('FALLID')).length;
  }

  claseAccion(accion: string): string {
    const a = (accion || '').toUpperCase();
    if (a.includes('FALLID') || a.includes('DENEG') || a.includes('ELIMIN')) { return 'rojo'; }
    if (a.includes('LOGIN')) { return 'verde'; }
    if (a.includes('ACTUALIZ') || a.includes('CAMBI')) { return 'ambar'; }
    return 'azul';
  }

  reiniciarPagina(): void {
    this.pagina = 1;
  }

  exportarCsv(): void {
    const encabezado = ['Fecha', 'Usuario', 'Correo', 'Acción', 'Módulo', 'Descripción', 'IP'];
    const filas = this.filtrados.map(r => [
      r.fechaHora, r.usuario, r.correo ?? '', r.accion, r.modulo, r.descripcion ?? '', r.direccionIP ?? ''
    ]);

    const csv = [encabezado, ...filas]
      .map(fila => fila.map(valor => `"${String(valor ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n');

    const blob = new Blob(['﻿' + csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = `auditoria-${new Date().toISOString().slice(0, 10)}.csv`;
    enlace.click();
    URL.revokeObjectURL(url);
  }
}
