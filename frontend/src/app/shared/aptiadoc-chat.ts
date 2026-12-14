import { ChangeDetectionStrategy, Component, ElementRef, Input, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Icono } from './icono';
import { AptiaDocService, ConversacionIa, MensajeChat } from '../services/aptiadoc.service';
import { mensajeDeError } from '../services/academico.service';

/**
 * AptiaDoc Assistant (Fase 4). Burbuja de chat flotante:
 *  - modo "panel": conversaciones guardadas del usuario autenticado, adaptadas a su rol y academia;
 *  - modo "publico": asistente del portal, sin sesión; la conversación vive solo en el navegador.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-aptiadoc-chat',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono],
  template: `
    @if (!abierto) {
      <button class="burbuja" type="button" (click)="abrir()" title="AptiaDoc AI" aria-label="Abrir el asistente AptiaDoc AI">
        <app-icono nombre="ia" [tam]="26" />
        <span class="etiqueta-burbuja">AptiaDoc AI</span>
      </button>
    } @else {
      <section class="chat" role="dialog" aria-label="Asistente AptiaDoc AI">
        <header>
          <div class="marca">
            <span class="logo"><app-icono nombre="ia" [tam]="18" /></span>
            <div>
              <strong>AptiaDoc AI</strong>
              <small>{{ modo === 'publico' ? 'Asistente de AcademiaIdiomas' : (tipo === 'PRACTICA' ? 'Práctica de idioma' : 'Tu asistente académico') }}</small>
            </div>
          </div>
          <div class="acciones">
            @if (modo === 'panel') {
              <button type="button" (click)="verHistorial = !verHistorial" title="Conversaciones"><app-icono nombre="reloj" [tam]="16" /></button>
            }
            <button type="button" (click)="nueva()" title="Nueva conversación"><app-icono nombre="mas" [tam]="16" /></button>
            <button type="button" (click)="abierto = false" title="Cerrar"><app-icono nombre="x" [tam]="16" /></button>
          </div>
        </header>

        @if (verHistorial) {
          <div class="historial">
            <p class="titulo-historial">Conversaciones</p>
            @for (c of conversaciones; track c.idConversacion) {
              <div class="item" [class.activa]="c.idConversacion === idConversacion">
                <button type="button" class="abrir" (click)="cargar(c)">
                  <span>{{ c.titulo }}</span>
                  <small>{{ c.tipo === 'PRACTICA' ? 'Práctica' : 'Consulta' }} · {{ c.fechaActualizacion | date: 'dd/MM HH:mm' }}</small>
                </button>
                <button type="button" class="borrar" (click)="eliminar(c)" title="Eliminar"><app-icono nombre="basura" [tam]="14" /></button>
              </div>
            } @empty {
              <p class="vacio">Aún no tienes conversaciones.</p>
            }
          </div>
        } @else {
          <div class="mensajes" #lista>
            @if (mensajes.length === 0) {
              <div class="bienvenida">
                <p><strong>¡Hola!</strong> {{ modo === 'publico'
                  ? 'Soy AptiaDoc, el asistente de AcademiaIdiomas. Pregúntame por las funciones, los planes o cómo registrar tu academia.'
                  : 'Soy AptiaDoc, tu asistente. Puedo responder sobre tus cursos, notas, tareas y avisos, o ayudarte a practicar un idioma.' }}</p>
                @if (modo === 'panel') {
                  <div class="tipos">
                    <button type="button" [class.activo]="tipo === 'ASISTENTE'" (click)="tipo = 'ASISTENTE'">Consulta</button>
                    <button type="button" [class.activo]="tipo === 'PRACTICA'" (click)="tipo = 'PRACTICA'">Práctica de idioma</button>
                  </div>
                }
                <div class="sugerencias">
                  @for (s of sugerencias(); track s) { <button type="button" (click)="texto = s; enviar()">{{ s }}</button> }
                </div>
              </div>
            }
            @for (m of mensajes; track $index) {
              <div class="mensaje" [class.usuario]="m.emisor === 'USUARIO'">
                @if (m.emisor === 'USUARIO') { <p>{{ m.contenido }}</p> }
                @else { <div class="md" [innerHTML]="formato(m.contenido)"></div> }
              </div>
            }
            @if (enviando) { <div class="mensaje escribiendo"><span></span><span></span><span></span></div> }
            @if (error) { <div class="error">{{ error }}</div> }
          </div>

          <form class="entrada" (ngSubmit)="enviar()">
            <textarea name="texto" [(ngModel)]="texto" rows="1" maxlength="2000" [disabled]="enviando || noDisponible"
              [placeholder]="noDisponible ? 'AptiaDoc AI no está disponible' : 'Escribe tu pregunta…'"
              (keydown.enter)="alPulsarEnter($event)"></textarea>
            <button type="submit" [disabled]="enviando || !texto.trim() || noDisponible" title="Enviar"><app-icono nombre="enviar" [tam]="18" /></button>
          </form>
          <p class="aviso">Las respuestas de la IA pueden contener errores. No compartas datos personales.</p>
        }
      </section>
    }
  `,
  styles: [`
    :host { position: fixed; right: 22px; bottom: 22px; z-index: 1000; font-family: inherit; }
    .burbuja { display: flex; align-items: center; gap: 8px; padding: 12px 18px 12px 14px; border: none; border-radius: 999px; cursor: pointer; color: #fff;
      background: linear-gradient(135deg, #4338ca, #7c3aed); box-shadow: 0 14px 30px -10px rgba(67, 56, 202, .7); font: inherit; font-weight: 700; font-size: 14px; }
    .burbuja:hover { transform: translateY(-2px); }
    .chat { width: 380px; height: min(600px, calc(100vh - 44px)); display: flex; flex-direction: column; background: #fff; border-radius: 20px;
      box-shadow: 0 24px 60px -16px rgba(15, 23, 42, .45); border: 1px solid #e6e8f5; overflow: hidden; }
    header { display: flex; justify-content: space-between; align-items: center; padding: 14px 14px 14px 16px; color: #fff;
      background: linear-gradient(120deg, #1e1b4b, #4338ca 60%, #7c3aed); }
    .marca { display: flex; align-items: center; gap: 10px; }
    .logo { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; background: rgba(255,255,255,.18); }
    .marca strong { display: block; font-size: 15px; } .marca small { display: block; font-size: 11px; opacity: .8; }
    .acciones { display: flex; gap: 4px; }
    .acciones button { display: grid; place-items: center; width: 30px; height: 30px; border: none; border-radius: 8px; cursor: pointer; color: #fff; background: rgba(255,255,255,.12); }
    .acciones button:hover { background: rgba(255,255,255,.25); }
    .mensajes, .historial { flex: 1; overflow-y: auto; padding: 14px; background: #f7f8fc; }
    .mensaje { max-width: 86%; margin: 0 0 10px; padding: 10px 12px; border-radius: 14px 14px 14px 4px; background: #fff; border: 1px solid #e8eaf3;
      color: #1f2937; font-size: 13.5px; line-height: 1.5; word-wrap: break-word; }
    .mensaje.usuario { margin-left: auto; border-radius: 14px 14px 4px 14px; color: #fff; background: linear-gradient(135deg, #4338ca, #6d28d9); border: none; }
    .mensaje p { margin: 0; white-space: pre-wrap; }
    .md :first-child { margin-top: 0; } .md :last-child { margin-bottom: 0; }
    .md ::ng-deep p { margin: 0 0 6px; } .md ::ng-deep ul, .md ::ng-deep ol { margin: 4px 0 6px; padding-left: 18px; }
    .md ::ng-deep code { padding: 1px 5px; border-radius: 5px; background: #eef0fb; font-size: 12px; }
    .escribiendo { display: flex; gap: 4px; width: 54px; }
    .escribiendo span { width: 7px; height: 7px; border-radius: 50%; background: #a5b4fc; animation: punto 1s infinite ease-in-out; }
    .escribiendo span:nth-child(2) { animation-delay: .15s; } .escribiendo span:nth-child(3) { animation-delay: .3s; }
    @keyframes punto { 0%, 80%, 100% { opacity: .3; transform: translateY(0); } 40% { opacity: 1; transform: translateY(-3px); } }
    .bienvenida { padding: 6px 2px 10px; font-size: 13.5px; color: #374151; line-height: 1.5; }
    .bienvenida p { margin: 0 0 12px; }
    .tipos { display: flex; gap: 6px; margin-bottom: 10px; }
    .tipos button { flex: 1; padding: 7px; border-radius: 10px; border: 1px solid #d9dcef; background: #fff; cursor: pointer; font: inherit; font-size: 12.5px; color: #4b5563; }
    .tipos button.activo { border-color: #6366f1; color: #4338ca; background: #eef0ff; font-weight: 600; }
    .sugerencias { display: flex; flex-direction: column; gap: 6px; }
    .sugerencias button { text-align: left; padding: 8px 10px; border-radius: 10px; border: 1px dashed #c7cbe8; background: #fff; cursor: pointer; font: inherit; font-size: 12.5px; color: #4338ca; }
    .sugerencias button:hover { background: #f3f4ff; }
    .error { margin: 6px 0; padding: 9px 11px; border-radius: 10px; background: #fef2f2; color: #b91c1c; font-size: 12.5px; }
    .entrada { display: flex; gap: 8px; align-items: flex-end; padding: 10px 12px 6px; border-top: 1px solid #eceef6; background: #fff; }
    textarea { flex: 1; resize: none; max-height: 110px; padding: 10px 12px; border-radius: 12px; border: 1px solid #d9dcef; font: inherit; font-size: 13.5px; outline: none; }
    textarea:focus { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99, 102, 241, .15); }
    .entrada button { display: grid; place-items: center; width: 40px; height: 40px; border: none; border-radius: 12px; cursor: pointer; color: #fff; background: linear-gradient(135deg, #4338ca, #7c3aed); }
    .entrada button:disabled { opacity: .45; cursor: not-allowed; }
    .aviso { margin: 0; padding: 2px 12px 10px; font-size: 10.5px; color: #9ca3af; background: #fff; text-align: center; }
    .titulo-historial { margin: 0 0 8px; font-size: 12px; font-weight: 700; color: #6b7280; text-transform: uppercase; letter-spacing: .06em; }
    .item { display: flex; align-items: center; gap: 4px; margin-bottom: 6px; border-radius: 12px; background: #fff; border: 1px solid #e8eaf3; }
    .item.activa { border-color: #6366f1; }
    .item .abrir { flex: 1; text-align: left; padding: 9px 11px; border: none; background: none; cursor: pointer; font: inherit; }
    .item .abrir span { display: block; font-size: 13px; color: #111827; } .item .abrir small { font-size: 11px; color: #9ca3af; }
    .item .borrar { display: grid; place-items: center; width: 30px; height: 30px; margin-right: 6px; border: none; border-radius: 8px; background: none; cursor: pointer; color: #9ca3af; }
    .item .borrar:hover { color: #dc2626; background: #fef2f2; }
    .vacio { font-size: 13px; color: #9ca3af; }
    @media (max-width: 480px) { :host { right: 10px; bottom: 10px; } .chat { width: calc(100vw - 20px); } }
  `]
})
export class AptiaDocChat implements OnInit {
  @Input() modo: 'panel' | 'publico' = 'panel';
  @ViewChild('lista') lista?: ElementRef<HTMLDivElement>;

  abierto = false;
  verHistorial = false;
  enviando = false;
  noDisponible = false;
  error = '';
  texto = '';
  tipo: 'ASISTENTE' | 'PRACTICA' = 'ASISTENTE';
  idConversacion: number | null = null;
  mensajes: MensajeChat[] = [];
  conversaciones: ConversacionIa[] = [];

  constructor(private servicio: AptiaDocService) {}

  ngOnInit(): void {}

  abrir(): void {
    this.abierto = true;
    if (this.modo === 'panel') {
      this.servicio.estado().subscribe({
        next: e => { this.noDisponible = !e.disponible; if (this.noDisponible) this.error = e.configurado ? 'AptiaDoc AI está desactivado en tu academia.' : 'AptiaDoc AI aún no está configurado.'; },
        error: () => {}
      });
      this.listar();
    }
  }

  listar(): void { this.servicio.conversaciones().subscribe({ next: c => this.conversaciones = c, error: () => {} }); }

  nueva(): void { this.idConversacion = null; this.mensajes = []; this.verHistorial = false; this.error = this.noDisponible ? this.error : ''; }

  cargar(c: ConversacionIa): void {
    this.servicio.conversacion(c.idConversacion).subscribe({
      next: d => { this.idConversacion = d.idConversacion; this.tipo = d.tipo; this.mensajes = d.mensajes; this.verHistorial = false; this.bajar(); },
      error: e => this.error = mensajeDeError(e, 'No se pudo abrir la conversación.')
    });
  }

  eliminar(c: ConversacionIa): void {
    this.servicio.eliminarConversacion(c.idConversacion).subscribe({
      next: () => { if (c.idConversacion === this.idConversacion) this.nueva(); this.verHistorial = true; this.listar(); },
      error: e => this.error = mensajeDeError(e, 'No se pudo eliminar la conversación.')
    });
  }

  sugerencias(): string[] {
    if (this.modo === 'publico') return ['¿Qué funciones tiene la plataforma?', '¿Qué planes ofrecen y cuánto cuestan?', '¿Cómo registro mi academia?'];
    if (this.tipo === 'PRACTICA') return ['Quiero practicar inglés de nivel A2', 'Corrige esta frase: "She don\'t like coffee"'];
    const rol = localStorage.getItem('rol');
    if (rol === 'ESTUDIANTE') return ['¿Cómo voy en mis cursos?', '¿Qué tareas tengo pendientes?', '¿Qué necesito para aprobar?'];
    if (rol === 'PROFESOR') return ['¿Qué estudiantes están en riesgo?', 'Propón una actividad de speaking para B1'];
    return ['Resume el estado de la academia', '¿Cómo registro un pago?'];
  }

  alPulsarEnter(evento: Event): void {
    const e = evento as KeyboardEvent;
    if (!e.shiftKey) { e.preventDefault(); this.enviar(); }
  }

  enviar(): void {
    const texto = this.texto.trim();
    if (!texto || this.enviando || this.noDisponible) return;
    this.texto = '';
    this.error = '';
    this.mensajes = [...this.mensajes, { emisor: 'USUARIO', contenido: texto }];
    this.enviando = true;
    this.bajar();

    if (this.modo === 'publico') {
      const historial = this.mensajes.slice(-8).map(m => ({ rol: m.emisor === 'USUARIO' ? 'user' as const : 'assistant' as const, contenido: m.contenido }));
      this.servicio.chatPublico(historial).subscribe({
        next: r => { this.enviando = false; this.mensajes = [...this.mensajes, { emisor: 'ASISTENTE', contenido: r.respuesta }]; this.bajar(); },
        error: e => this.fallo(e)
      });
      return;
    }
    this.servicio.enviar(texto, this.idConversacion, this.tipo).subscribe({
      next: r => {
        this.enviando = false;
        this.idConversacion = r.idConversacion;
        this.mensajes = [...this.mensajes, { emisor: 'ASISTENTE', contenido: r.respuesta }];
        this.listar();
        this.bajar();
      },
      error: e => this.fallo(e)
    });
  }

  private fallo(e: unknown): void {
    this.enviando = false;
    this.error = mensajeDeError(e, 'AptiaDoc AI no pudo responder. Intenta de nuevo en unos minutos.');
    this.bajar();
  }

  private bajar(): void {
    setTimeout(() => { const l = this.lista?.nativeElement; if (l) l.scrollTop = l.scrollHeight; }, 30);
  }

  /** Markdown básico y seguro: se escapa el HTML y luego se aplican negritas, cursivas, código y listas. */
  formato(texto: string): string {
    const esc = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    const enLinea = (s: string) => esc(s)
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/(^|[^*])\*(?!\s)(.+?)\*(?!\*)/g, '$1<em>$2</em>')
      .replace(/`([^`]+)`/g, '<code>$1</code>');
    const lineas = texto.replace(/\r/g, '').split('\n');
    let html = '';
    let lista: 'ul' | 'ol' | null = null;
    for (const linea of lineas) {
      const vineta = /^\s*[-*•]\s+(.*)$/.exec(linea);
      const numero = /^\s*\d+[.)]\s+(.*)$/.exec(linea);
      const tipo = vineta ? 'ul' : numero ? 'ol' : null;
      if (lista && tipo !== lista) { html += `</${lista}>`; lista = null; }
      if (tipo) {
        if (!lista) { html += `<${tipo}>`; lista = tipo; }
        html += `<li>${enLinea((vineta ?? numero)![1])}</li>`;
      } else if (linea.trim()) {
        html += `<p>${enLinea(linea.replace(/^#+\s*/, ''))}</p>`;
      }
    }
    if (lista) html += `</${lista}>`;
    return html;
  }
}
