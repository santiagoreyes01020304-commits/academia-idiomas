package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.SaasService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/suscripcion")
public class SuscripcionController {

    private final SaasService servicio;

    public SuscripcionController(SaasService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Map<String, Object> actual() { return servicio.miSuscripcion(); }

    @PutMapping("/plan")
    public Map<String, Object> cambiarPlan(@RequestBody Map<String, Object> datos) { return servicio.cambiarPlan(datos); }
}
