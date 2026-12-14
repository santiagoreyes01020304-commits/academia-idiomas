import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CursoPortal, PortalService, ResumenPortal } from '../../services/portal.service';
import { mensajeDeError } from '../../services/academico.service';

type Seccion = 'cursos' | 'aulas' | 'pagos';

/** Portal académico del estudiante. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-portal',
  standalone: true,
  imports: [CommonModule, RouterLink, Icono, Contador],
  templateUrl: './portal.html',
  styleUrl: './portal.scss'
})
export class Portal implements OnInit {
  datos: ResumenPortal | null = null;
  error = '';
  seccion: Seccion = 'cursos';
  abierto: number | null = null;

  constructor(private servicio: PortalService) {}

  ngOnInit(): void {
    this.servicio.resumen().subscribe({
      next: d => { this.datos = d; if (d.cursos.length === 1) this.abierto = d.cursos[0].curso.idCurso; },
      error: e => this.error = mensajeDeError(e, 'No se pudo cargar tu portal.')
    });
  }

  get saludo(): string {
    const h = new Date().getHours();
    return h < 12 ? 'Buenos días' : h < 19 ? 'Buenas tardes' : 'Buenas noches';
  }

  get primerNombre(): string { return (this.datos?.perfil.nombre || '').split(' ')[0]; }

  alternar(c: CursoPortal): void { this.abierto = this.abierto === c.curso.idCurso ? null : c.curso.idCurso; }

  nota(c: CursoPortal, idEvaluacion?: number): number | null {
    return c.resultado && idEvaluacion ? c.resultado.notas[String(idEvaluacion)] ?? null : null;
  }

  etiquetaEstado(e?: string): string {
    return ({ SIN_NOTAS: 'Sin notas aún', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', EN_CURSO: 'Vas bien', EN_RIESGO: 'Necesitas mejorar' } as Record<string, string>)[e || ''] ?? '';
  }

  colorEstado(e?: string): string {
    return ({ APROBADO: 'verde', REPROBADO: 'rojo', EN_CURSO: 'azul', EN_RIESGO: 'ambar' } as Record<string, string>)[e || ''] ?? '';
  }

  colorNota(n: number | null | undefined): string {
    if (n === null || n === undefined) return '';
    return n >= 90 ? 'excelente' : n >= 70 ? 'bien' : n >= 60 ? 'regular' : 'bajo';
  }

  colorPago(e: string): string { return ({ PAGADO: 'verde', PENDIENTE: 'ambar', VENCIDO: 'rojo' } as Record<string, string>)[e] ?? ''; }

  colorAsistencia(e: string): string { return ({ PRESENTE: 'verde', TARDE: 'ambar', AUSENTE: 'rojo', JUSTIFICADO: 'azul' } as Record<string, string>)[e] ?? ''; }
}
