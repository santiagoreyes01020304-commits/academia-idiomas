
import { Component, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {

  email = '';
  password = '';
  showPassword = false;
  message = '';
  loading = false;

  constructor(
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  onSubmit(): void {

    this.message = '';

    if (!this.email.trim() || !this.password.trim()) {
      this.message = 'Completa tu correo electrónico y contraseña.';
      return;
    }

    this.loading = true;
    this.cdr.detectChanges();

    this.authService.login({
      correo: this.email.trim(),
      clave: this.password
    }).subscribe({

      next: (respuesta) => {

        this.loading = false;
        this.cdr.detectChanges();

        // El estudiante entra a su portal; los demás roles, al panel.
        const rol = (respuesta.rol || '').toUpperCase();
        this.router.navigate([rol === 'ESTUDIANTE' ? '/portal' : '/dashboard']);
      },

      error: (error) => {

        this.message =
          error.error?.message ||
          error.error?.error ||
          (typeof error.error === 'string' ? error.error : '') ||
          'No fue posible iniciar sesión. Verifica tus datos y la conexión.';

        this.loading = false;
        this.cdr.detectChanges();
      }

    });
  }
}
