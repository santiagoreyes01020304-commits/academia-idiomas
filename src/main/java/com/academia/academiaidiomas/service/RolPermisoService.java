package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.RolPermiso;
import com.academia.academiaidiomas.repository.RolPermisoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RolPermisoService {

    @Autowired
    private RolPermisoRepository rolPermisoRepository;


    // Listar todas las relaciones rol-permiso
    public List<RolPermiso> listarRolPermisos() {
        return rolPermisoRepository.findAll();
    }


    // Buscar por ID
    public RolPermiso buscarRolPermiso(Integer id) {
        return rolPermisoRepository.findById(id).orElse(null);
    }


    // Guardar relación
    public RolPermiso guardarRolPermiso(RolPermiso rolPermiso) {
        return rolPermisoRepository.save(rolPermiso);
    }


    // Actualizar relación
    public RolPermiso actualizarRolPermiso(Integer id, RolPermiso rolPermiso) {
        rolPermiso.setIdRolPermiso(id);
        return rolPermisoRepository.save(rolPermiso);
    }


    // Eliminar relación
    public void eliminarRolPermiso(Integer id) {
        rolPermisoRepository.deleteById(id);
    }
}