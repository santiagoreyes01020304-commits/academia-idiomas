package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Curso;
import com.academia.academiaidiomas.repository.CursoRepository;
import com.academia.academiaidiomas.repository.ProfesorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class CursoService {

    private final CursoRepository cursoRepository;
    private final ProfesorRepository profesorRepository;
    private final AcademiaContextService academiaContextService;

    public CursoService(
            CursoRepository cursoRepository,
            ProfesorRepository profesorRepository,
            AcademiaContextService academiaContextService) {

        this.cursoRepository = cursoRepository;
        this.profesorRepository = profesorRepository;
        this.academiaContextService = academiaContextService;
    }

    private Integer academiaActual() {
        return academiaContextService.obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    // El profesor asignado debe pertenecer a la misma academia.
    private void validarProfesor(Curso curso, Integer idAcademia) {

        if (curso.getProfesor() == null
                || curso.getProfesor().getIdProfesor() == null) {
            curso.setProfesor(null);
            return;
        }

        curso.setProfesor(
                profesorRepository.findByIdProfesorAndAcademia_IdAcademia(
                                curso.getProfesor().getIdProfesor(),
                                idAcademia)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "El profesor no pertenece a esta academia"
                        ))
        );
    }

    private void validarFechas(Curso curso) {
        if (curso.getFechaInicio() != null
                && curso.getFechaFin() != null
                && curso.getFechaFin().isBefore(curso.getFechaInicio())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de fin no puede ser anterior a la de inicio"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<Curso> listarTodos() {
        return cursoRepository
                .findByAcademia_IdAcademiaOrderByIdCursoDesc(academiaActual());
    }

    @Transactional(readOnly = true)
    public Optional<Curso> buscarPorId(Integer id) {
        return cursoRepository
                .findByIdCursoAndAcademia_IdAcademia(id, academiaActual());
    }

    public Curso guardar(Curso curso) {

        var contexto = academiaContextService.obtenerContextoActual();
        Integer idAcademia = contexto.academia().getIdAcademia();

        if (curso.getNombreCurso() == null || curso.getNombreCurso().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del curso es obligatorio"
            );
        }

        validarFechas(curso);
        validarProfesor(curso, idAcademia);

        curso.setIdCurso(null);
        // La academia siempre se toma del usuario autenticado.
        curso.setAcademia(contexto.academia());

        return cursoRepository.save(curso);
    }

    public Curso actualizar(Integer id, Curso cursoActualizado) {

        Integer idAcademia = academiaActual();

        return cursoRepository.findByIdCursoAndAcademia_IdAcademia(id, idAcademia)
                .map(curso -> {

                    validarFechas(cursoActualizado);
                    validarProfesor(cursoActualizado, idAcademia);

                    curso.setNombreCurso(cursoActualizado.getNombreCurso());
                    curso.setDescripcion(cursoActualizado.getDescripcion());
                    curso.setIdioma(cursoActualizado.getIdioma());
                    curso.setNivel(cursoActualizado.getNivel());
                    curso.setProfesor(cursoActualizado.getProfesor());
                    curso.setDuracionHoras(cursoActualizado.getDuracionHoras());
                    curso.setFechaInicio(cursoActualizado.getFechaInicio());
                    curso.setFechaFin(cursoActualizado.getFechaFin());

                    return cursoRepository.save(curso);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {

        Curso curso = cursoRepository
                .findByIdCursoAndAcademia_IdAcademia(id, academiaActual())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado en esta academia"
                ));

        cursoRepository.delete(curso);
    }
}
