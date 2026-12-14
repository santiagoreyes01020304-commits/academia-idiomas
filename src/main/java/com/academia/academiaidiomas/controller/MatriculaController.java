package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Matricula;
import com.academia.academiaidiomas.service.MatriculaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matriculas")
public class MatriculaController {

    private final MatriculaService matriculaService;

    public MatriculaController(MatriculaService matriculaService) {
        this.matriculaService = matriculaService;
    }

    @GetMapping
    public List<Matricula> listarTodas() {
        return matriculaService.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Matricula> buscarPorId(
            @PathVariable Integer id) {

        return matriculaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Matricula> guardar(
            @RequestBody Matricula matricula) {

        return ResponseEntity.ok(
                matriculaService.guardar(matricula)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Matricula> actualizar(
            @PathVariable Integer id,
            @RequestBody Matricula matricula) {

        Matricula actualizada =
                matriculaService.actualizar(id, matricula);

        if (actualizada == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        matriculaService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}

