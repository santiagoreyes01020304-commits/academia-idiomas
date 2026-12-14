package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Permiso;
import com.academia.academiaidiomas.repository.PermisoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PermisoService {

    @Autowired
    private PermisoRepository permisoRepository;


    // Listar todos los permisos
    public List<Permiso> listarPermisos() {
        return permisoRepository.findAll();
    }


    // Buscar permiso por ID
    public Permiso buscarPermiso(Integer id) {
        return permisoRepository.findById(id).orElse(null);
    }


    // Guardar permiso
    public Permiso guardarPermiso(Permiso permiso) {
        return permisoRepository.save(permiso);
    }


    // Actualizar permiso
    public Permiso actualizarPermiso(Integer id, Permiso permiso) {
        permiso.setIdPermiso(id);
        return permisoRepository.save(permiso);
    }


    // Eliminar permiso
    public void eliminarPermiso(Integer id) {
        permisoRepository.deleteById(id);
    }
}

