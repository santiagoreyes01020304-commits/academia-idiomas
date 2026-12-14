package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.ConceptoPago;
import com.academia.academiaidiomas.model.MetodoPago;
import com.academia.academiaidiomas.model.PeriodoAcademico;
import com.academia.academiaidiomas.service.MantenimientoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Mantenimiento de la academia (solo ADMIN, limitado a su academia).
 */
@RestController
@RequestMapping("/api/mantenimiento")
public class MantenimientoController {

    private final MantenimientoService mantenimientoService;

    public MantenimientoController(MantenimientoService mantenimientoService) {
        this.mantenimientoService = mantenimientoService;
    }

    // ---------- Datos de la academia ----------

    @GetMapping("/academia")
    public Academia obtenerAcademia() {
        return mantenimientoService.obtenerAcademia();
    }

    @PutMapping("/academia")
    public Academia actualizarAcademia(@RequestBody Academia datos) {
        return mantenimientoService.actualizarAcademia(datos);
    }

    // ---------- Períodos académicos ----------

    @GetMapping("/periodos")
    public List<PeriodoAcademico> listarPeriodos() {
        return mantenimientoService.listarPeriodos();
    }

    @PostMapping("/periodos")
    @ResponseStatus(HttpStatus.CREATED)
    public PeriodoAcademico crearPeriodo(@RequestBody PeriodoAcademico datos) {
        return mantenimientoService.guardarPeriodo(null, datos);
    }

    @PutMapping("/periodos/{id}")
    public PeriodoAcademico actualizarPeriodo(@PathVariable Integer id, @RequestBody PeriodoAcademico datos) {
        return mantenimientoService.guardarPeriodo(id, datos);
    }

    @DeleteMapping("/periodos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPeriodo(@PathVariable Integer id) {
        mantenimientoService.eliminarPeriodo(id);
    }

    // ---------- Conceptos de cobro ----------

    @GetMapping("/conceptos")
    public List<ConceptoPago> listarConceptos() {
        return mantenimientoService.listarConceptos();
    }

    @PostMapping("/conceptos")
    @ResponseStatus(HttpStatus.CREATED)
    public ConceptoPago crearConcepto(@RequestBody ConceptoPago datos) {
        return mantenimientoService.guardarConcepto(null, datos);
    }

    @PutMapping("/conceptos/{id}")
    public ConceptoPago actualizarConcepto(@PathVariable Integer id, @RequestBody ConceptoPago datos) {
        return mantenimientoService.guardarConcepto(id, datos);
    }

    @DeleteMapping("/conceptos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarConcepto(@PathVariable Integer id) {
        mantenimientoService.eliminarConcepto(id);
    }

    // ---------- Métodos de pago ----------

    @GetMapping("/metodos-pago")
    public List<MetodoPago> listarMetodos(@RequestParam(defaultValue = "false") boolean soloActivos) {
        return mantenimientoService.listarMetodos(soloActivos);
    }

    @PostMapping("/metodos-pago")
    @ResponseStatus(HttpStatus.CREATED)
    public MetodoPago crearMetodo(@RequestBody MetodoPago datos) {
        return mantenimientoService.guardarMetodo(null, datos);
    }

    @PostMapping("/metodos-pago/predeterminados")
    public List<MetodoPago> agregarPredeterminados() {
        return mantenimientoService.agregarMetodosPredeterminados();
    }

    @PutMapping("/metodos-pago/{id}")
    public MetodoPago actualizarMetodo(@PathVariable Integer id, @RequestBody MetodoPago datos) {
        return mantenimientoService.guardarMetodo(id, datos);
    }

    @DeleteMapping("/metodos-pago/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarMetodo(@PathVariable Integer id) {
        mantenimientoService.eliminarMetodo(id);
    }

    // ---------- Diagnóstico, tareas y respaldo ----------

    @GetMapping("/diagnostico")
    public Map<String, Object> diagnostico() {
        return mantenimientoService.diagnostico();
    }

    @PostMapping("/tareas/marcar-pagos-vencidos")
    public Map<String, Object> marcarPagosVencidos(@RequestParam(defaultValue = "30") int dias) {
        return mantenimientoService.marcarPagosVencidos(dias);
    }

    @GetMapping("/respaldo")
    public Map<String, Object> respaldo() {
        return mantenimientoService.respaldo();
    }
}
