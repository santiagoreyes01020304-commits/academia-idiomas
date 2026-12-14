package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Material;
import com.academia.academiaidiomas.service.MaterialService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/materiales")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping
    public List<Material> listarTodos() {
        return materialService.listarTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Material> buscarPorId(
            @PathVariable Integer id) {

        return materialService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Material> guardar(
            @RequestBody Material material) {

        return ResponseEntity.ok(
                materialService.guardar(material)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Material> actualizar(
            @PathVariable Integer id,
            @RequestBody Material material) {

        Material actualizado =
                materialService.actualizar(id, material);

        if (actualizado == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(actualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        materialService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}

