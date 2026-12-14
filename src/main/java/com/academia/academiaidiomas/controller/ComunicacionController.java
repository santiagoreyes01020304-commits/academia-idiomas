package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.ComunicacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comunicacion")
public class ComunicacionController {

    private final ComunicacionService servicio;

    public ComunicacionController(ComunicacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/contactos")
    public List<Map<String, Object>> contactos() { return servicio.contactos(); }

    @GetMapping("/mensajes")
    public List<Map<String, Object>> mensajes(@RequestParam(defaultValue = "entrada") String carpeta) { return servicio.bandeja(carpeta); }

    @GetMapping("/mensajes/{id}")
    public Map<String, Object> leer(@PathVariable Integer id) { return servicio.leer(id); }

    @PostMapping("/mensajes")
    public ResponseEntity<Map<String, Object>> enviar(@RequestBody Map<String, Object> datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.enviar(datos));
    }

    @DeleteMapping("/mensajes/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        servicio.eliminarMensaje(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/avisos")
    public List<Map<String, Object>> avisos() { return servicio.avisos(); }

    @PostMapping("/avisos")
    public ResponseEntity<Map<String, Object>> crearAviso(@RequestBody Map<String, Object> datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.guardarAviso(null, datos));
    }

    @PutMapping("/avisos/{id}")
    public Map<String, Object> actualizarAviso(@PathVariable Integer id, @RequestBody Map<String, Object> datos) {
        return servicio.guardarAviso(id, datos);
    }

    @DeleteMapping("/avisos/{id}")
    public ResponseEntity<Void> eliminarAviso(@PathVariable Integer id) {
        servicio.eliminarAviso(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/resumen")
    public Map<String, Object> resumen() { return servicio.resumen(); }

    @PostMapping("/notificaciones/{id}/leida")
    public ResponseEntity<Void> leida(@PathVariable Integer id) {
        servicio.marcarNotificacionLeida(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notificaciones/leidas")
    public ResponseEntity<Void> todasLeidas() {
        servicio.marcarTodasLeidas();
        return ResponseEntity.noContent().build();
    }
}
