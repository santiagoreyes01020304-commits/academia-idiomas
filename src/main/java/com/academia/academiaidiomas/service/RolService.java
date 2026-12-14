package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Rol;
import com.academia.academiaidiomas.repository.RolRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RolService {

    private final RolRepository rolRepository;

    public RolService(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    /** El rol PLATAFORMA no se ofrece para asignar desde la aplicación. */
    public List<Rol> listarRoles() {
        return rolRepository.findAll().stream()
                .filter(r -> r.getNombre() == null || !r.getNombre().equalsIgnoreCase("PLATAFORMA"))
                .toList();
    }

    public Rol guardarRol(Rol rol) {
        if (rol.getNombre() != null && rol.getNombre().trim().equalsIgnoreCase("PLATAFORMA")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "El rol PLATAFORMA es reservado");
        }
        return rolRepository.save(rol);
    }

    public void eliminarRol(Integer id) {
        rolRepository.deleteById(id);
    }
}