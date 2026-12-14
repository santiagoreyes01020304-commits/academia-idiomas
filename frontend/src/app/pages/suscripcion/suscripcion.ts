import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Icono } from '../../shared/icono';
import { DatosSuscripcion, Plan, SaasService } from '../../services/saas.service';
import { mensajeDeError } from '../../services/academico.service';

/** Plan contratado por la academia, uso frente a los límites y cambio de plan. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-suscripcion',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono],
  templateUrl: './suscripcion.html',
  styleUrl: './suscripcion.scss'
})
export class Suscripcion implements OnInit {
  readonly metodos = [
    { valor: 'TARJETA', etiqueta: 'Tarjeta', icono: 'tarjeta' },
    { valor: 'TRANSFERENCIA', etiqueta: 'Transferencia', icono: 'tendencia' },
    { valor: 'PAYPAL', etiqueta: 'PayPal', icono: 'dinero' }
  ];

  datos: DatosSuscripcion | null = null;
  error = '';
  mensaje = '';
  planElegido: Plan | null = null;
  metodo = 'TARJETA';
  guardando = false;

  constructor(private servicio: SaasService) {}

  ngOnInit(): void { this.cargar(); }

  cargar(): void {
    this.servicio.suscripcion().subscribe({
      next: d => this.datos = d,
      error: e => this.error = mensajeDeError(e, 'No se pudo cargar la suscripción.')
    });
  }

  esActual(p: Plan): boolean { return this.datos?.suscripcion?.plan.idPlan === p.idPlan; }

  uso(clave: 'estudiantes' | 'profesores' | 'cursos'): { usado: number; limite: number | null; porcentaje: number } {
    const usado = this.datos?.uso[clave] ?? 0;
    const plan = this.datos?.suscripcion?.plan;
    const limite = plan ? (clave === 'estudiantes' ? plan.maxEstudiantes : clave === 'profesores' ? plan.maxProfesores : plan.maxCursos) : null;
    return { usado, limite, porcentaje: limite ? Math.min(100, Math.round(usado * 100 / limite)) : 0 };
  }

  colorEstado(estado: string): string {
    return ({ ACTIVA: 'verde', PRUEBA: 'azul', VENCIDA: 'rojo', CANCELADA: '' } as Record<string, string>)[estado] ?? '';
  }

  etiquetaEstado(estado: string): string {
    return ({ ACTIVA: 'Activa', PRUEBA: 'Período de prueba', VENCIDA: 'Vencida', CANCELADA: 'Cancelada' } as Record<string, string>)[estado] ?? estado;
  }

  elegir(p: Plan): void { this.planElegido = p; this.error = ''; }

  confirmar(): void {
    if (!this.planElegido) return;
    this.guardando = true;
    this.servicio.cambiarPlan(this.planElegido.idPlan, this.metodo).subscribe({
      next: s => {
        this.guardando = false;
        this.planElegido = null;
        this.mensaje = `Plan ${s.plan.nombre} activado hasta el ${new Date(s.fechaFin + 'T00:00:00').toLocaleDateString('es-DO')}. Referencia ${s.referencia}.`;
        this.cargar();
      },
      error: e => { this.guardando = false; this.error = mensajeDeError(e, 'No se pudo cambiar el plan.'); }
    });
  }
}
