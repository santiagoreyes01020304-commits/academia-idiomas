
package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.ProfesorEspecialidad;
import com.academia.academiaidiomas.service.ProfesorEspecialidadService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profesores/{idProfesor}/especialidades")
public class ProfesorEspecialidadController {

    private final ProfesorEspecialidadService especialidadService;

    public ProfesorEspecialidadController(
            ProfesorEspecialidadService especialidadService) {

        this.especialidadService = especialidadService;
    }

    // Listar todas las especialidades.
    @GetMapping
    public List<ProfesorEspecialidad> listar(
            @PathVariable Integer idProfesor) {

        return especialidadService.listarPorProfesor(idProfesor);
    }

    // Listar especialidades activas.
    @GetMapping("/activas")
    public List<ProfesorEspecialidad> listarActivas(
            @PathVariable Integer idProfesor) {

        return especialidadService.listarActivasPorProfesor(idProfesor);
    }

    // Registrar especialidad.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfesorEspecialidad guardar(
            @PathVariable Integer idProfesor,
            @RequestBody ProfesorEspecialidad especialidad) {

        return especialidadService.guardar(idProfesor, especialidad);
    }

    // Actualizar especialidad.
    @PutMapping("/{idEspecialidad}")
    public ProfesorEspecialidad actualizar(
            @PathVariable Integer idEspecialidad,
            @RequestBody ProfesorEspecialidad especialidad) {

        return especialidadService.actualizar(
                idEspecialidad,
                especialidad
        );
    }

    // Desactivar especialidad.
    @DeleteMapping("/{idEspecialidad}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(
            @PathVariable Integer idEspecialidad) {

        especialidadService.desactivar(idEspecialidad);
    }
}
