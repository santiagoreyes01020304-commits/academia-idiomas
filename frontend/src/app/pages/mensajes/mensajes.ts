import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Icono } from '../../shared/icono';
import { Aviso, ComunicacionService, Contacto, Mensaje } from '../../services/comunicacion.service';
import { mensajeDeError } from '../../services/academico.service';

type Pestana = 'entrada' | 'enviados' | 'avisos';

/** Comunicación interna: bandeja de mensajes, enviados y avisos de la academia. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-mensajes',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono],
  templateUrl: './mensajes.html',
  styleUrl: './mensajes.scss'
})
export class Mensajes implements OnInit {
  readonly rol = (localStorage.getItem('rol') || '').toUpperCase();
  readonly puedePublicar = this.rol === 'ADMIN' || this.rol === 'SECRETARIA';
  readonly destinosAviso = [
    { valor: 'TODOS', etiqueta: 'Toda la academia' },
    { valor: 'PROFESOR', etiqueta: 'Profesores' },
    { valor: 'ESTUDIANTE', etiqueta: 'Estudiantes' },
    { valor: 'SECRETARIA', etiqueta: 'Secretaría' }
  ];

  pestana: Pestana = 'entrada';
  cargando = true;
  error = '';
  mensaje = '';
  busqueda = '';

  recibidos: Mensaje[] = [];
  enviados: Mensaje[] = [];
  avisos: Aviso[] = [];
  seleccionado: Mensaje | null = null;

  // Redacción
  redactando = false;
  enviando = false;
  contactos: Contacto[] = [];
  buscarContacto = '';
  destinatarios: Contacto[] = [];
  asunto = '';
  contenido = '';

  // Avisos
  editandoAviso: Aviso | null = null;

  constructor(private servicio: ComunicacionService, private ruta: ActivatedRoute) {}

  ngOnInit(): void {
    const p = this.ruta.snapshot.queryParamMap.get('pestana') as Pestana | null;
    if (p === 'avisos' || p === 'enviados') this.pestana = p;
    this.cargar();
  }

  cargar(): void {
    this.cargando = true;
    this.servicio.mensajes('entrada').subscribe({ next: l => { this.recibidos = l; this.cargando = false; }, error: e => this.fallo(e) });
    this.servicio.mensajes('enviados').subscribe({ next: l => this.enviados = l, error: () => {} });
    this.servicio.avisos().subscribe({ next: l => this.avisos = l, error: () => {} });
  }

  get noLeidos(): number { return this.recibidos.filter(m => !m.leido).length; }

  get lista(): Mensaje[] {
    const base = this.pestana === 'enviados' ? this.enviados : this.recibidos;
    const q = this.busqueda.trim().toLowerCase();
    if (!q) return base;
    return base.filter(m => [m.asunto, m.contenido, m.remitente, m.destinatario].some(t => (t || '').toLowerCase().includes(q)));
  }

  cambiar(p: Pestana): void {
    this.pestana = p;
    this.seleccionado = null;
    this.busqueda = '';
  }

  abrir(m: Mensaje): void {
    this.seleccionado = m;
    if (this.pestana === 'entrada' && !m.leido) {
      this.servicio.leer(m.idMensaje).subscribe({ next: actualizado => { m.leido = true; m.fechaLectura = actualizado.fechaLectura; } });
    }
  }

  eliminar(m: Mensaje): void {
    if (!confirm('¿Eliminar este mensaje de tu bandeja?')) return;
    this.servicio.eliminarMensaje(m.idMensaje).subscribe({
      next: () => {
        this.recibidos = this.recibidos.filter(x => x.idMensaje !== m.idMensaje);
        this.enviados = this.enviados.filter(x => x.idMensaje !== m.idMensaje);
        this.seleccionado = null;
        this.aviso('Mensaje eliminado.');
      },
      error: e => this.fallo(e)
    });
  }

  // ---------- Redactar ----------

  nuevo(destino?: Contacto, asunto = ''): void {
    this.redactando = true;
    this.error = '';
    this.destinatarios = destino ? [destino] : [];
    this.asunto = asunto;
    this.contenido = '';
    this.buscarContacto = '';
    if (this.contactos.length === 0) {
      this.servicio.contactos().subscribe({ next: l => this.contactos = l, error: e => this.fallo(e) });
    }
  }

  responder(m: Mensaje): void {
    const destino: Contacto = { idUsuario: m.idRemitente, nombre: m.remitente, correo: m.correoRemitente, rol: '' };
    this.nuevo(destino, m.asunto.startsWith('RE:') ? m.asunto : 'RE: ' + m.asunto);
    this.contenido = `\n\n— El ${new Date(m.fechaEnvio).toLocaleString('es-DO')}, ${m.remitente} escribió:\n${m.contenido}`;
  }

  get sugerencias(): Contacto[] {
    const q = this.buscarContacto.trim().toLowerCase();
    const elegidos = new Set(this.destinatarios.map(d => d.idUsuario));
    return this.contactos
      .filter(c => !elegidos.has(c.idUsuario))
      .filter(c => !q || c.nombre.toLowerCase().includes(q) || c.correo.toLowerCase().includes(q) || c.rol.toLowerCase().includes(q))
      .slice(0, 8);
  }

  agregar(c: Contacto): void {
    this.destinatarios = [...this.destinatarios, c];
    this.buscarContacto = '';
  }

  agregarGrupo(rol: string): void {
    const elegidos = new Set(this.destinatarios.map(d => d.idUsuario));
    this.destinatarios = [...this.destinatarios, ...this.contactos.filter(c => c.rol === rol && !elegidos.has(c.idUsuario))];
  }

  quitar(c: Contacto): void { this.destinatarios = this.destinatarios.filter(d => d.idUsuario !== c.idUsuario); }

  contarRol(rol: string): number { return this.contactos.filter(c => c.rol === rol).length; }

  enviar(): void {
    if (this.destinatarios.length === 0 || !this.asunto.trim() || !this.contenido.trim()) {
      this.error = 'Completa los destinatarios, el asunto y el mensaje.';
      return;
    }
    this.enviando = true;
    this.servicio.enviar({ destinatarios: this.destinatarios.map(d => d.idUsuario), asunto: this.asunto.trim(), contenido: this.contenido.trim() })
      .subscribe({
        next: r => {
          this.enviando = false;
          this.redactando = false;
          this.aviso(r.enviados === 1 ? 'Mensaje enviado.' : `Mensaje enviado a ${r.enviados} destinatarios.`);
          this.servicio.mensajes('enviados').subscribe(l => this.enviados = l);
        },
        error: e => { this.enviando = false; this.fallo(e); }
      });
  }

  // ---------- Avisos ----------

  nuevoAviso(): void { this.editandoAviso = { titulo: '', contenido: '', dirigidoA: 'TODOS', prioridad: 'NORMAL', activo: true }; this.error = ''; }

  editarAviso(a: Aviso): void { this.editandoAviso = { ...a }; this.error = ''; }

  guardarAviso(): void {
    const a = this.editandoAviso;
    if (!a || !a.titulo.trim() || !a.contenido.trim()) { this.error = 'El título y el contenido son obligatorios.'; return; }
    this.enviando = true;
    this.servicio.guardarAviso(a).subscribe({
      next: () => {
        this.enviando = false;
        this.editandoAviso = null;
        this.aviso(a.idAviso ? 'Aviso actualizado.' : 'Aviso publicado y notificado a los destinatarios.');
        this.servicio.avisos().subscribe(l => this.avisos = l);
      },
      error: e => { this.enviando = false; this.fallo(e); }
    });
  }

  alternarAviso(a: Aviso): void {
    this.servicio.guardarAviso({ ...a, activo: !a.activo }).subscribe({ next: () => a.activo = !a.activo, error: e => this.fallo(e) });
  }

  eliminarAviso(a: Aviso): void {
    if (!a.idAviso || !confirm('¿Eliminar este aviso?')) return;
    this.servicio.eliminarAviso(a.idAviso).subscribe({
      next: () => { this.avisos = this.avisos.filter(x => x.idAviso !== a.idAviso); this.aviso('Aviso eliminado.'); },
      error: e => this.fallo(e)
    });
  }

  etiquetaDestino(valor: string): string { return this.destinosAviso.find(d => d.valor === valor)?.etiqueta ?? valor; }

  // ---------- Apoyo ----------

  inicial(nombre: string): string { return (nombre || '?').trim().charAt(0).toUpperCase(); }

  colorRol(rol: string): string {
    return ({ ADMIN: 'morado', SECRETARIA: 'azul', PROFESOR: 'verde', ESTUDIANTE: 'ambar' } as Record<string, string>)[rol] ?? '';
  }

  private aviso(texto: string): void {
    this.mensaje = texto;
    this.error = '';
    setTimeout(() => this.mensaje = '', 3500);
  }

  private fallo(e: unknown): void {
    this.cargando = false;
    this.error = mensajeDeError(e, 'No se pudo completar la operación.');
  }
}
