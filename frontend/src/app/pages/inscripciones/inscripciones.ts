import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { MantenimientoService } from '../../services/mantenimiento.service';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';

import {
  AcademicoService,
  Curso,
  Matricula,
  Pago,
  mensajeDeError
} from '../../services/academico.service';
import { Estudiante, EstudianteService } from '../../services/estudiante';
import { Usuario, UsuarioService } from '../../services/usuario.service';

export const ESTADOS_MATRICULA = ['ACTIVA', 'COMPLETADA', 'SUSPENDIDA', 'CANCELADA'];
export const METODOS_PAGO = ['EFECTIVO', 'TRANSFERENCIA', 'TARJETA', 'DEPÓSITO'];

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-inscripciones',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './inscripciones.html'
})
export class Inscripciones implements OnInit {

  readonly estados = ESTADOS_MATRICULA;
  metodos: string[] = [...METODOS_PAGO];

  matriculas: Matricula[] = [];
  cursos: Curso[] = [];
  estudiantes: Estudiante[] = [];
  usuarios: Usuario[] = [];
  pagos: Pago[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  busqueda = '';
  filtroEstado = '';
  filtroCurso: number | null = null;

  modalInscripcion = false;
  nuevaInscripcion = { idEstudiante: null as number | null, idCurso: null as number | null };

  modalPago = false;
  matriculaPago: Matricula | null = null;
  pagoForm = { monto: null as number | null, metodoPago: 'EFECTIVO', concepto: '', referencia: '', estado: 'PAGADO' };

  constructor(
    private mantenimiento: MantenimientoService,
    private academico: AcademicoService,
    private estudianteService: EstudianteService,
    private usuarioService: UsuarioService
  ) {}

  ngOnInit(): void {
    // Métodos de pago configurados en Mantenimiento (si existen).
    this.mantenimiento.listarMetodos(true).subscribe({
      next: lista => { if (lista.length > 0) this.metodos = lista.map(m => m.nombre); },
      error: () => {}
    });
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      matriculas: this.academico.listarMatriculas(),
      cursos: this.academico.listarCursos().pipe(catchError(() => of([]))),
      estudiantes: this.estudianteService.listar().pipe(catchError(() => of([]))),
      usuarios: this.usuarioService.listar().pipe(catchError(() => of([]))),
      pagos: this.academico.listarPagos().pipe(catchError(() => of([])))
    }).subscribe({
      next: datos => {
        this.matriculas = datos.matriculas;
        this.cursos = datos.cursos;
        this.estudiantes = datos.estudiantes;
        this.usuarios = datos.usuarios;
        this.pagos = datos.pagos;
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar las inscripciones.');
        this.cargando = false;
      }
    });
  }

  // ---------- Presentación ----------

  nombreEstudiante(idEstudiante?: number | null): string {
    const estudiante = this.estudiantes.find(e => e.idEstudiante === idEstudiante);
    const usuario = this.usuarios.find(u => u.idUsuario === estudiante?.idUsuario);
    return usuario ? `${usuario.nombre} ${usuario.apellido}` : `Estudiante #${idEstudiante ?? '—'}`;
  }

  correoEstudiante(idEstudiante?: number | null): string {
    const estudiante = this.estudiantes.find(e => e.idEstudiante === idEstudiante);
    return this.usuarios.find(u => u.idUsuario === estudiante?.idUsuario)?.correo ?? '';
  }

  curso(m: Matricula): Curso | null {
    return (m.curso as Curso) ?? null;
  }

  claseEstado(estado?: string | null): string {
    switch ((estado || '').toUpperCase()) {
      case 'ACTIVA': return 'verde';
      case 'COMPLETADA': return 'azul';
      case 'SUSPENDIDA': return 'ambar';
      case 'CANCELADA': return 'rojo';
      default: return '';
    }
  }

  totalPagado(m: Matricula): number {
    return this.pagos
      .filter(p => (p.matricula as Matricula | null)?.idMatricula === m.idMatricula && p.estado === 'PAGADO')
      .reduce((total, p) => total + Number(p.monto || 0), 0);
  }

  tienePagoPendiente(m: Matricula): boolean {
    return this.pagos.some(p =>
      (p.matricula as Matricula | null)?.idMatricula === m.idMatricula &&
      (p.estado === 'PENDIENTE' || p.estado === 'VENCIDO'));
  }

  get matriculasFiltradas(): Matricula[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.matriculas.filter(m =>
      (!this.filtroEstado || (m.estado || '').toUpperCase() === this.filtroEstado) &&
      (!this.filtroCurso || this.curso(m)?.idCurso === this.filtroCurso) &&
      (!termino ||
        `${this.nombreEstudiante(m.estudiante?.idEstudiante)} ${this.curso(m)?.nombreCurso ?? ''}`
          .toLowerCase()
          .includes(termino))
    );
  }

  contar(estado: string): number {
    return this.matriculas.filter(m => (m.estado || '').toUpperCase() === estado).length;
  }

  // Estudiantes que todavía no están inscritos en el curso elegido.
  get estudiantesDisponibles(): Estudiante[] {
    if (!this.nuevaInscripcion.idCurso) {
      return this.estudiantes;
    }

    const inscritos = new Set(
      this.matriculas
        .filter(m => this.curso(m)?.idCurso === this.nuevaInscripcion.idCurso)
        .map(m => m.estudiante?.idEstudiante)
    );

    return this.estudiantes.filter(e => !inscritos.has(e.idEstudiante));
  }

  // ---------- Inscripción ----------

  abrirInscripcion(): void {
    this.nuevaInscripcion = { idEstudiante: null, idCurso: null };
    this.error = '';
    this.mensaje = '';
    this.modalInscripcion = true;
  }

  inscribir(): void {
    const { idEstudiante, idCurso } = this.nuevaInscripcion;

    if (!idEstudiante || !idCurso) {
      this.error = 'Selecciona el curso y el estudiante.';
      return;
    }

    this.guardando = true;
    this.error = '';

    this.academico.guardarMatricula({
      estudiante: { idEstudiante },
      curso: { idCurso },
      estado: 'ACTIVA'
    }).subscribe({
      next: () => {
        this.guardando = false;
        this.modalInscripcion = false;
        this.mensaje = 'Estudiante inscrito correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible registrar la inscripción.');
      }
    });
  }

  cambiarEstado(m: Matricula, estado: string): void {
    if (!m.idMatricula || m.estado === estado) {
      return;
    }

    this.academico.guardarMatricula({
      idMatricula: m.idMatricula,
      estudiante: { idEstudiante: m.estudiante!.idEstudiante },
      curso: { idCurso: this.curso(m)!.idCurso! },
      fechaMatricula: m.fechaMatricula,
      estado
    }).subscribe({
      next: actualizada => {
        m.estado = actualizada.estado;
        this.mensaje = `Inscripción marcada como ${estado.toLowerCase()}.`;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible actualizar el estado.');
        this.cargar();
      }
    });
  }

  eliminar(m: Matricula): void {
    if (!m.idMatricula || !confirm('¿Eliminar esta inscripción?')) {
      return;
    }

    this.academico.eliminarMatricula(m.idMatricula).subscribe({
      next: () => {
        this.mensaje = 'Inscripción eliminada.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(
        err,
        'No se puede eliminar: la inscripción tiene pagos registrados.'
      )
    });
  }

  // ---------- Pago rápido ----------

  abrirPago(m: Matricula): void {
    this.matriculaPago = m;
    this.pagoForm = {
      monto: null,
      metodoPago: 'EFECTIVO',
      concepto: `Inscripción · ${this.curso(m)?.nombreCurso ?? ''}`,
      referencia: '',
      estado: 'PAGADO'
    };
    this.error = '';
    this.modalPago = true;
  }

  registrarPago(): void {
    const m = this.matriculaPago;

    if (!m?.idMatricula || !m.estudiante) {
      return;
    }

    if (!this.pagoForm.monto || this.pagoForm.monto <= 0) {
      this.error = 'Indica un monto mayor que cero.';
      return;
    }

    this.guardando = true;
    this.error = '';

    this.academico.guardarPago({
      estudiante: { idEstudiante: m.estudiante.idEstudiante },
      matricula: { idMatricula: m.idMatricula },
      monto: this.pagoForm.monto,
      metodoPago: this.pagoForm.metodoPago,
      concepto: this.pagoForm.concepto || null,
      referencia: this.pagoForm.referencia || null,
      estado: this.pagoForm.estado
    }).subscribe({
      next: () => {
        this.guardando = false;
        this.modalPago = false;
        this.mensaje = 'Pago registrado correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible registrar el pago.');
      }
    });
  }
}
