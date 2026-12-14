package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.service.RecuperacionContrasenaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recuperacion-contrasena")
public class RecuperacionContrasenaController {

    private final RecuperacionContrasenaService recuperacionService;

    public RecuperacionContrasenaController(
            RecuperacionContrasenaService recuperacionService) {

        this.recuperacionService = recuperacionService;
    }

    @PostMapping("/solicitar")
    public ResponseEntity<?> solicitarRecuperacion(
            @RequestParam String correo) {

        try {

            String token =
                    recuperacionService.solicitarRecuperacion(correo);

            return ResponseEntity.ok(
                    new RecuperacionResponse(
                            "Solicitud de recuperacion creada",
                            token
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    @PostMapping("/cambiar")
    public ResponseEntity<?> cambiarContrasena(
            @RequestParam String token,
            @RequestParam String nuevaContrasena) {

        try {

            recuperacionService.cambiarContrasena(
                    token,
                    nuevaContrasena
            );

            return ResponseEntity.ok(
                    "Contrasena actualizada correctamente"
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    public static class RecuperacionResponse {

        private String mensaje;
        private String token;

        public RecuperacionResponse(
                String mensaje,
                String token) {

            this.mensaje = mensaje;
            this.token = token;
        }

        public String getMensaje() {
            return mensaje;
        }

        public String getToken() {
            return token;
        }
    }
}
