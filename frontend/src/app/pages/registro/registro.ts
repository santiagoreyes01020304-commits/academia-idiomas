import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Icono } from '../../shared/icono';
import { Plan, RegistroAcademia, ResultadoRegistro, SaasService } from '../../services/saas.service';
import { AuthService } from '../../services/auth.service';
import { mensajeDeError } from '../../services/academico.service';

/** Registro guiado de una academia: institución, propietario, plan y activación. */
@Component({
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-registro',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, Icono],
  templateUrl: './registro.html',
  styleUrl: './registro.scss'
})
export class Registro implements OnInit {
  readonly pasos = ['Institución', 'Propietario', 'Plan', 'Pago y activación'];
  readonly paises = ['República Dominicana', 'Puerto Rico', 'México', 'Colombia', 'Venezuela', 'Perú', 'Chile', 'Argentina', 'España', 'Estados Unidos', 'Otro'];
  readonly metodos = [
    { valor: 'TARJETA', etiqueta: 'Tarjeta de crédito o débito', icono: 'tarjeta' },
    { valor: 'TRANSFERENCIA', etiqueta: 'Transferencia bancaria', icono: 'tendencia' },
    { valor: 'PAYPAL', etiqueta: 'PayPal', icono: 'dinero' }
  ];

  paso = 0;
  planes: Plan[] = [];
  error = '';
  enviando = false;
  verClave = false;
  confirmarClave = '';
  resultado: ResultadoRegistro | null = null;
  entrando = false;

  datos: RegistroAcademia = {
    institucion: { nombreAcademia: '', correo: '', telefono: '', pais: 'República Dominicana', ciudad: '', rnc: '' },
    propietario: { nombre: '', apellido: '', correo: '', clave: '' },
    idPlan: null,
    pago: { metodo: 'TARJETA' },
    aceptaTerminos: false
  };

  constructor(private saas: SaasService, private auth: AuthService, private router: Router, private ruta: ActivatedRoute) {}

  ngOnInit(): void {
    const planUrl = Number(this.ruta.snapshot.queryParamMap.get('plan')) || null;
    this.saas.planes().subscribe({
      next: p => {
        this.planes = p;
        this.datos.idPlan = planUrl && p.some(x => x.idPlan === planUrl) ? planUrl : (p.find(x => x.destacado) ?? p[0])?.idPlan ?? null;
      },
      error: e => this.error = mensajeDeError(e, 'No se pudieron cargar los planes.')
    });
  }

  get planElegido(): Plan | undefined { return this.planes.find(p => p.idPlan === this.datos.idPlan); }

  get fuerzaClave(): { nivel: number; texto: string } {
    const c = this.datos.propietario.clave;
    let n = 0;
    if (c.length >= 8) n++;
    if (/[A-Za-z]/.test(c) && /\d/.test(c)) n++;
    if (/[A-Z]/.test(c) && /[a-z]/.test(c)) n++;
    if (/[^A-Za-z0-9]/.test(c) || c.length >= 12) n++;
    return { nivel: n, texto: ['Muy débil', 'Débil', 'Aceptable', 'Buena', 'Fuerte'][n] };
  }

  get finPrueba(): Date { const d = new Date(); d.setDate(d.getDate() + 14); return d; }

  private correoValido(c: string): boolean { return /^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(c.trim()); }

  private validar(paso: number): string {
    const i = this.datos.institucion, p = this.datos.propietario;
    if (paso === 0) {
      if (!i.nombreAcademia.trim()) return 'Escribe el nombre de la academia.';
      if (!this.correoValido(i.correo)) return 'Escribe un correo institucional válido.';
      if (!i.pais) return 'Selecciona el país.';
    }
    if (paso === 1) {
      if (!p.nombre.trim() || !p.apellido.trim()) return 'Escribe tu nombre y apellido.';
      if (!this.correoValido(p.correo)) return 'Escribe un correo de acceso válido.';
      if (p.clave.length < 8 || !/[A-Za-z]/.test(p.clave) || !/\d/.test(p.clave)) return 'La contraseña debe tener al menos 8 caracteres y combinar letras y números.';
      if (p.clave !== this.confirmarClave) return 'Las contraseñas no coinciden.';
    }
    if (paso === 2 && !this.datos.idPlan) return 'Selecciona un plan.';
    if (paso === 3) {
      if (!this.datos.pago.metodo) return 'Selecciona un método de pago.';
      if (!this.datos.aceptaTerminos) return 'Debes aceptar los términos del servicio.';
    }
    return '';
  }

  siguiente(): void {
    this.error = this.validar(this.paso);
    if (!this.error && this.paso < 3) this.paso++;
  }

  anterior(): void { this.error = ''; if (this.paso > 0) this.paso--; }

  irA(i: number): void {
    if (i < this.paso) { this.error = ''; this.paso = i; }
  }

  registrar(): void {
    for (let i = 0; i <= 3; i++) {
      const e = this.validar(i);
      if (e) { this.paso = i; this.error = e; return; }
    }
    this.enviando = true;
    this.error = '';
    this.saas.registrar(this.datos).subscribe({
      next: r => { this.enviando = false; this.resultado = r; },
      error: e => { this.enviando = false; this.error = mensajeDeError(e, 'No se pudo registrar la academia.'); }
    });
  }

  entrar(): void {
    this.entrando = true;
    this.auth.login({ correo: this.datos.propietario.correo.trim(), clave: this.datos.propietario.clave }).subscribe({
      next: () => { this.datos.propietario.clave = ''; this.confirmarClave = ''; this.router.navigate(['/dashboard']); },
      error: () => { this.entrando = false; this.router.navigate(['/login']); }
    });
  }
}
