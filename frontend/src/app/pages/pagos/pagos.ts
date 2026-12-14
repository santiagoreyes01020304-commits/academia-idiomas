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
import { METODOS_PAGO } from '../inscripciones/inscripciones';

const ESTADOS_PAGO = ['PAGADO', 'PENDIENTE', 'VENCIDO', 'ANULADO'];

interface FormularioPago {
  idPago?: number;
  idEstudiante: number | null;
  idMatricula: number | null;
  monto: number | null;
  metodoPago: string;
  concepto: string;
  referencia: string;
  estado: string;
  fechaPago?: string | null;
}

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-pagos',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './pagos.html'
})
export class Pagos implements OnInit {

  readonly estados = ESTADOS_PAGO;
  metodos: string[] = [...METODOS_PAGO];

  pagos: Pago[] = [];
  matriculas: Matricula[] = [];
  estudiantes: Estudiante[] = [];
  usuarios: Usuario[] = [];

  cargando = false;
  guardando = false;
  mensaje = '';
  error = '';

  busqueda = '';
  filtroEstado = '';
  filtroMetodo = '';

  modal = false;
  formulario: FormularioPago = this.formularioVacio();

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

  private formularioVacio(): FormularioPago {
    return {
      idEstudiante: null,
      idMatricula: null,
      monto: null,
      metodoPago: 'EFECTIVO',
      concepto: '',
      referencia: '',
      estado: 'PAGADO'
    };
  }

  cargar(): void {
    this.cargando = true;
    this.error = '';

    forkJoin({
      pagos: this.academico.listarPagos(),
      matriculas: this.academico.listarMatriculas().pipe(catchError(() => of([]))),
      estudiantes: this.estudianteService.listar().pipe(catchError(() => of([]))),
      usuarios: this.usuarioService.listar().pipe(catchError(() => of([])))
    }).subscribe({
      next: datos => {
        this.pagos = datos.pagos;
        this.matriculas = datos.matriculas;
        this.estudiantes = datos.estudiantes;
        this.usuarios = datos.usuarios;
        this.cargando = false;
      },
      error: err => {
        this.error = mensajeDeError(err, 'No fue posible cargar los pagos.');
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

  cursoDe(pago: Pago): string {
    const curso = ((pago.matricula as Matricula | null)?.curso as Curso | null);
    return curso?.nombreCurso ?? 'Sin inscripción asociada';
  }

  claseEstado(estado?: string | null): string {
    switch ((estado || '').toUpperCase()) {
      case 'PAGADO': return 'verde';
      case 'PENDIENTE': return 'ambar';
      case 'VENCIDO': return 'rojo';
      default: return '';
    }
  }

  private suma(estado: string): number {
    return this.pagos
      .filter(p => p.estado === estado)
      .reduce((total, p) => total + Number(p.monto || 0), 0);
  }

  get totalCobrado(): number { return this.suma('PAGADO'); }
  get totalPendiente(): number { return this.suma('PENDIENTE') + this.suma('VENCIDO'); }

  get cobradoEsteMes(): number {
    const mes = new Date().toISOString().slice(0, 7);
    return this.pagos
      .filter(p => p.estado === 'PAGADO' && (p.fechaPago || '').startsWith(mes))
      .reduce((total, p) => total + Number(p.monto || 0), 0);
  }

  get porcentajeCobrado(): number {
    const total = this.totalCobrado + this.totalPendiente;
    return total === 0 ? 0 : Math.round((this.totalCobrado / total) * 100);
  }

  // Monto cobrado por método de pago, para el gráfico de barras.
  get resumenMetodos(): { metodo: string; monto: number; porcentaje: number }[] {
    const total = this.totalCobrado || 1;

    return this.metodos
      .map(metodo => {
        const monto = this.pagos
          .filter(p => p.estado === 'PAGADO' && p.metodoPago === metodo)
          .reduce((t, p) => t + Number(p.monto || 0), 0);
        return { metodo, monto, porcentaje: Math.round((monto / total) * 100) };
      })
      .filter(r => r.monto > 0);
  }

  get pagosFiltrados(): Pago[] {
    const termino = this.busqueda.trim().toLowerCase();

    return this.pagos.filter(p =>
      (!this.filtroEstado || p.estado === this.filtroEstado) &&
      (!this.filtroMetodo || p.metodoPago === this.filtroMetodo) &&
      (!termino ||
        `${this.nombreEstudiante(p.estudiante?.idEstudiante)} ${p.concepto ?? ''} ${p.referencia ?? ''} ${this.cursoDe(p)}`
          .toLowerCase()
          .includes(termino))
    );
  }

  get matriculasDelEstudiante(): Matricula[] {
    return this.matriculas.filter(m => m.estudiante?.idEstudiante === this.formulario.idEstudiante);
  }

  // ---------- Formulario ----------

  abrir(pago?: Pago): void {
    this.error = '';
    this.mensaje = '';

    this.formulario = pago
      ? {
          idPago: pago.idPago,
          idEstudiante: pago.estudiante?.idEstudiante ?? null,
          idMatricula: (pago.matricula as Matricula | null)?.idMatricula ?? null,
          monto: Number(pago.monto),
          metodoPago: pago.metodoPago,
          concepto: pago.concepto ?? '',
          referencia: pago.referencia ?? '',
          estado: pago.estado,
          fechaPago: pago.fechaPago
        }
      : this.formularioVacio();

    this.modal = true;
  }

  cambiarEstudiante(): void {
    if (!this.matriculasDelEstudiante.some(m => m.idMatricula === this.formulario.idMatricula)) {
      this.formulario.idMatricula = null;
    }
  }

  guardar(): void {
    const f = this.formulario;

    if (!f.idEstudiante) {
      this.error = 'Selecciona el estudiante.';
      return;
    }

    if (!f.monto || f.monto <= 0) {
      this.error = 'Indica un monto mayor que cero.';
      return;
    }

    this.guardando = true;
    this.error = '';

    this.academico.guardarPago({
      idPago: f.idPago,
      estudiante: { idEstudiante: f.idEstudiante },
      matricula: f.idMatricula ? { idMatricula: f.idMatricula } : null,
      monto: f.monto,
      metodoPago: f.metodoPago,
      concepto: f.concepto || null,
      referencia: f.referencia || null,
      estado: f.estado,
      fechaPago: f.fechaPago
    }).subscribe({
      next: () => {
        this.guardando = false;
        this.modal = false;
        this.mensaje = f.idPago ? 'Pago actualizado correctamente.' : 'Pago registrado correctamente.';
        this.cargar();
      },
      error: err => {
        this.guardando = false;
        this.error = mensajeDeError(err, 'No fue posible guardar el pago.');
      }
    });
  }

  marcarPagado(pago: Pago): void {
    this.academico.guardarPago({
      ...pago,
      estudiante: { idEstudiante: pago.estudiante!.idEstudiante },
      matricula: (pago.matricula as Matricula | null)?.idMatricula
        ? { idMatricula: (pago.matricula as Matricula).idMatricula! }
        : null,
      estado: 'PAGADO'
    }).subscribe({
      next: () => {
        this.mensaje = 'Pago marcado como pagado.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(err, 'No fue posible actualizar el pago.')
    });
  }

  eliminar(pago: Pago): void {
    if (!pago.idPago || !confirm('¿Eliminar este pago? Esta acción no se puede deshacer.')) {
      return;
    }

    this.academico.eliminarPago(pago.idPago).subscribe({
      next: () => {
        this.mensaje = 'Pago eliminado.';
        this.cargar();
      },
      error: err => this.error = mensajeDeError(err, 'No fue posible eliminar el pago.')
    });
  }
}
