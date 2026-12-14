package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.AptiaDocUsoService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Configuración, estado y consumo de AptiaDoc AI (Fase 3). */
@RestController
@RequestMapping("/api/aptiadoc")
public class AptiaDocController {

    private final AptiaDocUsoService servicio;

    public AptiaDocController(AptiaDocUsoService servicio) {
        this.servicio = servicio;
    }

    /** Cualquier usuario autenticado: si la IA está disponible y su uso en la última hora. */
    @GetMapping("/estado")
    public Map<String, Object> estado() { return servicio.estado(); }

    /** ADMIN y PLATAFORMA: consumo de su academia. */
    @GetMapping("/consumo")
    public Map<String, Object> consumo() { return servicio.consumo(); }

    /** PLATAFORMA: consumo y cuotas de todas las academias. */
    @GetMapping("/consumo/academias")
    public Map<String, Object> consumoAcademias() { return servicio.consumoAcademias(); }

    /** PLATAFORMA: asigna cuota propia y límite por hora a una academia. */
    @PutMapping("/consumo/academias/{idAcademia}")
    public Map<String, Object> actualizarAcademia(@PathVariable Integer idAcademia, @RequestBody Map<String, Object> datos) {
        return servicio.actualizarAcademia(idAcademia, datos);
    }

    /** ADMIN: activa o desactiva la IA en su academia. */
    @PutMapping("/configuracion")
    public Map<String, Object> configurar(@RequestBody Map<String, Object> datos) { return servicio.configurar(datos); }

    /** ADMIN y PLATAFORMA: prueba de extremo a extremo con el proveedor de IA. */
    @PostMapping("/prueba")
    public Map<String, Object> probar() { return servicio.probar(); }
}
