package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.AptiaDocAsistenteService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** AptiaDoc Assistant (Fase 4): chat del panel, chat del portal público y base de conocimiento. */
@RestController
public class AptiaDocAsistenteController {

    private final AptiaDocAsistenteService servicio;

    public AptiaDocAsistenteController(AptiaDocAsistenteService servicio) {
        this.servicio = servicio;
    }

    // Asistente del panel: cualquier usuario autenticado, siempre dentro de su academia.

    @GetMapping("/api/aptiadoc/asistente/conversaciones")
    public List<Map<String, Object>> conversaciones() { return servicio.conversaciones(); }

    @GetMapping("/api/aptiadoc/asistente/conversaciones/{id}")
    public Map<String, Object> conversacion(@PathVariable Integer id) { return servicio.conversacion(id); }

    @PostMapping("/api/aptiadoc/asistente/mensajes")
    public Map<String, Object> enviar(@RequestBody Map<String, Object> datos) { return servicio.enviar(datos); }

    @DeleteMapping("/api/aptiadoc/asistente/conversaciones/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    // Asistente del portal público: sin sesión, con límite por conexión.

    @PostMapping("/api/publico/aptiadoc/chat")
    public Map<String, Object> publico(@RequestBody Map<String, Object> datos, HttpServletRequest request) {
        return servicio.publico(datos, request.getRemoteAddr());
    }

    // Base de conocimiento: ADMIN (su academia) y PLATAFORMA (portal público, ambito=PLATAFORMA).

    @GetMapping("/api/aptiadoc/conocimiento")
    public List<Map<String, Object>> conocimiento(@RequestParam(required = false) String ambito) {
        return servicio.conocimiento(ambito);
    }

    @PostMapping("/api/aptiadoc/conocimiento")
    public Map<String, Object> crear(@RequestBody Map<String, Object> datos) { return servicio.guardarConocimiento(null, datos); }

    @PutMapping("/api/aptiadoc/conocimiento/{id}")
    public Map<String, Object> actualizar(@PathVariable Integer id, @RequestBody Map<String, Object> datos) {
        return servicio.guardarConocimiento(id, datos);
    }

    @DeleteMapping("/api/aptiadoc/conocimiento/{id}")
    public ResponseEntity<Void> eliminarConocimiento(@PathVariable Integer id, @RequestParam(required = false) String ambito) {
        servicio.eliminarConocimiento(id, ambito);
        return ResponseEntity.noContent().build();
    }
}
