
import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import {
  Academia,
  AcademiaService
} from '../../services/academia.service';

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-academias',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './academias.html',
  styleUrl: './academias.scss'
})
export class Academias implements OnInit {

  academias: Academia[] = [];

  cargando = false;
  guardando = false;
  cambiandoEstado = false;

  mensaje = '';
  error = '';

  mostrarFormulario = false;
  modoEdicion = false;

  idSeleccionado: number | null = null;

  formulario: Academia = this.nuevaAcademia();

  constructor(
    private academiaService: AcademiaService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.listarAcademias();
  }

  nuevaAcademia(): Academia {
    return {
      nombreAcademia: '',
      rnc: '',
      correo: '',
      telefono: '',
      direccion: '',
      logoUrl: '',
      estado: true
    };
  }

  listarAcademias(): void {
    this.cargando = true;
    this.error = '';

    this.academiaService.listar().subscribe({
      next: (datos: Academia[]) => {
        this.academias = datos;
        this.cargando = false;
      },
      error: (err: any) => {
        console.error('Error al cargar academias:', err);
        this.error = err.status === 401 || err.status === 403
          ? 'No tienes autorización. Inicia sesión nuevamente.'
          : 'No fue posible cargar las academias.';
        this.cargando = false;
      }
    });
  }

  abrirFormulario(): void {
    this.formulario = this.nuevaAcademia();
    this.modoEdicion = false;
    this.idSeleccionado = null;
    this.mensaje = '';
    this.error = '';
    this.mostrarFormulario = true;
  }

  editar(academia: Academia): void {
    this.formulario = { ...academia };
    this.idSeleccionado = academia.idAcademia ?? null;
    this.modoEdicion = true;
    this.mensaje = '';
    this.error = '';
    this.mostrarFormulario = true;
  }

  guardar(): void {
    const nombre = this.formulario.nombreAcademia?.trim() ?? '';
    const correo = this.formulario.correo?.trim() ?? '';

    if (!nombre || !correo) {
      this.error = 'El nombre y el correo son obligatorios.';
      return;
    }

    if (this.guardando) {
      return;
    }

    if (this.modoEdicion && this.idSeleccionado === null) {
      this.error = 'No se identificó la academia.';
      return;
    }

    this.guardando = true;
    this.error = '';
    this.mensaje = '';

    const datos: Academia = {
      ...this.formulario,
      nombreAcademia: nombre,
      correo: correo
    };

    const operacion = this.modoEdicion
      ? this.academiaService.actualizar(this.idSeleccionado!, datos)
      : this.academiaService.registrar(datos);

    operacion.subscribe({
      next: () => {
        this.mensaje = this.modoEdicion
          ? 'Academia actualizada correctamente.'
          : 'Academia registrada correctamente.';

        this.guardando = false;
        this.mostrarFormulario = false;
        this.formulario = this.nuevaAcademia();
        this.listarAcademias();
      },
      error: (err: any) => {
        console.error('Error al guardar academia:', err);
        this.error = err.error?.message
          || err.error?.error
          || 'No fue posible guardar la academia.';
        this.guardando = false;
      }
    });
  }

  cambiarEstado(academia: Academia): void {
    if (academia.idAcademia === undefined || this.cambiandoEstado) {
      return;
    }

    const nuevoEstado = !academia.estado;

    this.cambiandoEstado = true;
    this.error = '';
    this.mensaje = '';

    this.academiaService.cambiarEstado(
      academia.idAcademia,
      nuevoEstado
    ).subscribe({
      next: () => {
        academia.estado = nuevoEstado;
        this.mensaje = nuevoEstado
          ? 'Academia activada correctamente.'
          : 'Academia desactivada correctamente.';
        this.cambiandoEstado = false;
      },
      error: (err: any) => {
        console.error('Error al cambiar estado:', err);
        this.error = 'No fue posible cambiar el estado.';
        this.cambiandoEstado = false;
      }
    });
  }

  cancelar(): void {
    this.mostrarFormulario = false;
    this.formulario = this.nuevaAcademia();
    this.idSeleccionado = null;
    this.modoEdicion = false;
    this.error = '';
    this.mensaje = '';
  }

  cerrarSesion(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('correo');
    localStorage.removeItem('rol');
    this.router.navigate(['/login']);
  }
}

