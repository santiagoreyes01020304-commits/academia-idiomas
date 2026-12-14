package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.RolPermiso;
import com.academia.academiaidiomas.service.RolPermisoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/Rolpermisos")
@CrossOrigin(origins = "*")
public class RolPermisoController {

    @Autowired
    private RolPermisoService rolPermisoService;


    // Listar todas las relaciones
    @GetMapping
    public List<RolPermiso> listarRolPermisos() {
        return rolPermisoService.listarRolPermisos();
    }


    // Buscar por ID
    @GetMapping("/{id}")
    public RolPermiso buscarRolPermiso(@PathVariable Integer id) {
        return rolPermisoService.buscarRolPermiso(id);
    }


    // Crear relación
    @PostMapping
    public RolPermiso guardarRolPermiso(@RequestBody RolPermiso rolPermiso) {
        return rolPermisoService.guardarRolPermiso(rolPermiso);
    }


    // Actualizar relación
    @PutMapping("/{id}")
    public RolPermiso actualizarRolPermiso(
            @PathVariable Integer id,
            @RequestBody RolPermiso rolPermiso) {

        return rolPermisoService.actualizarRolPermiso(id, rolPermiso);
    }


    // Eliminar relación
    @DeleteMapping("/{id}")
    public void eliminarRolPermiso(@PathVariable Integer id) {
        rolPermisoService.eliminarRolPermiso(id);
    }
}