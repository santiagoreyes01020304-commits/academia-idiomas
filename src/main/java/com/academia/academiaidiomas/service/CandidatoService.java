
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Candidato;
import com.academia.academiaidiomas.model.EvaluacionCandidato;
import com.academia.academiaidiomas.model.Profesor;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.model.UsuarioRol;
import com.academia.academiaidiomas.repository.CandidatoRepository;
import com.academia.academiaidiomas.repository.EvaluacionCandidatoRepository;
import com.academia.academiaidiomas.repository.ProfesorRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CandidatoService {

    private final CandidatoRepository candidatoRepository;
    private final EvaluacionCandidatoRepository evaluacionRepository;
    private final ProfesorRepository profesorRepository;
    private final UsuarioRepository usuarioRepository;
    private final AcademiaContextService academiaContextService;

    public CandidatoService(
            CandidatoRepository candidatoRepository,
            EvaluacionCandidatoRepository evaluacionRepository,
            ProfesorRepository profesorRepository,
            UsuarioRepository usuarioRepository,
            AcademiaContextService academiaContextService) {

        this.candidatoRepository = candidatoRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.profesorRepository = profesorRepository;
        this.usuarioRepository = usuarioRepository;
        this.academiaContextService = academiaContextService;
    }

    // =====================================================
    // LISTAR CANDIDATOS DE LA ACADEMIA ACTUAL
    // =====================================================

    @Transactional(readOnly = true)
    public List<Candidato> listarCandidatos() {

        Integer idAcademia = obtenerIdAcademiaActual();

        return candidatoRepository.findAllByAcademia_IdAcademia(
                idAcademia
        );
    }

    // =====================================================
    // BUSCAR CANDIDATO
    // =====================================================

    @Transactional(readOnly = true)
    public Candidato buscarCandidato(Integer id) {

        Integer idAcademia = obtenerIdAcademiaActual();

        return buscarPorAcademia(id, idAcademia);
    }

    // =====================================================
    // REGISTRAR CANDIDATO
    // =====================================================

    @Transactional
    public Candidato guardarCandidato(Candidato candidato) {

        Integer idAcademia = obtenerIdAcademiaActual();

        if (candidato == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del candidato son obligatorios"
            );
        }

        if (candidato.getIdioma() == null
                || candidato.getIdioma().getIdIdioma() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe seleccionar un idioma"
            );
        }

        validarCorreoDuplicado(
                candidato.getCorreo(),
                idAcademia,
                null
        );

        candidato.setAcademia(
                academiaContextService.obtenerContextoActual().academia()
        );

        candidato.setFechaRegistro(
                candidato.getFechaRegistro() != null
                        ? candidato.getFechaRegistro()
                        : LocalDateTime.now()
        );

        if (candidato.getEstado() == null) {
            candidato.setEstado(true);
        }

        return candidatoRepository.save(candidato);
    }

    // =====================================================
    // ACTUALIZAR CANDIDATO
    // =====================================================

    @Transactional
    public Candidato actualizarCandidato(
            Integer id,
            Candidato candidato) {

        Integer idAcademia = obtenerIdAcademiaActual();

        if (candidato == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del candidato son obligatorios"
            );
        }

        Candidato existente = buscarPorAcademia(id, idAcademia);

        if (candidato.getIdioma() == null
                || candidato.getIdioma().getIdIdioma() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe seleccionar un idioma"
            );
        }

        validarCorreoDuplicado(
                candidato.getCorreo(),
                idAcademia,
                id
        );

        existente.setNombre(candidato.getNombre());
        existente.setApellido(candidato.getApellido());
        existente.setCorreo(candidato.getCorreo());
        existente.setTelefono(candidato.getTelefono());
        existente.setDireccion(candidato.getDireccion());
        existente.setIdioma(candidato.getIdioma());
        existente.setNivelAcademico(candidato.getNivelAcademico());
        existente.setExperienciaDocente(
                candidato.getExperienciaDocente()
        );

        if (candidato.getEstado() != null) {
            existente.setEstado(candidato.getEstado());
        }

        // No se permite cambiar la academia ni la fecha original.
        return candidatoRepository.save(existente);
    }

    // =====================================================
    // ELIMINAR CANDIDATO
    // =====================================================

    @Transactional
    public void eliminarCandidato(Integer id) {

        Integer idAcademia = obtenerIdAcademiaActual();

        Candidato candidato = buscarPorAcademia(id, idAcademia);

        List<EvaluacionCandidato> evaluaciones =
                evaluacionRepository
                        .findByCandidato_IdCandidatoAndCandidato_Academia_IdAcademiaOrderByFechaEvaluacionDescIdEvaluacionDesc(
                                id,
                                idAcademia
                        );

        if (!evaluaciones.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar un candidato que tiene evaluaciones registradas"
            );
        }

        candidatoRepository.delete(candidato);
    }

    // =====================================================
    // CONVERTIR CANDIDATO APTO EN PROFESOR
    // =====================================================

    @Transactional
    public Profesor convertirEnProfesor(Integer idCandidato) {

        AcademiaContextService.ContextoAcademia contexto =
                academiaContextService.obtenerContextoActual();

        Integer idAcademia =
                contexto.academia().getIdAcademia();

        // 1. Buscar candidato dentro de la academia actual.

        Candidato candidato = buscarPorAcademia(
                idCandidato,
                idAcademia
        );

        // 2. Comprobar que tenga una evaluación.

        EvaluacionCandidato evaluacion =
                evaluacionRepository
                        .findFirstByCandidato_IdCandidatoAndCandidato_Academia_IdAcademiaOrderByFechaEvaluacionDescIdEvaluacionDesc(
                                idCandidato,
                                idAcademia
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "El candidato no tiene evaluaciones"
                                )
                        );

        // 3. Verificar el resultado de la evaluación más reciente.

        if (!"APTO".equalsIgnoreCase(
                evaluacion.getResultado())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El candidato no está APTO para convertirse en profesor"
            );
        }

        // 4. Buscar la cuenta existente del candidato.

        if (candidato.getCorreo() == null
                || candidato.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El candidato no tiene un correo registrado"
            );
        }

        Usuario usuario = usuarioRepository
                .findByCorreo(candidato.getCorreo().trim())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "No existe una cuenta de usuario para este candidato. Debe crearse mediante el proceso seguro de usuarios"
                        )
                );

        // 5. Verificar que el usuario esté activo.

        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La cuenta del usuario está inactiva"
            );
        }

        // 6. Verificar pertenencia y rol PROFESOR en la academia.

        if (!tieneRolProfesorEnAcademia(usuario, idAcademia)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene asignado el rol PROFESOR en esta academia"
            );
        }

        // 7. Evitar crear expedientes duplicados.

        Profesor profesorExistente =
                profesorRepository
                        .findByIdUsuarioAndAcademia_IdAcademia(
                                usuario.getIdUsuario(),
                                idAcademia
                        )
                        .orElse(null);

        if (profesorExistente != null) {
            return profesorExistente;
        }

        // 8. Crear un único expediente de profesor.

        Profesor profesor = new Profesor();

        profesor.setIdUsuario(usuario.getIdUsuario());
        profesor.setAcademia(contexto.academia());

        if (candidato.getIdioma() != null) {
            profesor.setEspecialidad(
                    candidato.getIdioma().getNombreIdioma()
            );
        }

        profesor.setTelefono(candidato.getTelefono());
        profesor.setDireccion(candidato.getDireccion());
        profesor.setFechaContratacion(LocalDate.now());
        profesor.setEstado(true);

        // 9. Guardar expediente.

        return profesorRepository.save(profesor);
    }

    // =====================================================
    // MÉTODOS PRIVADOS DE APOYO
    // =====================================================

    private Integer obtenerIdAcademiaActual() {

        return academiaContextService
                .obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    private Candidato buscarPorAcademia(
            Integer idCandidato,
            Integer idAcademia) {

        return candidatoRepository
                .findByIdCandidatoAndAcademia_IdAcademia(
                        idCandidato,
                        idAcademia
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Candidato no encontrado en esta academia"
                        )
                );
    }

    private void validarCorreoDuplicado(
            String correo,
            Integer idAcademia,
            Integer idExcluir) {

        if (correo == null || correo.isBlank()) {
            return;
        }

        boolean existe = candidatoRepository
                .existsByCorreoIgnoreCaseAndAcademia_IdAcademia(
                        correo.trim(),
                        idAcademia
                );

        if (existe) {
            Candidato encontrado = candidatoRepository
                    .findByCorreoIgnoreCaseAndAcademia_IdAcademia(
                            correo.trim(),
                            idAcademia
                    )
                    .orElse(null);

            if (encontrado != null
                    && (idExcluir == null
                    || !encontrado.getIdCandidato().equals(idExcluir))) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya existe un candidato con ese correo en esta academia"
                );
            }
        }
    }

    private boolean tieneRolProfesorEnAcademia(
            Usuario usuario,
            Integer idAcademia) {

        // Comprobar asignaciones específicas de UsuarioRoles.

        if (usuario.getAsignacionesRoles() != null) {

            for (UsuarioRol asignacion :
                    usuario.getAsignacionesRoles()) {

                if (asignacion.getAcademia() != null
                        && asignacion.getAcademia()
                        .getIdAcademia().equals(idAcademia)
                        && asignacion.getRol() != null
                        && Boolean.TRUE.equals(
                        asignacion.getRol().getEstado())
                        && "PROFESOR".equalsIgnoreCase(
                        asignacion.getRol().getNombre())) {

                    return true;
                }
            }
        }

        // Compatibilidad con el rol antiguo de Usuario.

        return usuario.getAcademia() != null
                && usuario.getAcademia().getIdAcademia()
                .equals(idAcademia)
                && usuario.getRol() != null
                && Boolean.TRUE.equals(usuario.getRol().getEstado())
                && "PROFESOR".equalsIgnoreCase(
                usuario.getRol().getNombre());
    }
}
