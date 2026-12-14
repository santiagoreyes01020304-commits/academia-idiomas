import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import {
  AcademicoService,
  IdiomaRef,
  Nivel,
  mensajeDeError
} from '../../services/academico.service';

/** Niveles comunes del Marco Común Europeo de Referencia. */
const NIVELES_MCER = [
  { codigo: 'A1', descripcion: 'Acceso · Usuario básico' },
  { codigo: 'A2', descripcion: 'Plataforma · Usuario básico' },
  { codigo: 'B1', descripcion: 'Umbral · Usuario independiente' },
  { codigo: 'B2', descripcion: 'Avanzado · Usuario independiente' },
  { codigo: 'C1', descripcion: 'Dominio operativo eficaz · Usuario competente' },
  { codigo: 'C2', descripcion: 'Maestría · Usuario competente' }
];

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-idiomas',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './idiomas.html'
})
export class Idiomas implements OnInit {

  idiomas: IdiomaRef[] = [];
  niveles: Nivel[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  modalIdioma = false;
  idiomaActual: Partial<IdiomaRef> = {};

  idiomaSeleccionado: IdiomaRef | null = null;
  nuevoNivel = { nombreNivel: '', descripcion: '' };

  constructor(private academico: AcademicoService) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      idiomas: this.academico.listarIdiomas(),
      niveles: this.academico.listarNiveles()
    }).subscribe({
      next: ({ idiomas, niveles }) => {
        this.idiomas = idiomas;
        this.niveles = niveles;

        if (this.idiomaSeleccionado) {
          this.idiomaSeleccionado =
            idiomas.find(i => i.idIdioma === this.idiomaSeleccionado?.idIdioma) ?? null;
        }

        if (!this.idiomaSeleccionado && idiomas.length > 0) {
          this.idiomaSeleccionado = idiomas[0];
        }

        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar los idiomas.');
        this.cargando = false;
      }
    });
  }

  nivelesDe(idioma: IdiomaRef): Nivel[] {
    return this.niveles
      .filter(n => n.idioma?.idIdioma === idioma.idIdioma)
      .sort((a, b) => a.nombreNivel.localeCompare(b.nombreNivel));
  }

  get nivelesSeleccionados(): Nivel[] {
    return this.idiomaSeleccionado ? this.nivelesDe(this.idiomaSeleccionado) : [];
  }

  get nivelesMcerFaltantes(): typeof NIVELES_MCER {
    const existentes = new Set(this.nivelesSeleccionados.map(n => n.nombreNivel.toUpperCase()));
    return NIVELES_MCER.filter(n => !existentes.has(n.codigo));
  }

  seleccionar(idioma: IdiomaRef): void {
    this.idiomaSeleccionado = idioma;
    this.nuevoNivel = { nombreNivel: '', descripcion: '' };
  }

  // ---------- Idiomas ----------

  abrirIdioma(idioma?: IdiomaRef): void {
    this.idiomaActual = idioma ? { ...idioma } : { nombreIdioma: '', descripcion: '' };
    this.modalIdioma = true;
    this.error = '';
  }

  guardarIdioma(): void {
    if (!this.idiomaActual.nombreIdioma?.trim()) {
      this.error = 'Escribe el nombre del idioma.';
      return;
    }

    this.guardando = true;

    this.academico.guardarIdioma({
      ...this.idiomaActual,
      nombreIdioma: this.idiomaActual.nombreIdioma.trim()
    }).subscribe({
      next: idioma => {
        this.mensaje = 'Idioma guardado correctamente.';
        this.modalIdioma = false;
        this.guardando = false;
        this.idiomaSeleccionado = idioma;
        this.cargar();
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible guardar el idioma.');
        this.guardando = false;
      }
    });
  }

  eliminarIdioma(idioma: IdiomaRef): void {
    if (!confirm(`¿Eliminar el idioma ${idioma.nombreIdioma}?`)) {
      return;
    }

    this.academico.eliminarIdioma(idioma.idIdioma).subscribe({
      next: () => {
        this.mensaje = 'Idioma eliminado.';
        if (this.idiomaSeleccionado?.idIdioma === idioma.idIdioma) {
          this.idiomaSeleccionado = null;
        }
        this.cargar();
      },
      error: err => this.error = mensajeDeError(
        err,
        'No se puede eliminar: el idioma tiene niveles, cursos o candidatos asociados.'
      )
    });
  }

  // ---------- Niveles ----------

  agregarNivel(codigo?: string, descripcion?: string): void {
    if (!this.idiomaSeleccionado) {
      return;
    }

    const nombre = (codigo ?? this.nuevoNivel.nombreNivel).trim().toUpperCase();

    if (!nombre) {
      this.error = 'Escribe el nombre del nivel.';
      return;
    }

    this.guardando = true;

    this.academico.guardarNivel({
      idioma: { idIdioma: this.idiomaSeleccionado.idIdioma },
      nombreNivel: nombre,
      descripcion: descripcion ?? this.nuevoNivel.descripcion
    }).subscribe({
      next: () => {
        this.nuevoNivel = { nombreNivel: '', descripcion: '' };
        this.guardando = false;
        this.mensaje = `Nivel ${nombre} agregado.`;
        this.cargar();
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible agregar el nivel.');
        this.guardando = false;
      }
    });
  }

  // Crea en un paso los niveles A1–C2 que aún no existen.
  agregarNivelesMcer(): void {
    const faltantes = this.nivelesMcerFaltantes;

    if (!this.idiomaSeleccionado || faltantes.length === 0) {
      return;
    }

    const idIdioma = this.idiomaSeleccionado.idIdioma;
    this.guardando = true;

    forkJoin(
      faltantes.map(n => this.academico.guardarNivel({
        idioma: { idIdioma },
        nombreNivel: n.codigo,
        descripcion: n.descripcion
      }))
    ).subscribe({
      next: () => {
        this.guardando = false;
        this.mensaje = `Se agregaron ${faltantes.length} niveles del MCER.`;
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible agregar los niveles.');
        this.cargar();
      }
    });
  }

  eliminarNivel(nivel: Nivel): void {
    if (!nivel.idNivel || !confirm(`¿Eliminar el nivel ${nivel.nombreNivel}?`)) {
      return;
    }

    this.academico.eliminarNivel(nivel.idNivel).subscribe({
      next: () => {
        this.mensaje = 'Nivel eliminado.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(
        err,
        'No se puede eliminar: el nivel está asignado a uno o más cursos.'
      )
    });
  }
}
