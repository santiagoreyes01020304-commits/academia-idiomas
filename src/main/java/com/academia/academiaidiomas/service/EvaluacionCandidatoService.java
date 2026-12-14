package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Candidato;
import com.academia.academiaidiomas.model.EvaluacionCandidato;
import com.academia.academiaidiomas.repository.CandidatoRepository;
import com.academia.academiaidiomas.repository.EvaluacionCandidatoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class EvaluacionCandidatoService {

    private final EvaluacionCandidatoRepository evaluacionRepository;
    private final CandidatoRepository candidatoRepository;
    private final AcademiaContextService academiaContextService;

    public EvaluacionCandidatoService(
            EvaluacionCandidatoRepository evaluacionRepository,
            CandidatoRepository candidatoRepository,
            AcademiaContextService academiaContextService) {

        this.evaluacionRepository = evaluacionRepository;
        this.candidatoRepository = candidatoRepository;
        this.academiaContextService = academiaContextService;
    }

    private Integer academiaActual() {
        return academiaContextService.obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    private Candidato candidatoDeLaAcademia(Integer idCandidato, Integer idAcademia) {
        return candidatoRepository
                .findByIdCandidatoAndAcademia_IdAcademia(idCandidato, idAcademia)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Candidato no encontrado en esta academia"
                ));
    }

    private void validarPuntuacion(Double valor, String campo) {
        if (valor == null || valor < 0 || valor > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La puntuación de " + campo + " debe estar entre 0 y 100"
            );
        }
    }

    // Evaluaciones de los candidatos de la academia actual.
    @Transactional(readOnly = true)
    public List<EvaluacionCandidato> listarEvaluaciones() {
        Integer idAcademia = academiaActual();

        return evaluacionRepository.findAll()
                .stream()
                .filter(e -> e.getCandidato() != null
                        && e.getCandidato().getAcademia() != null
                        && idAcademia.equals(
                        e.getCandidato().getAcademia().getIdAcademia()))
                .toList();
    }

    @Transactional(readOnly = true)
    public EvaluacionCandidato buscarEvaluacion(Integer id) {
        Integer idAcademia = academiaActual();

        return evaluacionRepository.findById(id)
                .filter(e -> e.getCandidato() != null
                        && e.getCandidato().getAcademia() != null
                        && idAcademia.equals(
                        e.getCandidato().getAcademia().getIdAcademia()))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<EvaluacionCandidato> listarPorCandidato(Integer idCandidato) {
        return evaluacionRepository
                .findByCandidato_IdCandidatoAndCandidato_Academia_IdAcademiaOrderByFechaEvaluacionDescIdEvaluacionDesc(
                        idCandidato,
                        academiaActual());
    }

    public EvaluacionCandidato guardarEvaluacion(EvaluacionCandidato evaluacion) {

        if (evaluacion.getCandidato() == null
                || evaluacion.getCandidato().getIdCandidato() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el candidato evaluado"
            );
        }

        validarPuntuacion(evaluacion.getPuntuacionIdioma(), "idioma");
        validarPuntuacion(evaluacion.getPuntuacionDocente(), "competencia docente");
        validarPuntuacion(evaluacion.getPuntuacionMetodologia(), "metodología");

        // El candidato debe pertenecer a la academia del evaluador.
        evaluacion.setCandidato(candidatoDeLaAcademia(
                evaluacion.getCandidato().getIdCandidato(),
                academiaActual()));

        double puntuacionFinal = (
                evaluacion.getPuntuacionIdioma()
                        + evaluacion.getPuntuacionDocente()
                        + evaluacion.getPuntuacionMetodologia()
        ) / 3;

        evaluacion.setIdEvaluacion(null);
        evaluacion.setPuntuacionFinal(Math.round(puntuacionFinal * 100) / 100.0);
        evaluacion.setResultado(puntuacionFinal >= 70 ? "APTO" : "NO APTO");
        evaluacion.setFechaEvaluacion(LocalDateTime.now());

        return evaluacionRepository.save(evaluacion);
    }

    public void eliminarEvaluacion(Integer id) {
        EvaluacionCandidato evaluacion = buscarEvaluacion(id);

        if (evaluacion == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Evaluación no encontrada en esta academia"
            );
        }

        evaluacionRepository.delete(evaluacion);
    }
}
