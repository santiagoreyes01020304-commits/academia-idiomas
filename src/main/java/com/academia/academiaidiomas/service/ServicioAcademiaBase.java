package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Usuario;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Set;

/**
 * Utilidades comunes de los servicios que trabajan dentro de la academia
 * del usuario autenticado: contexto, control de roles, auditoría y errores.
 */
public abstract class ServicioAcademiaBase {

    protected final AcademiaContextService academiaContextService;
    protected final AuditoriaService auditoriaService;
    protected final EntityManager em;

    protected ServicioAcademiaBase(AcademiaContextService academiaContextService,
                                   AuditoriaService auditoriaService,
                                   EntityManager em) {
        this.academiaContextService = academiaContextService;
        this.auditoriaService = auditoriaService;
        this.em = em;
    }

    protected abstract String modulo();

    protected AcademiaContextService.ContextoAcademia contexto() {
        return academiaContextService.obtenerContextoActual();
    }

    protected static boolean tieneRol(AcademiaContextService.ContextoAcademia ctx, String... roles) {
        Set<String> propios = ctx.roles();
        return Arrays.stream(roles).anyMatch(r -> propios.stream().anyMatch(p -> p.equalsIgnoreCase(r)));
    }

    protected AcademiaContextService.ContextoAcademia contextoConRol(String... roles) {
        AcademiaContextService.ContextoAcademia ctx = contexto();
        if (!tieneRol(ctx, roles)) {
            throw error(HttpStatus.FORBIDDEN, "No tienes permisos para esta operación");
        }
        return ctx;
    }

    protected void auditar(Usuario usuario, String accion, String descripcion) {
        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            ip = atributos.getRequest().getRemoteAddr();
        }
        auditoriaService.registrar(usuario, accion, modulo(), descripcion, ip);
    }

    protected static String nombreCompleto(Usuario u) {
        if (u == null) return "";
        String nombre = ((u.getNombre() == null ? "" : u.getNombre()) + " "
                + (u.getApellido() == null ? "" : u.getApellido())).trim();
        return nombre.isEmpty() ? u.getCorreo() : nombre;
    }

    protected static String texto(Object valor) {
        if (valor == null) return null;
        String s = valor.toString().trim();
        return s.isEmpty() ? null : s;
    }

    protected static Integer entero(Object valor) {
        if (valor == null || valor.toString().isBlank()) return null;
        if (valor instanceof Number n) return n.intValue();
        try {
            return Integer.valueOf(valor.toString().trim());
        } catch (NumberFormatException e) {
            throw error(HttpStatus.BAD_REQUEST, "Valor numérico no válido: " + valor);
        }
    }

    protected static Double decimal(Object valor) {
        if (valor == null || valor.toString().isBlank()) return null;
        if (valor instanceof Number n) return n.doubleValue();
        try {
            return Double.valueOf(valor.toString().trim());
        } catch (NumberFormatException e) {
            throw error(HttpStatus.BAD_REQUEST, "Valor numérico no válido: " + valor);
        }
    }

    protected static String requerido(Object valor, String campo, int max) {
        String s = texto(valor);
        if (s == null) throw error(HttpStatus.BAD_REQUEST, "El campo «" + campo + "» es obligatorio");
        if (s.length() > max) throw error(HttpStatus.BAD_REQUEST, "El campo «" + campo + "» admite como máximo " + max + " caracteres");
        return s;
    }

    protected static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}
