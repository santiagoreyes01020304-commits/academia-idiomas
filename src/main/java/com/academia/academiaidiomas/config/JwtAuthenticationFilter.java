
package com.academia.academiaidiomas.config;

import com.academia.academiaidiomas.service.JwtService;
import com.academia.academiaidiomas.service.UsuarioDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioDetailsService usuarioDetailsService) {
        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        System.out.println("PETICIÓN RECIBIDA: " + request.getRequestURI());

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            System.out.println("JWT: NO RECIBIDO");
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7);

        try {
            String correo = jwtService.extractUsername(jwt);

            System.out.println("JWT RECIBIDO: SÍ");
            System.out.println("CORREO DEL TOKEN: " + correo);

            if (correo != null &&
                    SecurityContextHolder.getContext().getAuthentication() == null) {

                UserDetails userDetails =
                        usuarioDetailsService.loadUserByUsername(correo);

                System.out.println(
                        "AUTORIDADES: " + userDetails.getAuthorities()
                );

                boolean tokenValido =
                        jwtService.isTokenValid(jwt, userDetails);

                System.out.println("JWT VÁLIDO: " + tokenValido);

                if (tokenValido) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authToken.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authToken);

                    System.out.println("AUTENTICACIÓN ESTABLECIDA");
                }
            }

        } catch (Exception e) {
            System.out.println(
                    "ERROR AL PROCESAR JWT: " + e.getMessage()
            );
        }

        filterChain.doFilter(request, response);
    }
}
