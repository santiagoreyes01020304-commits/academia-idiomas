
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.model.UsuarioRol;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import com.academia.academiaidiomas.repository.UsuarioRolRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;

    public UsuarioDetailsService(
            UsuarioRepository usuarioRepository,
            UsuarioRolRepository usuarioRolRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioRolRepository = usuarioRolRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String correo)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Usuario no encontrado"
                        )
                );

        Set<String> nombresRoles = new LinkedHashSet<>();

        // Consultar los roles asignados al usuario en su academia.
        if (usuario.getAcademia() != null) {

            List<UsuarioRol> asignaciones =
                    usuarioRolRepository
                            .findByUsuario_IdUsuarioAndAcademia_IdAcademia(
                                    usuario.getIdUsuario(),
                                    usuario.getAcademia().getIdAcademia()
                            );

            if (!asignaciones.isEmpty()) {

                for (UsuarioRol asignacion : asignaciones) {

                    if (asignacion.getRol() != null
                            && Boolean.TRUE.equals(
                            asignacion.getRol().getEstado()
                    )) {

                        nombresRoles.add(
                                asignacion.getRol().getNombre()
                        );
                    }
                }

            } else if (usuario.getRol() != null
                    && Boolean.TRUE.equals(
                    usuario.getRol().getEstado()
            )) {

                // Compatibilidad temporal con el rol antiguo.
                nombresRoles.add(usuario.getRol().getNombre());
            }
        }

        if (nombresRoles.isEmpty()) {
            throw new UsernameNotFoundException(
                    "El usuario no tiene roles activos asignados"
            );
        }

        return User.builder()
                .username(usuario.getCorreo())
                .password(usuario.getClave())
                .roles(nombresRoles.toArray(new String[0]))
                .build();
    }
}

