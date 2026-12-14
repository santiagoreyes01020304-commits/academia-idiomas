
package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.service.AcademiaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/academias")
public class AcademiaController {

    private final AcademiaService academiaService;

    public AcademiaController(AcademiaService academiaService) {
        this.academiaService = academiaService;
    }

    // Listar todas las academias
    @GetMapping
    public ResponseEntity<List<Academia>> listarTodas() {
        return ResponseEntity.ok(academiaService.listarTodas());
    }

    // Buscar academia por ID
    @GetMapping("/{id}")
    public ResponseEntity<Academia> buscarPorId(
            @PathVariable Integer id) {

        return academiaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Registrar una academia
    @PostMapping
    public ResponseEntity<Academia> registrar(
            @RequestBody Academia academia) {

        return ResponseEntity.ok(
                academiaService.guardar(academia)
        );
    }

    // Actualizar una academia
    @PutMapping("/{id}")
    public ResponseEntity<Academia> actualizar(
            @PathVariable Integer id,
            @RequestBody Academia academia) {

        return ResponseEntity.ok(
                academiaService.actualizar(id, academia)
        );
    }

    // Activar o desactivar una academia
    @PatchMapping("/{id}/estado")
    public ResponseEntity<Academia> cambiarEstado(
            @PathVariable Integer id,
            @RequestBody Map<String, Boolean> datos) {

        return ResponseEntity.ok(
                academiaService.cambiarEstado(
                        id,
                        datos.get("estado")
                )
        );
    }
}


