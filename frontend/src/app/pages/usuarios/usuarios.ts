
import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { Icono } from '../../shared/icono';
import { Contador } from '../../shared/contador';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  UsuarioService,
  Usuario,
  NuevoUsuario
} from '../../services/usuario.service';

@Component({
  // Angular 22 usa OnPush por defecto; Eager actualiza la vista al recibir datos HTTP.
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule, Icono, Contador],
  templateUrl: './usuarios.html',
  styleUrl: './usuarios.scss'
})
export class Usuarios implements OnInit {

  usuarios: Usuario[] = [];
  cargando = true;
  guardando = false;
  cambiandoEstado = false;
  error = '';
  mensaje = '';
  mostrarFormulario = false;

  nuevoUsuario: NuevoUsuario = {
    nombre: '',
    apellido: '',
    correo: '',
    clave: '',
    estado: true,
    rol: {
      idRol: 3
    }
  };

  constructor(private usuarioService: UsuarioService) {}

  get totalUsuarios(): number {
    return this.usuarios.length;
  }

  get usuariosActivos(): number {
    return this.usuarios.filter(u => u.estado).length;
  }

  get usuariosInactivos(): number {
    return this.usuarios.filter(u => !u.estado).length;
  }

  ngOnInit(): void {
    this.cargarUsuarios();
  }

  cargarUsuarios(): void {
    this.cargando = true;
    this.error = '';

    this.usuarioService.listar().subscribe({
      next: (datos: Usuario[]) => {
        this.usuarios = Array.isArray(datos) ? datos : [];
        this.cargando = false;
      },
      error: (err: any) => {
        console.error('Error al cargar usuarios:', err);
        this.error = 'No fue posible cargar los usuarios.';
        this.usuarios = [];
        this.cargando = false;
      }
    });
  }

  abrirFormulario(): void {
    this.error = '';
    this.mensaje = '';
    this.reiniciarFormulario();
    this.mostrarFormulario = true;
  }

  cerrarFormulario(): void {
    this.mostrarFormulario = false;
    this.reiniciarFormulario();
  }

  reiniciarFormulario(): void {
    this.nuevoUsuario = {
      nombre: '',
      apellido: '',
      correo: '',
      clave: '',
      estado: true,
      rol: {
        idRol: 3
      }
    };
  }

  registrarUsuario(): void {
    this.error = '';
    this.mensaje = '';

    if (
      !this.nuevoUsuario.nombre.trim() ||
      !this.nuevoUsuario.apellido.trim() ||
      !this.nuevoUsuario.correo.trim() ||
      !this.nuevoUsuario.clave.trim()
    ) {
      this.error = 'Completa todos los campos.';
      return;
    }

    this.guardando = true;

    this.usuarioService.guardar(this.nuevoUsuario).subscribe({
      next: () => {
        this.guardando = false;
        this.mostrarFormulario = false;
        this.reiniciarFormulario();
        this.mensaje = 'Usuario registrado correctamente.';
        this.cargarUsuarios();
      },
      error: (err: any) => {
        console.error('Error al registrar usuario:', err);
        this.guardando = false;
        this.error =
          err.error?.message ||
          err.error?.mensaje ||
          'No fue posible registrar el usuario.';
      }
    });
  }

  cambiarEstado(usuario: Usuario): void {
    this.error = '';
    this.mensaje = '';

    const nuevoEstado = !usuario.estado;
    const accion = nuevoEstado ? 'activar' : 'desactivar';

    const confirmar = window.confirm(
      `¿Estás seguro de que deseas ${accion} a ${usuario.nombre} ${usuario.apellido}?`
    );

    if (!confirmar) {
      return;
    }

    this.cambiandoEstado = true;

    this.usuarioService.actualizarEstado(
      usuario.idUsuario,
      nuevoEstado,
      usuario
    ).subscribe({
      next: () => {
        this.cambiandoEstado = false;
        this.mensaje = `Usuario ${nuevoEstado ? 'activado' : 'desactivado'} correctamente.`;
        this.cargarUsuarios();
      },
      error: (err: any) => {
        console.error('Error al cambiar estado del usuario:', err);
        this.cambiandoEstado = false;
        this.error =
          err.error?.message ||
          err.error?.mensaje ||
          'No fue posible cambiar el estado del usuario.';
      }
    });
  }
}
