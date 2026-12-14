
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.model.UsuarioRol;
import com.academia.academiaidiomas.repository.AcademiaRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import com.academia.academiaidiomas.repository.UsuarioRolRepository;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class AcademiaContextService {

    private static final String HEADER_ACADEMIA = "X-Academia-Id";

    private final UsuarioRepository usuarioRepository;
    private final AcademiaRepository academiaRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final EntityManager entityManager;

    /**
     * Rutas que siguen disponibles aunque la suscripción esté vencida,
     * para que el administrador pueda renovar el plan.
     */
    private static final List<String> RUTAS_SIN_SUSCRIPCION = List.of(
            "/api/suscripcion",
            "/api/auth"
    );

    public AcademiaContextService(
            UsuarioRepository usuarioRepository,
            AcademiaRepository academiaRepository,
            UsuarioRolRepository usuarioRolRepository,
            EntityManager entityManager) {

        this.usuarioRepository = usuarioRepository;
        this.academiaRepository = academiaRepository;
        this.usuarioRolRepository = usuarioRolRepository;
        this.entityManager = entityManager;
    }

    public ContextoAcademia obtenerContextoActual() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // 1. Validar autenticación
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado"
            );
        }

        // 2. Buscar usuario autenticado
        Usuario usuario = usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario no encontrado"
                ));

        // 3. Validar estado del usuario
        if (!Boolean.TRUE.equals(usuario.getEstado())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario está inactivo"
            );
        }

        // 4. Obtener solicitud HTTP
        ServletRequestAttributes attributes =
                (ServletRequestAttributes)
                        RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo obtener la solicitud HTTP"
            );
        }

        HttpServletRequest request = attributes.getRequest();

        // 5. Determinar academia solicitada
        Integer idAcademia = obtenerIdAcademiaSolicitada(
                request,
                usuario
        );

        // 6. Buscar academia
        Academia academia = academiaRepository.findById(idAcademia)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Academia no encontrada"
                ));

        // 7. Validar estado de la academia
        if (!Boolean.TRUE.equals(academia.getEstado())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La academia está inactiva"
            );
        }

        // 8. Obtener roles del usuario dentro de la academia
        Set<String> roles = new LinkedHashSet<>();

        for (UsuarioRol asignacion :
                usuarioRolRepository
                        .findByUsuario_IdUsuarioAndAcademia_IdAcademia(
                                usuario.getIdUsuario(),
                                idAcademia
                        )) {

            if (asignacion.getRol() != null
                    && Boolean.TRUE.equals(
                    asignacion.getRol().getEstado())) {

                roles.add(asignacion.getRol().getNombre());
            }
        }

        // 9. Compatibilidad con el rol principal del usuario
        if (usuario.getAcademia() != null
                && usuario.getAcademia().getIdAcademia().equals(idAcademia)
                && usuario.getRol() != null
                && Boolean.TRUE.equals(usuario.getRol().getEstado())) {

            roles.add(usuario.getRol().getNombre());
        }

        // 10. Validar pertenencia a la academia
        if (roles.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene permisos en esta academia"
            );
        }

        // 11. Validar la vigencia de la suscripción (modelo SaaS)
        validarSuscripcionVigente(request, idAcademia, roles);

        return new ContextoAcademia(
                usuario,
                academia,
                Set.copyOf(roles)
        );
    }

    /**
     * Bloquea el uso de la plataforma cuando la suscripción de la academia
     * (período de prueba o plan) ha vencido.
     * No se bloquea: al rol PLATAFORMA, a las academias sin suscripción
     * registrada ni las rutas de suscripción, para poder renovar el plan.
     */
    private void validarSuscripcionVigente(
            HttpServletRequest request,
            Integer idAcademia,
            Set<String> roles) {

        boolean esPlataforma = roles.stream()
                .anyMatch(rol -> rol.equalsIgnoreCase("PLATAFORMA"));
        if (esPlataforma) {
            return;
        }

        String ruta = request.getRequestURI();
        if (ruta != null && RUTAS_SIN_SUSCRIPCION.stream().anyMatch(ruta::startsWith)) {
            return;
        }

        List<LocalDate> fechasFin = entityManager.createQuery(
                        "select s.fechaFin from Suscripcion s "
                                + "where s.academia.idAcademia = :a and s.estado <> 'CANCELADA' "
                                + "order by s.fechaRegistro desc", LocalDate.class)
                .setParameter("a", idAcademia)
                .setMaxResults(1)
                .getResultList();

        if (fechasFin.isEmpty() || fechasFin.get(0) == null) {
            return;
        }

        if (fechasFin.get(0).isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.PAYMENT_REQUIRED,
                    "La suscripción de la academia ha vencido. "
                            + "Renueva el plan en Plan y suscripción para continuar."
            );
        }
    }

    private Integer obtenerIdAcademiaSolicitada(
            HttpServletRequest request,
            Usuario usuario) {

        String valorHeader = request.getHeader(HEADER_ACADEMIA);

        // Si no se envía encabezado, utilizar la academia principal
        if (valorHeader == null || valorHeader.isBlank()) {

            if (usuario.getAcademia() == null) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El usuario no tiene una academia principal"
                );
            }

            return usuario.getAcademia().getIdAcademia();
        }

        // Validar identificador recibido
        try {

            return Integer.valueOf(valorHeader.trim());

        } catch (NumberFormatException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador de academia no es válido"
            );
        }
    }

    public record ContextoAcademia(
            Usuario usuario,
            Academia academia,
            Set<String> roles
    ) {
    }
}

