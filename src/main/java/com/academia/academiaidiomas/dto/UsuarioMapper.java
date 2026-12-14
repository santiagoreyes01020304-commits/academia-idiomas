
package com.academia.academiaidiomas.dto;

import com.academia.academiaidiomas.model.Usuario;

public class UsuarioMapper {

    public static UsuarioResponse convertirAResponse(Usuario usuario) {

        return new UsuarioResponse(
                usuario.getIdUsuario(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getEstado(),
                usuario.getFechaRegistro(),
                usuario.getRol() != null
                        ? usuario.getRol().getIdRol() : null,
                usuario.getRol() != null
                        ? usuario.getRol().getNombre() : null,
                usuario.getAcademia() != null
                        ? usuario.getAcademia().getIdAcademia() : null,
                usuario.getAcademia() != null
                        ? usuario.getAcademia().getNombreAcademia() : null
        );
    }
}
