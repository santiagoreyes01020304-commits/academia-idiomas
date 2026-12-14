import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';

import {
  Profesor,
  ProfesorEspecialidad,
  ProfesorService
} from '../../services/profesor.service';
import { Usuario, UsuarioService } from '../../services/usuario.service';
import { AcademicoService, Curso, mensajeDeError } from '../../services/academico.service';

interface FormularioProfesor {
  idProfesor?: number;
  idUsuario: number | null;
  especialidad: string;
  telefono: string;
  direccion: string;
  fechaContratacion: string;
  estado: boolean;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-profesores',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './profesores.html'
})
export class Profesores implements OnInit {

  profesores: Profesor[] = [];
  usuarios: Usuario[] = [];
  cursos: Curso[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';
  busqueda = '';
  filtroEstado: 'todos' | 'activos' | 'inactivos' = 'todos';

  modal = false;
  formulario: FormularioProfesor = this.formularioVacio();

  // Expediente
  expediente: Profesor | null = null;
  especialidades: ProfesorEspecialidad[] = [];
  nuevaEspecialidad = '';
  errorExpediente = '';

  constructor(
    private profesorService: ProfesorService,
    private usuarioService: UsuarioService,
    private academico: AcademicoService
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  private formularioVacio(): FormularioProfesor {
    return {
      idUsuario: null,
      especialidad: '',
      telefono: '',
      direccion: '',
      fechaContratacion: new Date().toISOString().slice(0, 10),
      estado: true
    };
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      profesores: this.profesorService.listar(),
      usuarios: this.usuarioService.listar().pipe(catchError(() => of([]))),
      cursos: this.academico.listarCursos().pipe(catchError(() => of([])))
    }).subscribe({
      next: datos => {
        this.profesores = datos.profesores;
        this.usuarios = datos.usuarios;
        this.cursos = datos.cursos;
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar los profesores.');
        this.cargando = false;
      }
    });
  }

  // ---------- Presentación ----------

  usuario(profesor: Profesor): Usuario | undefined {
    return this.usuarios.find(u => u.idUsuario === profesor.idUsuario);
  }

  nombre(profesor: Profesor): string {
    const u = this.usuario(profesor);
    return u ? `${u.nombre} ${u.apellido}` : `Usuario #${profesor.idUsuario}`;
  }

  iniciales(profesor: Profesor): string {
    const u = this.usuario(profesor);
    return u ? `${u.nombre.charAt(0)}${u.apellido.charAt(0)}`.toUpperCase() : 'P';
  }

  cursosDe(profesor: Profesor): Curso[] {
    return this.cursos.filter(c => c.profesor?.idProfesor === profesor.idProfesor);
  }

  get profesoresFiltrados(): Profesor[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.profesores.filter(p =>
      (this.filtroEstado === 'todos' ||
        (this.filtroEstado === 'activos' ? p.estado : !p.estado)) &&
      (!termino ||
        `${this.nombre(p)} ${this.usuario(p)?.correo ?? ''} ${p.especialidad ?? ''}`
          .toLowerCase()
          .includes(termino))
    );
  }

  get activos(): number {
    return this.profesores.filter(p => p.estado).length;
  }

  get conCursos(): number {
    return this.profesores.filter(p => this.cursosDe(p).length > 0).length;
  }

  // Usuarios con rol PROFESOR que aún no tienen expediente.
  get usuariosDisponibles(): Usuario[] {
    const conExpediente = new Set(this.profesores.map(p => p.idUsuario));

    return this.usuarios.filter(u =>
      (u.nombreRol || '').toUpperCase() === 'PROFESOR' &&
      (!conExpediente.has(u.idUsuario) || u.idUsuario === this.formulario.idUsuario)
    );
  }

  // ---------- Formulario ----------

  abrir(profesor?: Profesor): void {
    this.error = '';
    this.mensaje = '';

    this.formulario = profesor
      ? {
          idProfesor: profesor.idProfesor,
          idUsuario: profesor.idUsuario,
          especialidad: profesor.especialidad ?? '',
          telefono: profesor.telefono ?? '',
          direccion: profesor.direccion ?? '',
          fechaContratacion: profesor.fechaContratacion ?? '',
          estado: profesor.estado
        }
      : this.formularioVacio();

    this.modal = true;
  }

  guardar(): void {
    const f = this.formulario;

    if (!f.idUsuario) {
      this.error = 'Selecciona el usuario del profesor.';
      return;
    }

    const datos: Profesor = {
      idUsuario: f.idUsuario,
      especialidad: f.especialidad.trim() || null,
      telefono: f.telefono.trim() || null,
      direccion: f.direccion.trim() || null,
      fechaContratacion: f.fechaContratacion || null,
      estado: f.estado
    };

    const peticion = f.idProfesor
      ? this.profesorService.actualizar(f.idProfesor, datos)
      : this.profesorService.registrar(datos);

    this.guardando = true;
    this.error = '';

    peticion.subscribe({
      next: () => {
        this.guardando = false;
        this.modal = false;
        this.mensaje = f.idProfesor ? 'Profesor actualizado correctamente.' : 'Profesor registrado correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible guardar el profesor.');
      }
    });
  }

  desactivar(profesor: Profesor): void {
    if (!profesor.idProfesor || !profesor.estado || !confirm(`¿Desactivar a ${this.nombre(profesor)}?`)) {
      return;
    }

    this.profesorService.desactivar(profesor.idProfesor).subscribe({
      next: () => {
        this.mensaje = 'Profesor desactivado correctamente.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(err, 'No fue posible desactivar el profesor.')
    });
  }

  // ---------- Expediente y especialidades ----------

  verExpediente(profesor: Profesor): void {
    this.expediente = profesor;
    this.especialidades = [];
    this.nuevaEspecialidad = '';
    this.errorExpediente = '';
    this.cargarEspecialidades();
  }

  private cargarEspecialidades(): void {
    if (!this.expediente?.idProfesor) {
      return;
    }

    this.profesorService.listarEspecialidades(this.expediente.idProfesor).subscribe({
      next: lista => this.especialidades = lista,
      error: err => this.errorExpediente = mensajeDeError(err, 'No fue posible cargar las especialidades.')
    });
  }

  agregarEspecialidad(): void {
    const nombre = this.nuevaEspecialidad.trim();

    if (!this.expediente?.idProfesor || !nombre) {
      return;
    }

    this.profesorService.agregarEspecialidad(this.expediente.idProfesor, {
      nombreEspecialidad: nombre,
      estado: true
    }).subscribe({
      next: () => {
        this.nuevaEspecialidad = '';
        this.errorExpediente = '';
        this.cargarEspecialidades();
      },
      error: err => this.errorExpediente = mensajeDeError(err, 'No fue posible agregar la especialidad.')
    });
  }

  quitarEspecialidad(especialidad: ProfesorEspecialidad): void {
    if (!this.expediente?.idProfesor || !especialidad.idProfesorEspecialidad) {
      return;
    }

    this.profesorService
      .desactivarEspecialidad(this.expediente.idProfesor, especialidad.idProfesorEspecialidad)
      .subscribe({
        next: () => this.cargarEspecialidades(),
        error: err => this.errorExpediente = mensajeDeError(err, 'No fue posible quitar la especialidad.')
      });
  }
}
