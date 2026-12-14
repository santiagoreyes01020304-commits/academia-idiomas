
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.Rol;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.model.UsuarioRol;
import com.academia.academiaidiomas.repository.RolRepository;
import com.academia.academiaidiomas.repository.UsuarioRolRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioRolService {

    private final UsuarioRolRepository usuarioRolRepository;
    private final RolRepository rolRepository;

    public UsuarioRolService(
            UsuarioRolRepository usuarioRolRepository,
            RolRepository rolRepository) {
        this.usuarioRolRepository = usuarioRolRepository;
        this.rolRepository = rolRepository;
    }

    @Transactional
    public void asignarRol(
            Usuario usuario,
            Integer idAcademia,
            String nombreRol,
            Usuario asignadoPor) {

        if (usuario == null || usuario.getIdUsuario() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El usuario debe existir antes de asignarle un rol");
        }

        if (idAcademia == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar la academia");
        }

        Rol rol = rolRepository.findByNombre(nombreRol)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el rol: " + nombreRol));

        if (!Boolean.TRUE.equals(rol.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol no está activo");
        }

        boolean yaAsignado =
                usuarioRolRepository
                        .existsByUsuario_IdUsuarioAndRol_IdRolAndAcademia_IdAcademia(
                                usuario.getIdUsuario(),
                                rol.getIdRol(),
                                idAcademia);

        if (yaAsignado) {
            return;
        }

        UsuarioRol asignacion = new UsuarioRol();

        asignacion.setUsuario(usuario);
        asignacion.setRol(rol);

        Academia academia = new Academia();
        academia.setIdAcademia(idAcademia);

        asignacion.setAcademia(academia);
        asignacion.setAsignadoPor(asignadoPor);

        usuarioRolRepository.save(asignacion);
    }
}
