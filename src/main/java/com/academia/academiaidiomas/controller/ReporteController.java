package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.ReporteService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/{tipo}")
    public Map<String, Object> generar(@PathVariable String tipo,
                                       @RequestParam(required = false) String desde,
                                       @RequestParam(required = false) String hasta) {
        return servicio.generar(tipo, desde, hasta);
    }
}
