
import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  Candidato,
  CandidatoService,
  Idioma
} from '../../services/candidato.service';

import { IdiomaService } from '../../services/idioma.service';
import {
  AcademicoService,
  EvaluacionCandidato,
  mensajeDeError
} from '../../services/academico.service';

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-candidatos',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './candidatos.html',
  styleUrl: './candidatos.scss'
})
export class Candidatos implements OnInit {

  mostrarFormulario = false;
  busqueda = '';

  cargando = false;
  cargandoIdiomas = false;
  guardando = false;

  mensajeError = '';
  mensajeExito = '';

  candidatos: Candidato[] = [];
  idiomas: Idioma[] = [];

  candidatoActual: Candidato = this.nuevoCandidato();

  // Evaluación y conversión de candidatos
  evaluaciones = new Map<number, EvaluacionCandidato>();
  candidatoEvaluado: Candidato | null = null;
  historial: EvaluacionCandidato[] = [];
  evaluacion = this.nuevaEvaluacion();
  errorEvaluacion = '';
  guardandoEvaluacion = false;
  convirtiendo = false;

  constructor(
    private candidatoService: CandidatoService,
    private idiomaService: IdiomaService,
    private academico: AcademicoService
  ) {}

  ngOnInit(): void {
    this.cargarIdiomas();
    this.cargarCandidatos();
  }

  nuevoCandidato(): Candidato {
    return {
      nombre: '',
      apellido: '',
      correo: '',
      telefono: '',
      direccion: '',
      idioma: null,
      nivelAcademico: '',
      experienciaDocente: '',
      estado: true
    };
  }

  cargarIdiomas(): void {
    this.cargandoIdiomas = true;

    this.idiomaService.listar().subscribe({
      next: (datos) => {
        this.idiomas = datos;
        this.cargandoIdiomas = false;
      },
      error: (error) => {
        console.error('Error al cargar idiomas:', error);
        this.mensajeError = 'No fue posible cargar los idiomas.';
        this.cargandoIdiomas = false;
      }
    });
  }

  cargarCandidatos(): void {
    this.cargando = true;
    this.mensajeError = '';

    this.candidatoService.listar().subscribe({
      next: (datos) => {
        this.candidatos = datos;
        this.cargando = false;
        this.cargarEvaluaciones();
      },
      error: (error) => {
        console.error('Error al cargar candidatos:', error);
        this.mensajeError =
          'No fue posible cargar los candidatos. Verifica el servidor.';
        this.cargando = false;
      }
    });
  }

  abrirFormulario(): void {
    this.candidatoActual = this.nuevoCandidato();
    this.mensajeError = '';
    this.mensajeExito = '';
    this.mostrarFormulario = true;
  }

  cancelarFormulario(): void {
    this.mostrarFormulario = false;
    this.candidatoActual = this.nuevoCandidato();
    this.mensajeError = '';
  }

  guardarCandidato(): void {

    if (this.guardando) {
      return;
    }

    this.mensajeError = '';
    this.mensajeExito = '';

    if (
      !this.candidatoActual.nombre.trim() ||
      !this.candidatoActual.apellido.trim() ||
      !this.candidatoActual.correo.trim()
    ) {
      this.mensajeError =
        'Completa el nombre, apellido y correo electrónico.';
      return;
    }

    if (!this.candidatoActual.idioma?.idIdioma) {
      this.mensajeError = 'Selecciona el idioma del candidato.';
      return;
    }

    this.guardando = true;

    const datos: Candidato = {
      ...this.candidatoActual,
      nombre: this.candidatoActual.nombre.trim(),
      apellido: this.candidatoActual.apellido.trim(),
      correo: this.candidatoActual.correo.trim(),
      telefono: this.candidatoActual.telefono.trim(),
      direccion: this.candidatoActual.direccion.trim(),
      idioma: {
        idIdioma: this.candidatoActual.idioma.idIdioma
      }
    };

    this.candidatoService.guardar(datos).subscribe({
      next: (candidatoGuardado) => {

        this.guardando = false;

        // Incorporar inmediatamente el candidato devuelto por el servidor.
        if (candidatoGuardado?.idCandidato) {
          this.candidatos = [
            candidatoGuardado,
            ...this.candidatos.filter(
              candidato =>
                candidato.idCandidato !== candidatoGuardado.idCandidato
            )
          ];
        } else {
          // Si el servidor no devuelve el registro, recuperar la lista.
          this.cargarCandidatos();
        }

        this.mostrarFormulario = false;
        this.candidatoActual = this.nuevoCandidato();

        this.mensajeExito = 'Candidato registrado correctamente.';
      },

      error: (error) => {
        console.error('Error al guardar candidato:', error);

        this.mensajeError =
          error.error?.message ||
          error.error?.error ||
          'No fue posible registrar el candidato.';

        this.guardando = false;
      }
    });
  }

