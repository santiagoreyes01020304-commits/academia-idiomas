import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';

import {
  AcademicoService,
  Curso,
  IdiomaRef,
  Matricula,
  Nivel,
  mensajeDeError
} from '../../services/academico.service';
import { Profesor, ProfesorService } from '../../services/profesor.service';
import { Usuario, UsuarioService } from '../../services/usuario.service';

interface FormularioCurso {
  idCurso?: number;
  nombreCurso: string;
  descripcion: string;
  idIdioma: number | null;
  idNivel: number | null;
  idProfesor: number | null;
  duracionHoras: number | null;
  fechaInicio: string;
  fechaFin: string;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-cursos',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './cursos.html'
})
export class Cursos implements OnInit {

  readonly esAdmin = (localStorage.getItem('rol') || '').toUpperCase() === 'ADMIN';

  cursos: Curso[] = [];
  idiomas: IdiomaRef[] = [];
  niveles: Nivel[] = [];
  profesores: Profesor[] = [];
  usuarios: Usuario[] = [];
  matriculas: Matricula[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  busqueda = '';
  filtroIdioma: number | null = null;
  vista: 'tarjetas' | 'tabla' = 'tarjetas';

  modal = false;
  formulario: FormularioCurso = this.formularioVacio();

  constructor(
    private academico: AcademicoService,
    private profesorService: ProfesorService,
    private usuarioService: UsuarioService
  ) {}

  ngOnInit(): void {
    this.cargar();
  }

  private formularioVacio(): FormularioCurso {
    return {
      nombreCurso: '',
      descripcion: '',
      idIdioma: null,
      idNivel: null,
      idProfesor: null,
      duracionHoras: null,
      fechaInicio: '',
      fechaFin: ''
    };
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      cursos: this.academico.listarCursos(),
      idiomas: this.academico.listarIdiomas().pipe(catchError(() => of([]))),
      niveles: this.academico.listarNiveles().pipe(catchError(() => of([]))),
      profesores: this.esAdmin ? this.profesorService.listar().pipe(catchError(() => of([]))) : of([]),
      usuarios: this.esAdmin ? this.usuarioService.listar().pipe(catchError(() => of([]))) : of([]),
      matriculas: this.esAdmin ? this.academico.listarMatriculas().pipe(catchError(() => of([]))) : of([])
    }).subscribe({
      next: datos => {
        this.cursos = datos.cursos;
        this.idiomas = datos.idiomas;
        this.niveles = datos.niveles;
        this.profesores = datos.profesores as Profesor[];
        this.usuarios = datos.usuarios as Usuario[];
        this.matriculas = datos.matriculas as Matricula[];
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar los cursos.');
        this.cargando = false;
      }
    });
  }

  // ---------- Presentación ----------

  nombreProfesor(idProfesor?: number | null): string {
    if (!idProfesor) {
      return 'Sin profesor asignado';
    }

    const profesor = this.profesores.find(p => p.idProfesor === idProfesor);
    const usuario = this.usuarios.find(u => u.idUsuario === profesor?.idUsuario);

    return usuario ? `${usuario.nombre} ${usuario.apellido}` : `Profesor #${idProfesor}`;
  }

  inscritos(curso: Curso): number {
    return this.matriculas.filter(m => (m.curso as Curso | null)?.idCurso === curso.idCurso).length;
  }

  estadoCurso(curso: Curso): { texto: string; clase: string } {
    const hoy = new Date().toISOString().slice(0, 10);

    if (curso.fechaInicio && hoy < curso.fechaInicio) {
      return { texto: 'Próximo', clase: 'azul' };
    }

    if (curso.fechaFin && hoy > curso.fechaFin) {
      return { texto: 'Finalizado', clase: 'morado' };
    }

    if (curso.fechaInicio) {
      return { texto: 'En curso', clase: 'verde' };
    }

    return { texto: 'Sin fechas', clase: 'ambar' };
  }

  avance(curso: Curso): number {
    if (!curso.fechaInicio || !curso.fechaFin) {
      return 0;
    }

    const inicio = new Date(curso.fechaInicio).getTime();
    const fin = new Date(curso.fechaFin).getTime();
    const ahora = Date.now();

    if (fin <= inicio) {
      return 0;
    }

    return Math.max(0, Math.min(100, Math.round(((ahora - inicio) / (fin - inicio)) * 100)));
  }

  get cursosFiltrados(): Curso[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.cursos.filter(curso =>
      (!this.filtroIdioma || curso.idioma?.idIdioma === this.filtroIdioma) &&
      (!termino ||
        `${curso.nombreCurso} ${curso.descripcion ?? ''} ${curso.idioma?.nombreIdioma ?? ''} ${curso.nivel?.nombreNivel ?? ''}`
          .toLowerCase()
          .includes(termino))
    );
  }

  get cursosActivos(): number {
    return this.cursos.filter(c => this.estadoCurso(c).texto === 'En curso').length;
  }

  get idiomasOfertados(): number {
    return new Set(this.cursos.map(c => c.idioma?.idIdioma).filter(Boolean)).size;
  }

  get nivelesDelIdioma(): Nivel[] {
    return this.niveles.filter(n => n.idioma?.idIdioma === this.formulario.idIdioma);
  }

  // ---------- Formulario ----------

  abrir(curso?: Curso): void {
    this.error = '';
    this.mensaje = '';

    this.formulario = curso
      ? {
          idCurso: curso.idCurso,
          nombreCurso: curso.nombreCurso,
          descripcion: curso.descripcion ?? '',
          idIdioma: curso.idioma?.idIdioma ?? null,
          idNivel: curso.nivel?.idNivel ?? null,
          idProfesor: curso.profesor?.idProfesor ?? null,
          duracionHoras: curso.duracionHoras ?? null,
          fechaInicio: curso.fechaInicio ?? '',
          fechaFin: curso.fechaFin ?? ''
        }
      : this.formularioVacio();

    this.modal = true;
  }

  cambiarIdioma(): void {
    if (!this.nivelesDelIdioma.some(n => n.idNivel === this.formulario.idNivel)) {
      this.formulario.idNivel = null;
    }
  }

  guardar(): void {
    const f = this.formulario;

    if (!f.nombreCurso.trim() || !f.idIdioma || !f.idNivel) {
      this.error = 'Completa el nombre, el idioma y el nivel del curso.';
      return;
    }

    if (f.fechaInicio && f.fechaFin && f.fechaFin < f.fechaInicio) {
      this.error = 'La fecha de fin no puede ser anterior a la de inicio.';
      return;
    }

    const curso: Curso = {
      idCurso: f.idCurso,
      nombreCurso: f.nombreCurso.trim(),
      descripcion: f.descripcion.trim() || null,
      idioma: { idIdioma: f.idIdioma },
      nivel: { idNivel: f.idNivel },
      profesor: f.idProfesor ? { idProfesor: f.idProfesor } : null,
      duracionHoras: f.duracionHoras,
      fechaInicio: f.fechaInicio || null,
      fechaFin: f.fechaFin || null
    };

    this.guardando = true;
    this.error = '';

    this.academico.guardarCurso(curso).subscribe({
      next: () => {
        this.guardando = false;
        this.modal = false;
        this.mensaje = f.idCurso ? 'Curso actualizado correctamente.' : 'Curso creado correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible guardar el curso.');
      }
    });
  }

  eliminar(curso: Curso): void {
    if (!curso.idCurso || !confirm(`¿Eliminar el curso "${curso.nombreCurso}"?`)) {
      return;
    }

    this.academico.eliminarCurso(curso.idCurso).subscribe({
      next: () => {
        this.mensaje = 'Curso eliminado.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(
        err,
        'No se puede eliminar: el curso tiene inscripciones, aulas o evaluaciones asociadas.'
      )
    });
  }
}
