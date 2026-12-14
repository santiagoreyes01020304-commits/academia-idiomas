package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Permiso;
import com.academia.academiaidiomas.service.PermisoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/permisos")
@CrossOrigin(origins = "*")
public class PermisoController {

    @Autowired
    private PermisoService permisoService;


    // Listar todos los permisos
    @GetMapping
    public List<Permiso> listarPermisos() {
        return permisoService.listarPermisos();
    }


    // Buscar permiso por ID
    @GetMapping("/{id}")
    public Permiso buscarPermiso(@PathVariable Integer id) {
        return permisoService.buscarPermiso(id);
    }


    // Crear permiso
    @PostMapping
    public Permiso guardarPermiso(@RequestBody Permiso permiso) {
        return permisoService.guardarPermiso(permiso);
    }


    // Actualizar permiso
    @PutMapping("/{id}")
    public Permiso actualizarPermiso(
            @PathVariable Integer id,
            @RequestBody Permiso permiso) {

        return permisoService.actualizarPermiso(id, permiso);
    }


    // Eliminar permiso
    @DeleteMapping("/{id}")
    public void eliminarPermiso(@PathVariable Integer id) {
        permisoService.eliminarPermiso(id);
    }
}