  get candidatosFiltrados(): Candidato[] {

    const termino = this.busqueda.toLowerCase().trim();

    if (!termino) {
      return this.candidatos;
    }

    return this.candidatos.filter(candidato =>
      `${candidato.nombre} ${candidato.apellido} ${candidato.correo}`
        .toLowerCase()
        .includes(termino)
    );
  }

  get totalCandidatos(): number {
    return this.candidatos.length;
  }

  get candidatosActivos(): number {
    return this.candidatos.filter(
      candidato => candidato.estado === true
    ).length;
  }

  get candidatosInactivos(): number {
    return this.candidatos.filter(
      candidato => candidato.estado === false
    ).length;
  }

  // =====================================================
  // EVALUACIÓN (APTO / NO APTO) Y CONVERSIÓN A PROFESOR
  // =====================================================

  private nuevaEvaluacion() {
    return {
      puntuacionIdioma: 70,
      puntuacionDocente: 70,
      puntuacionMetodologia: 70,
      observaciones: ''
    };
  }

  // Obtiene la evaluación más reciente de cada candidato.
  cargarEvaluaciones(): void {
    for (const candidato of this.candidatos) {
      if (!candidato.idCandidato) {
        continue;
      }

      this.academico.evaluacionesDeCandidato(candidato.idCandidato).subscribe({
        next: lista => {
          if (lista.length > 0) {
            this.evaluaciones.set(candidato.idCandidato!, lista[0]);
          }
        },
        error: () => {}
      });
    }
  }

  ultimaEvaluacion(candidato: Candidato): EvaluacionCandidato | undefined {
    return candidato.idCandidato ? this.evaluaciones.get(candidato.idCandidato) : undefined;
  }

  get promedioEvaluacion(): number {
    const e = this.evaluacion;
    return (Number(e.puntuacionIdioma) + Number(e.puntuacionDocente) + Number(e.puntuacionMetodologia)) / 3;
  }

  abrirEvaluacion(candidato: Candidato): void {
    this.candidatoEvaluado = candidato;
    this.evaluacion = this.nuevaEvaluacion();
    this.errorEvaluacion = '';
    this.historial = [];

    if (candidato.idCandidato) {
      this.academico.evaluacionesDeCandidato(candidato.idCandidato).subscribe({
        next: lista => this.historial = lista,
        error: () => this.historial = []
      });
    }
  }

  cerrarEvaluacion(): void {
    this.candidatoEvaluado = null;
  }

  guardarEvaluacion(): void {
    const candidato = this.candidatoEvaluado;

    if (!candidato?.idCandidato) {
      return;
    }

    this.guardandoEvaluacion = true;
    this.errorEvaluacion = '';

    this.academico.evaluarCandidato({
      candidato: { idCandidato: candidato.idCandidato },
      puntuacionIdioma: Number(this.evaluacion.puntuacionIdioma),
      puntuacionDocente: Number(this.evaluacion.puntuacionDocente),
      puntuacionMetodologia: Number(this.evaluacion.puntuacionMetodologia),
      observaciones: this.evaluacion.observaciones || null
    }).subscribe({
      next: resultado => {
        this.evaluaciones.set(candidato.idCandidato!, resultado);
        this.guardandoEvaluacion = false;
        this.candidatoEvaluado = null;
        this.mensajeExito = `Evaluación registrada: ${resultado.resultado} (${resultado.puntuacionFinal}).`;
      },
      error: err => {
        this.guardandoEvaluacion = false;
        this.errorEvaluacion = mensajeDeError(err, 'No fue posible registrar la evaluación.');
      }
    });
  }

  convertir(candidato: Candidato): void {
    if (!candidato.idCandidato || this.convirtiendo) {
      return;
    }

    const confirmar = window.confirm(
      `¿Convertir a ${candidato.nombre} ${candidato.apellido} en profesor? ` +
      'Se creará su expediente docente con los datos del candidato.'
    );

    if (!confirmar) {
      return;
    }

    this.convirtiendo = true;
    this.mensajeError = '';
    this.mensajeExito = '';

    this.academico.convertirEnProfesor(candidato.idCandidato).subscribe({
      next: () => {
        this.convirtiendo = false;
        this.mensajeExito = 'El candidato fue convertido en profesor. Puedes verlo en Gestión de profesores.';
      },
      error: err => {
        this.convirtiendo = false;
        this.mensajeError = mensajeDeError(err, 'No fue posible convertir al candidato en profesor.');
      }
    });
  }
}
