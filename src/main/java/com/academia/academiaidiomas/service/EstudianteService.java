
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.Estudiante;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.EstudianteRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolService usuarioRolService;

    public EstudianteService(
            EstudianteRepository estudianteRepository,
            UsuarioRepository usuarioRepository,
            UsuarioRolService usuarioRolService) {

        this.estudianteRepository = estudianteRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioRolService = usuarioRolService;
    }

    private Usuario obtenerAdministradorAutenticado() {

        Authentication autenticacion =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debe iniciar sesión");
        }

        boolean esAdministrador = autenticacion.getAuthorities()
                .stream()
                .anyMatch(autoridad ->
                        "ROLE_ADMIN".equals(autoridad.getAuthority()));

        if (!esAdministrador) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para gestionar estudiantes");
        }

        Usuario administrador = usuarioRepository
                .findByCorreo(autenticacion.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario no encontrado"));

        if (administrador.getAcademia() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El administrador no tiene una academia asignada");
        }

        return administrador;
    }

    public List<Estudiante> listarEstudiantes() {

        Usuario administrador = obtenerAdministradorAutenticado();

        return estudianteRepository.listarPorAcademia(
                administrador.getAcademia().getIdAcademia());
    }

    public Estudiante buscarEstudiante(Integer id) {

        Usuario administrador = obtenerAdministradorAutenticado();

        return estudianteRepository.buscarPorIdYAcademia(
                        id,
                        administrador.getAcademia().getIdAcademia())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estudiante no encontrado"));
    }

    public Estudiante guardarEstudiante(Estudiante estudiante) {

        Usuario administrador = obtenerAdministradorAutenticado();

        if (estudiante.getIdUsuario() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el usuario del estudiante");
        }

        Usuario usuario = usuarioRepository.findById(
                        estudiante.getIdUsuario())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));

        Academia academia = administrador.getAcademia();

        if (usuario.getAcademia() == null
                || !academia.getIdAcademia().equals(
                usuario.getAcademia().getIdAcademia())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no pertenece a su academia");
        }

        if (estudianteRepository.existsByIdUsuario(
                estudiante.getIdUsuario())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este usuario ya tiene un registro de estudiante");
        }

        estudiante.setIdEstudiante(null);

        Estudiante estudianteGuardado =
                estudianteRepository.save(estudiante);

        // Asignar ESTUDIANTE sin eliminar los demás roles.
        usuarioRolService.asignarRol(
                usuario,
                academia.getIdAcademia(),
                "ESTUDIANTE",
                administrador
        );

        return estudianteGuardado;
    }

    public Estudiante actualizarEstudiante(
            Integer id,
            Estudiante datos) {

        Estudiante existente = buscarEstudiante(id);

        if (datos.getIdUsuario() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el usuario del estudiante");
        }

        Usuario usuario = usuarioRepository.findById(
                        datos.getIdUsuario())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));

        Usuario administrador = obtenerAdministradorAutenticado();
        Academia academia = administrador.getAcademia();

        if (usuario.getAcademia() == null
                || !academia.getIdAcademia().equals(
                usuario.getAcademia().getIdAcademia())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no pertenece a su academia");
        }

        var otroEstudiante =
                estudianteRepository.findByIdUsuario(
                        datos.getIdUsuario());

        if (otroEstudiante.isPresent()
                && !otroEstudiante.get().getIdEstudiante().equals(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este usuario ya está registrado como estudiante");
        }

        existente.setIdUsuario(datos.getIdUsuario());
        existente.setFechaNacimiento(datos.getFechaNacimiento());
        existente.setTelefono(datos.getTelefono());
        existente.setDireccion(datos.getDireccion());

        return estudianteRepository.save(existente);
    }

    public void eliminarEstudiante(Integer id) {

        Estudiante estudiante = buscarEstudiante(id);

        try {
            estudianteRepository.delete(estudiante);
            estudianteRepository.flush();

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar este estudiante porque tiene matrículas, pagos, asistencias o calificaciones relacionadas");
        }
    }
}
