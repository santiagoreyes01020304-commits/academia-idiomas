
package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.dto.LoginRequest;
import com.academia.academiaidiomas.model.LoginResponse;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.UsuarioRepository;
import com.academia.academiaidiomas.service.AuditoriaService;
import com.academia.academiaidiomas.service.JwtService;
import com.academia.academiaidiomas.service.UsuarioDetailsService;
import com.academia.academiaidiomas.exception.AutenticacionException;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;
    private final AuditoriaService auditoriaService;

    public AuthController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UsuarioDetailsService usuarioDetailsService,
            AuditoriaService auditoriaService) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
        this.auditoriaService = auditoriaService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        // Mismo mensaje para usuario inexistente o clave incorrecta:
        // así no se revela qué correos están registrados.
        Usuario usuario = usuarioRepository
                .findByCorreo(request.getCorreo())
                .orElseThrow(() ->
                        new AutenticacionException("Credenciales incorrectas")
                );

        if (request.getClave() == null
                || !passwordEncoder.matches(
                request.getClave(),
                usuario.getClave())) {

            auditoriaService.registrar(
                    usuario,
                    "LOGIN_FALLIDO",
                    "AUTENTICACION",
                    "Intento de inicio de sesión con clave incorrecta",
                    httpRequest.getRemoteAddr()
            );

            throw new AutenticacionException("Credenciales incorrectas");
        }

        UserDetails userDetails =
                usuarioDetailsService.loadUserByUsername(
                        request.getCorreo()
                );

        String token =
                jwtService.generateToken(userDetails);

        String direccionIP = httpRequest.getRemoteAddr();

        auditoriaService.registrar(
                usuario,
                "LOGIN",
                "AUTENTICACION",
                "Inicio de sesión exitoso",
                direccionIP
        );

        boolean plataforma = userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PLATAFORMA".equals(a.getAuthority()));

        return new LoginResponse(
                "Login exitoso",
                usuario.getCorreo(),
                usuario.getRol().getNombre(),
                token,
                plataforma
        );
    }
}
