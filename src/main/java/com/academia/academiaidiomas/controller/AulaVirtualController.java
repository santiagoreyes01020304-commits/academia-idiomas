package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.AulaVirtual;
import com.academia.academiaidiomas.service.AulaVirtualService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/aulas-virtuales")
public class AulaVirtualController {

    private final AulaVirtualService aulaVirtualService;

    public AulaVirtualController(AulaVirtualService aulaVirtualService) {
        this.aulaVirtualService = aulaVirtualService;
    }

    // Listar todas las aulas virtuales
    @GetMapping
    public List<AulaVirtual> listarTodas() {
        return aulaVirtualService.listarTodas();
    }

    // Buscar aula por ID
    @GetMapping("/{id}")
    public ResponseEntity<AulaVirtual> buscarPorId(@PathVariable Integer id) {

        return aulaVirtualService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Buscar aulas por curso
    @GetMapping("/curso/{idCurso}")
    public List<AulaVirtual> buscarPorCurso(@PathVariable Integer idCurso) {
        return aulaVirtualService.buscarPorCurso(idCurso);
    }

    // Crear aula virtual
    @PostMapping
    public AulaVirtual crear(@RequestBody AulaVirtual aulaVirtual) {
        return aulaVirtualService.guardar(aulaVirtual);
    }

    // Actualizar aula virtual
    @PutMapping("/{id}")
    public ResponseEntity<AulaVirtual> actualizar(
            @PathVariable Integer id,
            @RequestBody AulaVirtual aulaVirtual) {

        return aulaVirtualService.buscarPorId(id)
                .map(aulaExistente -> {

                    aulaVirtual.setIdAula(id);

                    return ResponseEntity.ok(
                            aulaVirtualService.actualizar(aulaVirtual)
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar aula virtual
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {

        if (aulaVirtualService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        aulaVirtualService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}