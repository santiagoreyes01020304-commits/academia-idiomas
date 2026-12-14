 package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.dto.CalificacionResponseDTO;
import com.academia.academiaidiomas.model.Calificacion;
import com.academia.academiaidiomas.service.CalificacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/calificaciones")
public class CalificacionController {

    private final CalificacionService calificacionService;

    public CalificacionController(CalificacionService calificacionService) {
        this.calificacionService = calificacionService;
    }

    @GetMapping
    public List<CalificacionResponseDTO> listarTodas() {
        return calificacionService.listarTodas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CalificacionResponseDTO> buscarPorId(
            @PathVariable Integer id) {

        return calificacionService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Calificacion> guardar(
            @RequestBody Calificacion calificacion) {

        return ResponseEntity.ok(
                calificacionService.guardar(calificacion)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Calificacion> actualizar(
            @PathVariable Integer id,
            @RequestBody Calificacion calificacion) {

        Calificacion actualizada =
                calificacionService.actualizar(id, calificacion);

        if (actualizada == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        calificacionService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}

