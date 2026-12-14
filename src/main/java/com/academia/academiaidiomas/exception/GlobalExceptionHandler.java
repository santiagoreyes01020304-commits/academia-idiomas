package com.academia.academiaidiomas.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AutenticacionException.class)
    public ResponseEntity<Map<String, String>> manejarAutenticacion(
            AutenticacionException ex) {

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("mensaje", ex.getMessage()));
    }

    // Devuelve al frontend un mensaje claro para los errores de negocio
    // (por ejemplo, acceso a recursos de otra academia o datos inválidos).
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> manejarEstado(
            ResponseStatusException ex) {

        String mensaje = ex.getReason() != null
                ? ex.getReason()
                : "No fue posible completar la operación";

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(Map.of(
                        "status", ex.getStatusCode().value(),
                        "message", mensaje,
                        "mensaje", mensaje
                ));
    }

    // Validaciones de negocio lanzadas como IllegalArgumentException
    // (por ejemplo, una academia sin nombre): respuesta 400, no 500.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarDatosInvalidos(
            IllegalArgumentException ex) {

        String mensaje = ex.getMessage() != null
                ? ex.getMessage()
                : "Los datos enviados no son válidos";

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "status", HttpStatus.BAD_REQUEST.value(),
                        "message", mensaje,
                        "mensaje", mensaje
                ));
    }
}
