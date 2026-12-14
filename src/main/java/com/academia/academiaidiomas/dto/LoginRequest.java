package com.academia.academiaidiomas.dto;

import lombok.Data;

@Data
public class LoginRequest {

    private String correo;
    private String clave;
}