
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.Rol;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.AcademiaRepository;
import com.academia.academiaidiomas.repository.RolRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final AcademiaRepository academiaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            AcademiaRepository academiaRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.academiaRepository = academiaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private Usuario obtenerAdministradorAutenticado() {
        return obtenerUsuarioConRol(false);
    }

    /** ADMIN o SECRETARIA (la secretaría solo consulta y registra estudiantes). */
    private Usuario obtenerGestorAutenticado() {
        return obtenerUsuarioConRol(true);
    }

    private static boolean esRol(Usuario usuario, String rol) {
        return usuario.getRol() != null && rol.equalsIgnoreCase(usuario.getRol().getNombre());
    }

    private Usuario obtenerUsuarioConRol(boolean permitirSecretaria) {

        Authentication autenticacion =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacion == null ||
                !autenticacion.isAuthenticated() ||
                autenticacion.getName().equals("anonymousUser")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No hay un usuario autenticado");
        }

        Usuario administrador = usuarioRepository
                .findByCorreo(autenticacion.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Administrador no encontrado"));

        if (!esRol(administrador, "ADMIN")
                && !(permitirSecretaria && esRol(administrador, "SECRETARIA"))) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos de administrador");
        }

        if (administrador.getAcademia() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El administrador no tiene una academia asignada");
        }

        return administrador;
    }

    private Usuario buscarUsuarioDeAcademia(
            Integer id,
            Integer idAcademia) {

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));

        if (usuario.getAcademia() == null ||
                !idAcademia.equals(
                        usuario.getAcademia().getIdAcademia())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado en esta academia");
        }

        return usuario;
    }

    public List<Usuario> listarUsuarios() {

        Usuario administrador = obtenerGestorAutenticado();

        return usuarioRepository.findByAcademia_IdAcademia(
                administrador.getAcademia().getIdAcademia());
    }

    public Usuario buscarUsuario(Integer id) {

        Usuario administrador = obtenerGestorAutenticado();

        return buscarUsuarioDeAcademia(
                id,
                administrador.getAcademia().getIdAcademia());
    }

    public Usuario guardarUsuario(Usuario usuario) {

        Usuario administrador = obtenerGestorAutenticado();

        if (usuario.getCorreo() == null ||
                usuario.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo es obligatorio");
        }

        if (usuarioRepository.existsByCorreo(usuario.getCorreo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }

        if (usuario.getClave() == null ||
                usuario.getClave().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña es obligatoria");
        }

        if (usuario.getRol() == null ||
                usuario.getRol().getIdRol() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe seleccionar un rol");
        }

        Rol rol = rolRepository.findById(
                usuario.getRol().getIdRol()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El rol seleccionado no existe"));

        if ("PLATAFORMA".equalsIgnoreCase(rol.getNombre())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol PLATAFORMA no se puede asignar desde la aplicación");
        }

        // La secretaría solo puede registrar cuentas de estudiantes.
        if (esRol(administrador, "SECRETARIA") && !"ESTUDIANTE".equalsIgnoreCase(rol.getNombre())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La secretaría solo puede registrar cuentas de estudiantes");
        }

        usuario.setRol(rol);

        // La academia procede del administrador autenticado.
        // No se utiliza el IdAcademia enviado por Angular.
        usuario.setAcademia(administrador.getAcademia());

        usuario.setClave(
                passwordEncoder.encode(usuario.getClave()));

        if (usuario.getEstado() == null) {
            usuario.setEstado(true);
        }

        if (usuario.getFechaRegistro() == null) {
            usuario.setFechaRegistro(LocalDateTime.now());
        }

        return usuarioRepository.save(usuario);
    }

    public Usuario actualizarUsuario(Integer id, Usuario usuario) {

        Usuario administrador = obtenerAdministradorAutenticado();

        Integer idAcademia =
                administrador.getAcademia().getIdAcademia();

        Usuario existente = buscarUsuarioDeAcademia(id, idAcademia);

        if (usuario.getCorreo() == null ||
                usuario.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo es obligatorio");
        }

        if (!existente.getCorreo().equalsIgnoreCase(usuario.getCorreo())
                && usuarioRepository.existsByCorreo(usuario.getCorreo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado");
        }

        existente.setNombre(usuario.getNombre());
        existente.setApellido(usuario.getApellido());
        existente.setCorreo(usuario.getCorreo());

        if (usuario.getEstado() != null) {
            existente.setEstado(usuario.getEstado());
        }

        if (usuario.getRol() != null &&
                usuario.getRol().getIdRol() != null) {

            Rol rol = rolRepository.findById(
                    usuario.getRol().getIdRol()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol seleccionado no existe"));

            if ("PLATAFORMA".equalsIgnoreCase(rol.getNombre())) {
                throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "El rol PLATAFORMA no se puede asignar desde la aplicación");
            }

            existente.setRol(rol);
        }

        if (usuario.getClave() != null &&
                !usuario.getClave().isBlank()) {

            existente.setClave(
                    passwordEncoder.encode(usuario.getClave()));
        }

        // No permitimos cambiar la academia del usuario.
        return usuarioRepository.save(existente);
    }

    public void eliminarUsuario(Integer id) {

        Usuario administrador = obtenerAdministradorAutenticado();

        Usuario usuario = buscarUsuarioDeAcademia(
                id,
                administrador.getAcademia().getIdAcademia());

        if (usuario.getIdUsuario().equals(administrador.getIdUsuario())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes desactivar tu propia cuenta");
        }

        usuario.setEstado(false);

        usuarioRepository.save(usuario);
    }
}
