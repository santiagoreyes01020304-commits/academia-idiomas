import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Icono } from '../../shared/icono';
import { AcademiaIa, AptiaDocService, ConsumoIa, ConsumoPlataforma, EntradaConocimiento, PruebaIa } from '../../services/aptiadoc.service';
import { mensajeDeError } from '../../services/academico.service';

const MESES = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'];

const FUNCIONES: Record<string, string> = {
  PRUEBA_CONEXION: 'Prueba de conexión',
  ASISTENTE: 'Asistente del panel',
  ASISTENTE_PUBLICO: 'Asistente público',
  EXAMENES: 'Generación de exámenes',
  CORRECCION: 'Corrección asistida',
  HABILIDADES: 'Perfil de habilidades',
  CANDIDATOS: 'Evaluación de candidatos',
  VOZ: 'Práctica por voz',
  ANALITICA: 'Analítica'
};

const ERRORES: Record<string, string> = {
  NO_CONFIGURADO: 'Sin credencial',
  CREDENCIAL_INVALIDA: 'Credencial inválida',
  LIMITE_PROVEEDOR: 'Límite del proveedor',
  SOLICITUD_RECHAZADA: 'Solicitud rechazada',
  TIEMPO_AGOTADO: 'Tiempo agotado',
  ERROR_PROVEEDOR: 'Proveedor no disponible',
  PROVEEDOR_SATURADO: 'Proveedor saturado',
  RESPUESTA_VACIA: 'Respuesta vacía'
};

/** AptiaDoc AI: estado de la conexión, consumo de la academia y cuotas de la plataforma. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-aptiadoc',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono],
  templateUrl: './aptiadoc.html',
  styleUrl: './aptiadoc.scss'
})
export class AptiaDoc implements OnInit {
  readonly esPlataforma = localStorage.getItem('plataforma') === 'true';

  datos: ConsumoIa | null = null;
  plataforma: ConsumoPlataforma | null = null;
  prueba: PruebaIa | null = null;
  probando = false;
  cambiando = false;
  error = '';
  mensaje = '';
  edicion: { id: number; cuota: number | null; limite: number | null } | null = null;

  // Base de conocimiento (Fase 4)
  ambito: 'ACADEMIA' | 'PLATAFORMA' = 'ACADEMIA';
  entradas: EntradaConocimiento[] = [];
  entradaEdicion: EntradaConocimiento | null = null;
  porEliminar: number | null = null;

  constructor(private servicio: AptiaDocService) {}

  ngOnInit(): void { this.cargar(); this.cargarConocimiento(); }

  cargar(): void {
    this.servicio.consumo().subscribe({
      next: d => this.datos = d,
      error: e => this.error = mensajeDeError(e, 'No se pudo cargar el consumo de AptiaDoc AI.')
    });
    if (this.esPlataforma) {
      this.servicio.consumoAcademias().subscribe({
        next: d => this.plataforma = d,
        error: e => this.error = mensajeDeError(e, 'No se pudo cargar el consumo de las academias.')
      });
    }
  }

  probar(): void {
    this.probando = true; this.prueba = null; this.error = ''; this.mensaje = '';
    this.servicio.probar().subscribe({
      next: r => { this.probando = false; this.prueba = r; this.cargar(); },
      error: e => { this.probando = false; this.error = mensajeDeError(e, 'La prueba de conexión falló.'); this.cargar(); }
    });
  }

  alternar(): void {
    if (!this.datos) return;
    const nuevo = !this.datos.habilitado;
    this.cambiando = true; this.error = ''; this.mensaje = '';
    this.servicio.configurar(nuevo).subscribe({
      next: () => { this.cambiando = false; this.mensaje = nuevo ? 'AptiaDoc AI activado en la academia.' : 'AptiaDoc AI desactivado en la academia.'; this.cargar(); },
      error: e => { this.cambiando = false; this.error = mensajeDeError(e, 'No se pudo cambiar la configuración.'); }
    });
  }

  editar(a: AcademiaIa): void { this.edicion = { id: a.idAcademia, cuota: a.cuotaPropia, limite: a.limiteHora }; }

  guardar(): void {
    if (!this.edicion) return;
    const e = this.edicion;
    this.servicio.actualizarAcademia(e.id, { cuotaTokensMes: e.cuota ?? null, limiteMensajesHora: e.limite ?? null }).subscribe({
      next: () => { this.edicion = null; this.mensaje = 'Cuota actualizada.'; this.cargar(); },
      error: err => this.error = mensajeDeError(err, 'No se pudo actualizar la cuota.')
    });
  }

  cargarConocimiento(): void {
    this.servicio.conocimiento(this.ambito).subscribe({
      next: e => this.entradas = e,
      error: err => this.error = mensajeDeError(err, 'No se pudo cargar la base de conocimiento.')
    });
  }

  cambiarAmbito(a: 'ACADEMIA' | 'PLATAFORMA'): void { this.ambito = a; this.entradaEdicion = null; this.cargarConocimiento(); }

  nuevaEntrada(): void { this.entradaEdicion = { titulo: '', contenido: '', publico: this.ambito === 'PLATAFORMA', activo: true }; }

  editarEntrada(e: EntradaConocimiento): void { this.entradaEdicion = { ...e }; }

  guardarEntrada(): void {
    const e = this.entradaEdicion;
    if (!e || !e.titulo.trim() || !e.contenido.trim()) { this.error = 'Escribe el título y el contenido.'; return; }
    this.servicio.guardarConocimiento(e, this.ambito).subscribe({
      next: () => { this.entradaEdicion = null; this.mensaje = 'Base de conocimiento actualizada.'; this.cargarConocimiento(); },
      error: err => this.error = mensajeDeError(err, 'No se pudo guardar la entrada.')
    });
  }

  eliminarEntrada(id: number): void {
    this.servicio.eliminarConocimiento(id, this.ambito).subscribe({
      next: () => { this.porEliminar = null; this.mensaje = 'Entrada eliminada.'; this.cargarConocimiento(); },
      error: err => this.error = mensajeDeError(err, 'No se pudo eliminar la entrada.')
    });
  }

  funcion(f: string): string { return FUNCIONES[f] ?? f; }
  errorIa(c?: string): string { return c ? (ERRORES[c] ?? c) : ''; }
  mes(h: { anio: number; mes: number }): string { return `${MESES[h.mes - 1]} ${h.anio}`; }
  maxHistorial(): number { return Math.max(1, ...(this.datos?.historial ?? []).map(h => h.tokens)); }
  totalLlamadas(): number { return (this.datos?.porFuncion ?? []).reduce((s, f) => s + Number(f.llamadas), 0); }
  totalErrores(): number { return (this.datos?.porFuncion ?? []).reduce((s, f) => s + Number(f.errores), 0); }
}
