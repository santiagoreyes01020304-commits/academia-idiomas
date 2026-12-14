package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.PortalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final PortalService servicio;

    public PortalController(PortalService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/resumen")
    public Map<String, Object> resumen() { return servicio.resumen(); }
}
