package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.EvaluacionCandidato;
import com.academia.academiaidiomas.service.EvaluacionCandidatoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluaciones-candidato")
public class EvaluacionCandidatoController {

    private final EvaluacionCandidatoService evaluacionService;

    public EvaluacionCandidatoController(
            EvaluacionCandidatoService evaluacionService) {

        this.evaluacionService = evaluacionService;
    }

    @GetMapping
    public List<EvaluacionCandidato> listarEvaluaciones() {
        return evaluacionService.listarEvaluaciones();
    }

    @GetMapping("/{id}")
    public EvaluacionCandidato buscarEvaluacion(
            @PathVariable Integer id) {

        return evaluacionService.buscarEvaluacion(id);
    }

    @GetMapping("/candidato/{idCandidato}")
    public List<EvaluacionCandidato> listarPorCandidato(
            @PathVariable Integer idCandidato) {

        return evaluacionService.listarPorCandidato(idCandidato);
    }

    @PostMapping
    public EvaluacionCandidato guardarEvaluacion(
            @RequestBody EvaluacionCandidato evaluacion) {

        return evaluacionService.guardarEvaluacion(evaluacion);
    }

    @DeleteMapping("/{id}")
    public void eliminarEvaluacion(@PathVariable Integer id) {
        evaluacionService.eliminarEvaluacion(id);
    }
}
