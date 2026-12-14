
package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Profesor;
import com.academia.academiaidiomas.service.ProfesorService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profesores")
public class ProfesorController {

    private final ProfesorService profesorService;

    public ProfesorController(ProfesorService profesorService) {
        this.profesorService = profesorService;
    }

    // Listar profesores de la academia activa.
    @GetMapping
    public List<Profesor> listarProfesores() {
        return profesorService.listarProfesores();
    }

    // Buscar profesor por ID dentro de la academia activa.
    @GetMapping("/{id}")
    public Profesor buscarProfesor(@PathVariable Integer id) {
        return profesorService.buscarPorId(id);
    }

    // Registrar profesor.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Profesor guardarProfesor(@RequestBody Profesor profesor) {
        return profesorService.guardarProfesor(profesor);
    }

    // Actualizar profesor.
    @PutMapping("/{id}")
    public Profesor actualizarProfesor(
            @PathVariable Integer id,
            @RequestBody Profesor profesor) {

        return profesorService.actualizarProfesor(id, profesor);
    }

    // Desactivar profesor.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarProfesor(@PathVariable Integer id) {
        profesorService.eliminarProfesor(id);
    }
}
