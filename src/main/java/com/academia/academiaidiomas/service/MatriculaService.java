package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Curso;
import com.academia.academiaidiomas.model.Estudiante;
import com.academia.academiaidiomas.model.Matricula;
import com.academia.academiaidiomas.repository.CursoRepository;
import com.academia.academiaidiomas.repository.EstudianteRepository;
import com.academia.academiaidiomas.repository.MatriculaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class MatriculaService {

    private final MatriculaRepository matriculaRepository;
    private final CursoRepository cursoRepository;
    private final EstudianteRepository estudianteRepository;
    private final AcademiaContextService academiaContextService;

    public MatriculaService(
            MatriculaRepository matriculaRepository,
            CursoRepository cursoRepository,
            EstudianteRepository estudianteRepository,
            AcademiaContextService academiaContextService) {

        this.matriculaRepository = matriculaRepository;
        this.cursoRepository = cursoRepository;
        this.estudianteRepository = estudianteRepository;
        this.academiaContextService = academiaContextService;
    }

    private Integer academiaActual() {
        return academiaContextService.obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    // El estudiante y el curso deben pertenecer a la academia del usuario.
    private void resolverRelaciones(Matricula matricula, Integer idAcademia) {

        if (matricula.getEstudiante() == null
                || matricula.getEstudiante().getIdEstudiante() == null
                || matricula.getCurso() == null
                || matricula.getCurso().getIdCurso() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el estudiante y el curso"
            );
        }

        Estudiante estudiante = estudianteRepository
                .buscarPorIdYAcademia(
                        matricula.getEstudiante().getIdEstudiante(),
                        idAcademia)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El estudiante no pertenece a esta academia"
                ));

        Curso curso = cursoRepository
                .findByIdCursoAndAcademia_IdAcademia(
                        matricula.getCurso().getIdCurso(),
                        idAcademia)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El curso no pertenece a esta academia"
                ));

        matricula.setEstudiante(estudiante);
        matricula.setCurso(curso);
    }

    @Transactional(readOnly = true)
    public List<Matricula> listarTodas() {
        return matriculaRepository
                .findByCurso_Academia_IdAcademiaOrderByIdMatriculaDesc(
                        academiaActual());
    }

    @Transactional(readOnly = true)
    public Optional<Matricula> buscarPorId(Integer id) {
        return matriculaRepository
                .findByIdMatriculaAndCurso_Academia_IdAcademia(
                        id,
                        academiaActual());
    }

    public Matricula guardar(Matricula matricula) {

        Integer idAcademia = academiaActual();

        resolverRelaciones(matricula, idAcademia);

        if (matriculaRepository.existsByEstudiante_IdEstudianteAndCurso_IdCurso(
                matricula.getEstudiante().getIdEstudiante(),
                matricula.getCurso().getIdCurso())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El estudiante ya está inscrito en este curso"
            );
        }

        matricula.setIdMatricula(null);

        if (matricula.getFechaMatricula() == null) {
            matricula.setFechaMatricula(LocalDate.now());
        }

        if (matricula.getEstado() == null || matricula.getEstado().isBlank()) {
            matricula.setEstado("ACTIVA");
        }

        return matriculaRepository.save(matricula);
    }

    public Matricula actualizar(Integer id, Matricula matriculaActualizada) {

        Integer idAcademia = academiaActual();

        return matriculaRepository
                .findByIdMatriculaAndCurso_Academia_IdAcademia(id, idAcademia)
                .map(matricula -> {

                    resolverRelaciones(matriculaActualizada, idAcademia);

                    matricula.setEstudiante(matriculaActualizada.getEstudiante());
                    matricula.setCurso(matriculaActualizada.getCurso());

                    if (matriculaActualizada.getFechaMatricula() != null) {
                        matricula.setFechaMatricula(
                                matriculaActualizada.getFechaMatricula());
                    }

                    if (matriculaActualizada.getEstado() != null) {
                        matricula.setEstado(matriculaActualizada.getEstado());
                    }

                    return matriculaRepository.save(matricula);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {

        Matricula matricula = matriculaRepository
                .findByIdMatriculaAndCurso_Academia_IdAcademia(
                        id,
                        academiaActual())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Matrícula no encontrada en esta academia"
                ));

        matriculaRepository.delete(matricula);
    }
}
