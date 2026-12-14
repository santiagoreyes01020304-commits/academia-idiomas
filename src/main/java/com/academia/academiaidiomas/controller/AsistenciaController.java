package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Asistencia;
import com.academia.academiaidiomas.service.AsistenciaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/asistencias")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;

    public AsistenciaController(AsistenciaService asistenciaService) {
        this.asistenciaService = asistenciaService;
    }

    // Obtener todas las asistencias
    @GetMapping
    public List<Asistencia> listarTodas() {
        return asistenciaService.listarTodas();
    }

    // Buscar asistencia por ID
    @GetMapping("/{id}")
    public ResponseEntity<Asistencia> buscarPorId(@PathVariable Integer id) {
        return asistenciaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Crear asistencia
    @PostMapping
    public ResponseEntity<Asistencia> crear(@RequestBody Asistencia asistencia) {
        return ResponseEntity.ok(asistenciaService.guardar(asistencia));
    }

    // Actualizar asistencia
    @PutMapping("/{id}")
    public ResponseEntity<Asistencia> actualizar(
            @PathVariable Integer id,
            @RequestBody Asistencia asistencia) {

        return asistenciaService.buscarPorId(id)
                .map(asistenciaExistente -> {

                    asistencia.setIdAsistencia(id);

                    return ResponseEntity.ok(
                            asistenciaService.guardar(asistencia)
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar asistencia
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {

        if (asistenciaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        asistenciaService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}
