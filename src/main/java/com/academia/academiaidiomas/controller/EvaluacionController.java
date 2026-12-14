package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Evaluacion;
import com.academia.academiaidiomas.service.EvaluacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluaciones")
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    public EvaluacionController(EvaluacionService evaluacionService) {
        this.evaluacionService = evaluacionService;
    }

    @GetMapping
    public List<Evaluacion> listarTodas() {
        return evaluacionService.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Evaluacion> buscarPorId(
            @PathVariable Integer id) {

        return evaluacionService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Evaluacion> guardar(
            @RequestBody Evaluacion evaluacion) {

        return ResponseEntity.ok(
                evaluacionService.guardar(evaluacion)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Evaluacion> actualizar(
            @PathVariable Integer id,
            @RequestBody Evaluacion evaluacion) {

        Evaluacion actualizada =
                evaluacionService.actualizar(id, evaluacion);

        if (actualizada == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        evaluacionService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}

