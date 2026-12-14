package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Estudiante;
import com.academia.academiaidiomas.service.EstudianteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/estudiantes")
@CrossOrigin(origins = "*")
public class EstudianteController {

    @Autowired
    private EstudianteService estudianteService;


    // Listar estudiantes
    @GetMapping
    public List<Estudiante> listarEstudiantes() {
        return estudianteService.listarEstudiantes();
    }


    // Buscar estudiante por ID
    @GetMapping("/{id}")
    public Estudiante buscarEstudiante(@PathVariable Integer id) {
        return estudianteService.buscarEstudiante(id);
    }


    // Crear estudiante
    @PostMapping
    public Estudiante guardarEstudiante(@RequestBody Estudiante estudiante) {
        return estudianteService.guardarEstudiante(estudiante);
    }


    // Actualizar estudiante
    @PutMapping("/{id}")
    public Estudiante actualizarEstudiante(
            @PathVariable Integer id,
            @RequestBody Estudiante estudiante) {

        return estudianteService.actualizarEstudiante(id, estudiante);
    }


    // Eliminar estudiante
    @DeleteMapping("/{id}")
    public void eliminarEstudiante(@PathVariable Integer id) {
        estudianteService.eliminarEstudiante(id);
    }
}
