package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Nivel;
import com.academia.academiaidiomas.service.NivelService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/niveles")
public class NivelController {

    private final NivelService nivelService;

    public NivelController(NivelService nivelService) {
        this.nivelService = nivelService;
    }

    // Obtener todos los niveles
    @GetMapping
    public ResponseEntity<List<Nivel>> listarTodos() {
        return ResponseEntity.ok(nivelService.listarTodos());
    }

    // Obtener un nivel por ID
    @GetMapping("/{id}")
    public ResponseEntity<Nivel> buscarPorId(@PathVariable Integer id) {

        return nivelService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Crear un nivel
    @PostMapping
    public ResponseEntity<Nivel> crear(@RequestBody Nivel nivel) {
        return ResponseEntity.ok(nivelService.guardar(nivel));
    }

    // Actualizar un nivel
    @PutMapping("/{id}")
    public ResponseEntity<Nivel> actualizar(
            @PathVariable Integer id,
            @RequestBody Nivel nivel) {

        return nivelService.buscarPorId(id)
                .map(nivelExistente -> {

                    nivelExistente.setNombreNivel(nivel.getNombreNivel());
                    nivelExistente.setDescripcion(nivel.getDescripcion());
                    nivelExistente.setIdioma(nivel.getIdioma());

                    return ResponseEntity.ok(
                            nivelService.guardar(nivelExistente)
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar un nivel
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {

        return nivelService.buscarPorId(id)
                .map(nivel -> {
                    nivelService.eliminar(id);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}

