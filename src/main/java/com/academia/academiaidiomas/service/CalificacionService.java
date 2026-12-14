package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.dto.CalificacionResponseDTO;
import com.academia.academiaidiomas.model.Calificacion;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.CalificacionRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final UsuarioRepository usuarioRepository;

    public CalificacionService(
            CalificacionRepository calificacionRepository,
            UsuarioRepository usuarioRepository) {

        this.calificacionRepository = calificacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<CalificacionResponseDTO> listarTodas() {
        return calificacionRepository.findAll()
                .stream()
                .map(this::convertirADTO)
                .collect(Collectors.toList());
    }

    public Optional<CalificacionResponseDTO> buscarPorId(Integer id) {
        return calificacionRepository.findById(id)
                .map(this::convertirADTO);
    }

    public Calificacion guardar(Calificacion calificacion) {
        return calificacionRepository.save(calificacion);
    }

    public Calificacion actualizar(
            Integer id,
            Calificacion calificacionActualizada) {

        return calificacionRepository.findById(id)
                .map(calificacion -> {

                    calificacion.setEstudiante(
                            calificacionActualizada.getEstudiante()
                    );

                    calificacion.setEvaluacion(
                            calificacionActualizada.getEvaluacion()
                    );

                    calificacion.setNota(
                            calificacionActualizada.getNota()
                    );

                    calificacion.setObservacion(
                            calificacionActualizada.getObservacion()
                    );

                    return calificacionRepository.save(calificacion);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {
        calificacionRepository.deleteById(id);
    }

    private CalificacionResponseDTO convertirADTO(
            Calificacion calificacion) {

        CalificacionResponseDTO dto =
                new CalificacionResponseDTO();

        dto.setIdCalificacion(
                calificacion.getIdCalificacion()
        );

        // ESTUDIANTE

        Integer idUsuarioEstudiante =
                calificacion.getEstudiante().getIdUsuario();

        dto.setIdEstudiante(
                calificacion.getEstudiante().getIdEstudiante()
        );

        if (idUsuarioEstudiante != null) {

            Optional<Usuario> usuarioEstudiante =
                    usuarioRepository.findById(idUsuarioEstudiante);

            usuarioEstudiante.ifPresent(usuario ->
                    dto.setNombreEstudiante(
                            usuario.getNombre() + " " +
                                    usuario.getApellido()
                    )
            );
        }

        // EVALUACIÓN

        dto.setIdEvaluacion(
                calificacion.getEvaluacion().getIdEvaluacion()
        );

        dto.setNombreEvaluacion(
                calificacion.getEvaluacion()
                        .getNombreEvaluacion()
        );

        // CURSO

        dto.setNombreCurso(
                calificacion.getEvaluacion()
                        .getCurso()
                        .getNombreCurso()
        );

        dto.setNombreIdioma(
                calificacion.getEvaluacion()
                        .getCurso()
                        .getIdioma()
                        .getNombreIdioma()
        );

        dto.setNombreNivel(
                calificacion.getEvaluacion()
                        .getCurso()
                        .getNivel()
                        .getNombreNivel()
        );

        // PROFESOR

        Integer idProfesor =
                calificacion.getEvaluacion()
                        .getCurso()
                        .getProfesor()
                        .getIdProfesor();

        dto.setIdProfesor(idProfesor);

        Integer idUsuarioProfesor =
                calificacion.getEvaluacion()
                        .getCurso()
                        .getProfesor()
                        .getIdUsuario();

        if (idUsuarioProfesor != null) {

            Optional<Usuario> usuarioProfesor =
                    usuarioRepository.findById(idUsuarioProfesor);

            usuarioProfesor.ifPresent(usuario ->
                    dto.setNombreProfesor(
                            usuario.getNombre() + " " +
                                    usuario.getApellido()
                    )
            );
        }

        // CALIFICACIÓN

        dto.setNota(
                calificacion.getNota()
        );

        dto.setObservacion(
                calificacion.getObservacion()
        );

        return dto;
    }
}

