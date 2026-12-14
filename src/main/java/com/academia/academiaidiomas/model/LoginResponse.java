package com.academia.academiaidiomas.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {

    private String mensaje;
    private String correo;
    private String rol;
    private String token;
    private boolean plataforma;
}