
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.repository.AcademiaRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AcademiaService {

    private final AcademiaRepository academiaRepository;
    private final AcademiaContextService academiaContextService;
    private final AuditoriaService auditoriaService;

    public AcademiaService(AcademiaRepository academiaRepository,
                           AcademiaContextService academiaContextService,
                           AuditoriaService auditoriaService) {
        this.academiaRepository = academiaRepository;
        this.academiaContextService = academiaContextService;
        this.auditoriaService = auditoriaService;
    }

    /*
     * Reglas de acceso:
     *  - PLATAFORMA (propietarios de AcademiaIdiomas): consulta, registra, modifica,
     *    activa y desactiva cualquier academia.
     *  - ADMIN de una academia: solo consulta y modifica los datos de SU academia.
     *    No puede ver otras academias, registrar academias nuevas (eso se hace
     *    desde el registro público) ni activar o desactivar ninguna academia.
     */
    private AcademiaContextService.ContextoAcademia contexto() {
        return academiaContextService.obtenerContextoActual();
    }

    private static boolean esPlataforma(AcademiaContextService.ContextoAcademia ctx) {
        return ctx.roles().stream().anyMatch(r -> r.equalsIgnoreCase("PLATAFORMA"));
    }

    private void exigirPlataforma(AcademiaContextService.ContextoAcademia ctx, String accion) {
        if (!esPlataforma(ctx)) {
            auditar(ctx, "ACCESO_DENEGADO", "Intento de " + accion + " sin el rol PLATAFORMA");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo la administración de la plataforma puede " + accion);
        }
    }

    private void auditar(AcademiaContextService.ContextoAcademia ctx, String accion, String descripcion) {
        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a) {
            ip = a.getRequest().getRemoteAddr();
        }
        auditoriaService.registrar(ctx.usuario(), accion, "ACADEMIAS", descripcion, ip);
    }

    /** La academia indicada, si el usuario puede verla; si no, 404 (no revela que existe). */
    private Academia academiaPermitida(AcademiaContextService.ContextoAcademia ctx, Integer id) {
        if (!esPlataforma(ctx) && !ctx.academia().getIdAcademia().equals(id)) {
            auditar(ctx, "ACCESO_DENEGADO", "Intento de acceder a la academia " + id + " desde otra academia");
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Academia no encontrada");
        }
        return academiaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Academia no encontrada"));
    }

    public List<Academia> listarTodas() {
        var ctx = contexto();
        if (esPlataforma(ctx)) return academiaRepository.findAll();
        return academiaRepository.findById(ctx.academia().getIdAcademia()).map(List::of).orElse(List.of());
    }

    public Optional<Academia> buscarPorId(Integer id) {
        return Optional.of(academiaPermitida(contexto(), id));
    }

    public Academia guardar(Academia academia) {
        var ctx = contexto();
        exigirPlataforma(ctx, "registrar academias");

        if (academia.getNombreAcademia() == null ||
                academia.getNombreAcademia().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la academia es obligatorio."
            );
        }

        if (academia.getCorreo() == null ||
                academia.getCorreo().isBlank()) {
            throw new IllegalArgumentException(
                    "El correo de la academia es obligatorio."
            );
        }

        if (academia.getEstado() == null) {
            academia.setEstado(true);
        }

        if (academia.getFechaRegistro() == null) {
            academia.setFechaRegistro(LocalDateTime.now());
        }

        return academiaRepository.save(academia);
    }

    public Academia actualizar(Integer id, Academia datos) {

        var ctx = contexto();
        Academia academia = academiaPermitida(ctx, id);

        if (datos.getNombreAcademia() == null ||
                datos.getNombreAcademia().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la academia es obligatorio."
            );
        }

        if (datos.getCorreo() == null ||
                datos.getCorreo().isBlank()) {
            throw new IllegalArgumentException(
                    "El correo de la academia es obligatorio."
            );
        }

        academia.setNombreAcademia(datos.getNombreAcademia());
        academia.setRnc(datos.getRnc());
        academia.setCorreo(datos.getCorreo());
        academia.setTelefono(datos.getTelefono());
        academia.setDireccion(datos.getDireccion());
        academia.setLogoUrl(datos.getLogoUrl());
        auditar(ctx, "ACTUALIZAR", "Datos de la academia «" + academia.getNombreAcademia() + "» actualizados");

        return academiaRepository.save(academia);
    }

    public Academia cambiarEstado(Integer id, Boolean estado) {

        var ctx = contexto();
        exigirPlataforma(ctx, "activar o desactivar academias");
        Academia academia = academiaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Academia no encontrada"));

        if (academia.getIdAcademia().equals(ctx.academia().getIdAcademia()) && Boolean.FALSE.equals(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes desactivar la academia desde la que administras la plataforma");
        }

        if (estado == null) {
            throw new IllegalArgumentException(
                    "Debes indicar el estado de la academia."
            );
        }

        academia.setEstado(estado);
        auditar(ctx, "ACTUALIZAR", "Academia «" + academia.getNombreAcademia() + "» " + (estado ? "activada" : "desactivada"));

        return academiaRepository.save(academia);
    }
}

