
package com.academia.academiaidiomas.dto;

import java.time.LocalDateTime;

public record UsuarioResponse(
        Integer idUsuario,
        String nombre,
        String apellido,
        String correo,
        Boolean estado,
        LocalDateTime fechaRegistro,
        Integer idRol,
        String nombreRol,
        Integer idAcademia,
        String nombreAcademia
) {
}

