package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Auditoria;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.AuditoriaRepository;
import com.academia.academiaidiomas.service.AcademiaContextService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaRepository auditoriaRepository;
    private final AcademiaContextService academiaContextService;

    public AuditoriaController(
            AuditoriaRepository auditoriaRepository,
            AcademiaContextService academiaContextService) {

        this.auditoriaRepository = auditoriaRepository;
        this.academiaContextService = academiaContextService;
    }

    // Respuesta sin datos sensibles del usuario (nunca se expone la clave).
    public record AuditoriaResponse(
            Long idAuditoria,
            String usuario,
            String correo,
            String accion,
            String modulo,
            String descripcion,
            LocalDateTime fechaHora,
            String direccionIP
    ) {
        static AuditoriaResponse desde(Auditoria a) {
            Usuario u = a.getUsuario();
            return new AuditoriaResponse(
                    a.getIdAuditoria(),
                    u == null ? "Sistema" : (u.getNombre() + " " + u.getApellido()).trim(),
                    u == null ? null : u.getCorreo(),
                    a.getAccion(),
                    a.getModulo(),
                    a.getDescripcion(),
                    a.getFechaHora(),
                    a.getDireccionIP()
            );
        }
    }

    // Solo el administrador consulta la auditoría de su academia.
    private Integer academiaDelAdministrador() {
        var contexto = academiaContextService.obtenerContextoActual();

        if (!contexto.roles().contains("ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el administrador puede consultar la auditoría"
            );
        }

        return contexto.academia().getIdAcademia();
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AuditoriaResponse> listarAuditorias() {

        Integer idAcademia = academiaDelAdministrador();

        return auditoriaRepository
                .findByUsuario_Academia_IdAcademiaOrderByFechaHoraDesc(idAcademia)
                .stream()
                .map(AuditoriaResponse::desde)
                .toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public AuditoriaResponse buscarPorId(@PathVariable Long id) {

        Integer idAcademia = academiaDelAdministrador();

        Auditoria auditoria = auditoriaRepository.findById(id)
                .filter(a -> a.getUsuario() != null
                        && a.getUsuario().getAcademia() != null
                        && idAcademia.equals(
                        a.getUsuario().getAcademia().getIdAcademia()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registro de auditoría no encontrado"
                ));

        return AuditoriaResponse.desde(auditoria);
    }
}
