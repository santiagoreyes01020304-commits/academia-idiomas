package com.academia.academiaidiomas.controller;
import com.academia.academiaidiomas.model.Especializacion;
import com.academia.academiaidiomas.service.EspecializacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/especializaciones")
public class EspecializacionController {

    private final EspecializacionService especializacionService;

    public EspecializacionController(
            EspecializacionService especializacionService) {

        this.especializacionService = especializacionService;
    }

    // Obtener todas las especializaciones
    @GetMapping
    public ResponseEntity<List<Especializacion>> listarTodas() {
        return ResponseEntity.ok(
                especializacionService.listarTodas()
        );
    }

    // Obtener una especialización por ID
    @GetMapping("/{id}")
    public ResponseEntity<Especializacion> buscarPorId(
            @PathVariable Integer id) {

        return especializacionService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Crear una especialización
    @PostMapping
    public ResponseEntity<Especializacion> crear(
            @RequestBody Especializacion especializacion) {

        return ResponseEntity.ok(
                especializacionService.guardar(especializacion)
        );
    }

    // Actualizar una especialización
    @PutMapping("/{id}")
    public ResponseEntity<Especializacion> actualizar(
            @PathVariable Integer id,
            @RequestBody Especializacion especializacion) {

        return especializacionService.buscarPorId(id)
                .map(especializacionExistente -> {

                    especializacionExistente.setNombreEspecializacion(
                            especializacion.getNombreEspecializacion()
                    );

                    especializacionExistente.setDescripcion(
                            especializacion.getDescripcion()
                    );

                    especializacionExistente.setDuracionHoras(
                            especializacion.getDuracionHoras()
                    );

                    especializacionExistente.setEstado(
                            especializacion.getEstado()
                    );

                    especializacionExistente.setIdioma(
                            especializacion.getIdioma()
                    );

                    return ResponseEntity.ok(
                            especializacionService.guardar(
                                    especializacionExistente
                            )
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar una especialización
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Integer id) {

        return especializacionService.buscarPorId(id)
                .map(especializacion -> {
                    especializacionService.eliminar(id);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
