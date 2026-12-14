package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Tarea;
import com.academia.academiaidiomas.service.TareaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    @GetMapping
    public List<Tarea> listarTodas() {
        return tareaService.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tarea> buscarPorId(
            @PathVariable Integer id) {

        return tareaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Tarea> guardar(
            @RequestBody Tarea tarea) {

        return ResponseEntity.ok(
                tareaService.guardar(tarea)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tarea> actualizar(
            @PathVariable Integer id,
            @RequestBody Tarea tarea) {

        Tarea actualizada =
                tareaService.actualizar(id, tarea);

        if (actualizada == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        tareaService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}

