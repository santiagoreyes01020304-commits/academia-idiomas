package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.SaasService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Endpoints públicos del portal comercial (no requieren sesión). */
@RestController
@RequestMapping("/api/publico")
public class PublicoController {

    private final SaasService servicio;

    public PublicoController(SaasService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/planes")
    public List<Map<String, Object>> planes() { return servicio.planes(); }

    @PostMapping("/registro")
    public ResponseEntity<Map<String, Object>> registro(@RequestBody Map<String, Object> datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrarAcademia(datos));
    }
}
