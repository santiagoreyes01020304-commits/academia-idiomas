import { Directive, ElementRef, Input, OnChanges, OnDestroy } from '@angular/core';

// Anima una cifra desde su valor anterior hasta el nuevo (efecto "contador").
@Directive({
  selector: '[appContador]',
  standalone: true
})
export class Contador implements OnChanges, OnDestroy {
  @Input() appContador: number | string | null | undefined = 0;
  @Input() decimales = 0;
  @Input() prefijo = '';
  @Input() sufijo = '';
  @Input() duracion = 900;

  private actual = 0;
  private cuadro = 0;

  constructor(private elemento: ElementRef<HTMLElement>) {}

  ngOnChanges(): void {
    const destino = Number(this.appContador);

    if (this.appContador === null || this.appContador === undefined || this.appContador === '' || isNaN(destino)) {
      this.pintar(null);
      return;
    }

    cancelAnimationFrame(this.cuadro);
    const inicio = this.actual;
    const comienzo = performance.now();

    const paso = (ahora: number) => {
      const avance = Math.min((ahora - comienzo) / this.duracion, 1);
      const suave = 1 - Math.pow(1 - avance, 3);
      this.actual = inicio + (destino - inicio) * suave;
      this.pintar(this.actual);

      if (avance < 1) {
        this.cuadro = requestAnimationFrame(paso);
      } else {
        this.actual = destino;
      }
    };

    this.cuadro = requestAnimationFrame(paso);
  }

  ngOnDestroy(): void {
    cancelAnimationFrame(this.cuadro);
  }

  private pintar(valor: number | null): void {
    if (valor === null) {
      this.elemento.nativeElement.textContent = this.appContador === null || this.appContador === undefined ? '…' : String(this.appContador);
      return;
    }

    const texto = valor.toLocaleString('es-DO', {
      minimumFractionDigits: this.decimales,
      maximumFractionDigits: this.decimales
    });

    this.elemento.nativeElement.textContent = `${this.prefijo}${texto}${this.sufijo}`;
  }
}
