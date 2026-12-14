package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.SeguimientoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seguimiento")
public class SeguimientoController {

    private final SeguimientoService servicio;

    public SeguimientoController(SeguimientoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/cursos")
    public List<Map<String, Object>> cursos() { return servicio.cursos(); }

    @GetMapping("/cursos/{idCurso}")
    public Map<String, Object> detalle(@PathVariable Integer idCurso) { return servicio.detalle(idCurso); }

    @PostMapping("/cursos/{idCurso}/evaluaciones")
    public ResponseEntity<Map<String, Object>> crearEvaluacion(@PathVariable Integer idCurso, @RequestBody Map<String, Object> datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.guardarEvaluacion(idCurso, null, datos));
    }

    @PutMapping("/cursos/{idCurso}/evaluaciones/{id}")
    public Map<String, Object> actualizarEvaluacion(@PathVariable Integer idCurso, @PathVariable Integer id, @RequestBody Map<String, Object> datos) {
        return servicio.guardarEvaluacion(idCurso, id, datos);
    }

    @DeleteMapping("/cursos/{idCurso}/evaluaciones/{id}")
    public ResponseEntity<Void> eliminarEvaluacion(@PathVariable Integer idCurso, @PathVariable Integer id) {
        servicio.eliminarEvaluacion(idCurso, id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/cursos/{idCurso}/calificaciones")
    public Map<String, Object> calificaciones(@PathVariable Integer idCurso, @RequestBody Map<String, Object> datos) {
        return servicio.guardarCalificaciones(idCurso, datos);
    }

    @GetMapping("/cursos/{idCurso}/asistencia")
    public Map<String, Object> asistencia(@PathVariable Integer idCurso, @RequestParam(required = false) String fecha) {
        return servicio.asistencia(idCurso, fecha);
    }

    @PutMapping("/cursos/{idCurso}/asistencia")
    public Map<String, Object> guardarAsistencia(@PathVariable Integer idCurso, @RequestBody Map<String, Object> datos) {
        return servicio.guardarAsistencia(idCurso, datos);
    }
}
