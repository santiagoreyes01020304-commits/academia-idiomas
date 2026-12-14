import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import {
  EstudianteService,
  Estudiante,
  NuevoEstudiante
} from '../../services/estudiante';

import {
  UsuarioService,
  Usuario
} from '../../services/usuario';

interface EstudianteVista extends Estudiante {
  nombre: string;
  apellido: string;
  correo: string;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-estudiantes',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './estudiantes.html',
  styleUrl: './estudiantes.scss'
})
export class Estudiantes implements OnInit {

  estudiantes: EstudianteVista[] = [];
  usuarios: Usuario[] = [];

  cargando = true;
  guardando = false;
  eliminando = false;

  error = '';
  mensaje = '';

  mostrarFormulario = false;
  modoEdicion = false;
  estudianteEditandoId: number | null = null;

  terminoBusqueda = '';

  nuevoEstudiante: NuevoEstudiante = {
    idUsuario: 0,
    fechaNacimiento: null,
    telefono: '',
    direccion: ''
  };

  constructor(
    private estudianteService: EstudianteService,
    private usuarioService: UsuarioService
  ) {}

  get totalEstudiantes(): number {
    return this.estudiantes.length;
  }

  get usuariosDisponibles(): Usuario[] {
    return this.usuarios.filter(usuario => {
      const yaEsEstudiante = this.estudiantes.some(
        estudiante => estudiante.idUsuario === usuario.idUsuario
      );

      const esElActual = this.modoEdicion &&
        usuario.idUsuario === this.nuevoEstudiante.idUsuario;

      return usuario.estado && (!yaEsEstudiante || esElActual);
    });
  }

  get estudiantesFiltrados(): EstudianteVista[] {
    const termino = this.terminoBusqueda.trim().toLowerCase();

    if (!termino) {
      return this.estudiantes;
    }

    return this.estudiantes.filter(estudiante =>
      `${estudiante.nombre} ${estudiante.apellido} ${estudiante.correo} ${estudiante.telefono || ''}`
        .toLowerCase()
        .includes(termino)
    );
  }

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      estudiantes: this.estudianteService.listar(),
      usuarios: this.usuarioService.listar()
    }).subscribe({
      next: ({ estudiantes, usuarios }) => {
        this.usuarios = Array.isArray(usuarios) ? usuarios : [];

        this.estudiantes = (Array.isArray(estudiantes) ? estudiantes : [])
          .map(estudiante => {
            const usuario = this.usuarios.find(
              u => u.idUsuario === estudiante.idUsuario
            );

            return {
              ...estudiante,
              nombre: usuario?.nombre || 'Usuario',
              apellido: usuario?.apellido || 'no encontrado',
              correo: usuario?.correo || 'Sin correo'
            };
          });

        this.cargando = false;
      },
      error: err => {
        console.error('Error al cargar estudiantes:', err);
        this.error = 'No fue posible cargar los estudiantes.';
        this.estudiantes = [];
        this.usuarios = [];
        this.cargando = false;
      }
    });
  }

  abrirFormulario(): void {
    this.error = '';
    this.mensaje = '';
    this.modoEdicion = false;
    this.estudianteEditandoId = null;
    this.reiniciarFormulario();
    this.mostrarFormulario = true;
  }

  editarEstudiante(estudiante: EstudianteVista): void {
    this.error = '';
    this.mensaje = '';

    this.modoEdicion = true;
    this.estudianteEditandoId = estudiante.idEstudiante;

    this.nuevoEstudiante = {
      idUsuario: estudiante.idUsuario,
      fechaNacimiento: estudiante.fechaNacimiento,
      telefono: estudiante.telefono || '',
      direccion: estudiante.direccion || ''
    };

    this.mostrarFormulario = true;
  }

  cerrarFormulario(): void {
    this.mostrarFormulario = false;
    this.reiniciarFormulario();
    this.modoEdicion = false;
    this.estudianteEditandoId = null;
  }

  reiniciarFormulario(): void {
    this.nuevoEstudiante = {
      idUsuario: 0,
      fechaNacimiento: null,
      telefono: '',
      direccion: ''
    };
  }

  guardarEstudiante(): void {
    this.error = '';
    this.mensaje = '';

    if (!this.nuevoEstudiante.idUsuario) {
      this.error = 'Debes seleccionar un usuario.';
      return;
    }

    const esEdicion = this.modoEdicion;
    const idEdicion = this.estudianteEditandoId;

    const datos: NuevoEstudiante = {
      idUsuario: Number(this.nuevoEstudiante.idUsuario),
      fechaNacimiento: this.nuevoEstudiante.fechaNacimiento || null,
      telefono: this.nuevoEstudiante.telefono?.trim() || null,
      direccion: this.nuevoEstudiante.direccion?.trim() || null
    };

    this.guardando = true;

    const operacion = esEdicion && idEdicion !== null
      ? this.estudianteService.actualizar(idEdicion, datos)
      : this.estudianteService.guardar(datos);

    operacion.subscribe({
      next: () => {
        this.guardando = false;
        this.mostrarFormulario = false;
        this.reiniciarFormulario();
        this.modoEdicion = false;
        this.estudianteEditandoId = null;

        this.mensaje = esEdicion
          ? 'Estudiante actualizado correctamente.'
          : 'Estudiante registrado correctamente.';

        this.cargarDatos();
      },
      error: err => {
        console.error('Error al guardar estudiante:', err);
        this.guardando = false;
        this.error =
          err.error?.message ||
          err.error?.mensaje ||
          err.error?.detail ||
          'No fue posible guardar el estudiante.';
      }
    });
  }

  eliminarEstudiante(estudiante: EstudianteVista): void {
    this.error = '';
    this.mensaje = '';

    const confirmar = window.confirm(
      `¿Estás seguro de que deseas eliminar el registro de ${estudiante.nombre} ${estudiante.apellido}?`
    );

    if (!confirmar) {
      return;
    }

    this.eliminando = true;

    this.estudianteService.eliminar(estudiante.idEstudiante).subscribe({
      next: () => {
        this.eliminando = false;
        this.mensaje = 'Estudiante eliminado correctamente.';
        this.cargarDatos();
      },
      error: err => {
        console.error('Error al eliminar estudiante:', err);
        this.eliminando = false;
        this.error =
          err.error?.message ||
          err.error?.mensaje ||
          err.error?.detail ||
          'No fue posible eliminar el estudiante. Puede tener matrículas o pagos relacionados.';
      }
    });
  }
}