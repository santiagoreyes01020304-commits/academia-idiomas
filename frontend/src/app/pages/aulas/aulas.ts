import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';

import {
  AcademicoService,
  AulaVirtual,
  Curso,
  mensajeDeError
} from '../../services/academico.service';

const PLATAFORMAS = ['Zoom', 'Google Meet', 'Jitsi Meet', 'Microsoft Teams', 'Otra'];

interface FormularioAula {
  idAula?: number;
  idCurso: number | null;
  nombreAula: string;
  plataforma: string;
  enlace: string;
  descripcion: string;
  estado: boolean;
  fechaCreacion?: string | null;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-aulas',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './aulas.html'
})
export class Aulas implements OnInit {

  readonly esAdmin = (localStorage.getItem('rol') || '').toUpperCase() === 'ADMIN';
  readonly plataformas = PLATAFORMAS;

  aulas: AulaVirtual[] = [];
  cursos: Curso[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  busqueda = '';
  filtroPlataforma = '';

  modal = false;
  formulario: FormularioAula = this.formularioVacio();

  constructor(private academico: AcademicoService) {}

  ngOnInit(): void {
    this.cargar();
  }

  private formularioVacio(): FormularioAula {
    return {
      idCurso: null,
      nombreAula: '',
      plataforma: 'Google Meet',
      enlace: '',
      descripcion: '',
      estado: true
    };
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      aulas: this.academico.listarAulas(),
      cursos: this.academico.listarCursos().pipe(catchError(() => of([])))
    }).subscribe({
      next: datos => {
        this.aulas = datos.aulas;
        this.cursos = datos.cursos;
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar las aulas virtuales.');
        this.cargando = false;
      }
    });
  }

  curso(aula: AulaVirtual): Curso | null {
    return (aula.curso as Curso) ?? null;
  }

  icono(plataforma: string): string {
    switch (plataforma) {
      case 'Zoom': return 'Z';
      case 'Google Meet': return 'M';
      case 'Jitsi Meet': return 'J';
      case 'Microsoft Teams': return 'T';
      default: return '◉';
    }
  }

  get aulasFiltradas(): AulaVirtual[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.aulas.filter(aula =>
      (!this.filtroPlataforma || aula.plataforma === this.filtroPlataforma) &&
      (!termino ||
        `${aula.nombreAula} ${this.curso(aula)?.nombreCurso ?? ''} ${aula.descripcion ?? ''}`
          .toLowerCase()
          .includes(termino))
    );
  }

  get aulasActivas(): number {
    return this.aulas.filter(a => a.estado !== false).length;
  }

  get cursosSinAula(): number {
    const conAula = new Set(this.aulas.map(a => this.curso(a)?.idCurso));
    return this.cursos.filter(c => !conAula.has(c.idCurso)).length;
  }

  // Solo se abren enlaces https para evitar esquemas inseguros.
  enlaceSeguro(enlace: string): boolean {
    return /^https:\/\//i.test(enlace || '');
  }

  copiar(aula: AulaVirtual): void {
    navigator.clipboard?.writeText(aula.enlace).then(
      () => this.mensaje = 'Enlace copiado al portapapeles.',
      () => this.error = 'No se pudo copiar el enlace.'
    );
  }

  abrir(aula?: AulaVirtual): void {
    this.error = '';
    this.mensaje = '';

    this.formulario = aula
      ? {
          idAula: aula.idAula,
          idCurso: this.curso(aula)?.idCurso ?? null,
          nombreAula: aula.nombreAula,
          plataforma: aula.plataforma || 'Otra',
          enlace: aula.enlace,
          descripcion: aula.descripcion ?? '',
          estado: aula.estado !== false,
          fechaCreacion: aula.fechaCreacion
        }
      : this.formularioVacio();

    this.modal = true;
  }

  guardar(): void {
    const f = this.formulario;

    if (!f.idCurso || !f.nombreAula.trim() || !f.enlace.trim()) {
      this.error = 'Completa el curso, el nombre del aula y el enlace.';
      return;
    }

    if (!this.enlaceSeguro(f.enlace.trim())) {
      this.error = 'El enlace debe comenzar con https://';
      return;
    }

    this.guardando = true;
    this.error = '';

    this.academico.guardarAula({
      idAula: f.idAula,
      curso: { idCurso: f.idCurso },
      nombreAula: f.nombreAula.trim(),
      plataforma: f.plataforma,
      enlace: f.enlace.trim(),
      descripcion: f.descripcion.trim() || null,
      estado: f.estado,
      fechaCreacion: f.fechaCreacion
    }).subscribe({
      next: () => {
        this.guardando = false;
        this.modal = false;
        this.mensaje = f.idAula ? 'Aula actualizada correctamente.' : 'Aula virtual creada correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible guardar el aula virtual.');
      }
    });
  }

  eliminar(aula: AulaVirtual): void {
    if (!aula.idAula || !confirm(`¿Eliminar el aula "${aula.nombreAula}"?`)) {
      return;
    }

    this.academico.eliminarAula(aula.idAula).subscribe({
      next: () => {
        this.mensaje = 'Aula eliminada.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(err, 'No fue posible eliminar el aula.')
    });
  }
}
