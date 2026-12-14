package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.RecuperacionContrasena;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.RecuperacionContrasenaRepository;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RecuperacionContrasenaService {

    private final RecuperacionContrasenaRepository recuperacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public RecuperacionContrasenaService(
            RecuperacionContrasenaRepository recuperacionRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        this.recuperacionRepository = recuperacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String solicitarRecuperacion(String correo) {

        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() ->
                        new RuntimeException("Usuario no encontrado"));

        // Desactivar tokens anteriores
        recuperacionRepository.findByUsuarioAndUsadoFalse(usuario)
                .ifPresent(recuperacion -> {
                    recuperacion.setUsado(true);
                    recuperacion.setEstado("USADO");
                    recuperacionRepository.save(recuperacion);
                });

        // Generar nuevo token
        String token = UUID.randomUUID().toString();

        RecuperacionContrasena recuperacion = new RecuperacionContrasena();

        recuperacion.setUsuario(usuario);
        recuperacion.setToken(token);
        recuperacion.setFechaCreacion(LocalDateTime.now());
        recuperacion.setFechaExpiracion(
                LocalDateTime.now().plusMinutes(30)
        );
        recuperacion.setUsado(false);
        recuperacion.setEstado("ACTIVO");

        recuperacionRepository.save(recuperacion);

        return token;
    }

    public void cambiarContrasena(String token, String nuevaContrasena) {

        RecuperacionContrasena recuperacion =
                recuperacionRepository.findByTokenAndUsadoFalse(token)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Token invalido o ya utilizado"));

        // Verificar expiracion
        if (LocalDateTime.now()
                .isAfter(recuperacion.getFechaExpiracion())) {

            recuperacion.setEstado("EXPIRADO");
            recuperacionRepository.save(recuperacion);

            throw new RuntimeException("El token ha expirado");
        }

        Usuario usuario = recuperacion.getUsuario();

        // Encriptar la nueva contrasena
        usuario.setClave(passwordEncoder.encode(nuevaContrasena));

        usuarioRepository.save(usuario);

        // Marcar token como utilizado
        recuperacion.setUsado(true);
        recuperacion.setEstado("USADO");

        recuperacionRepository.save(recuperacion);
    }
}