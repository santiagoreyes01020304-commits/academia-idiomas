
package com.academia.academiaidiomas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.List;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // Orígenes permitidos: el frontend local y, en la nube, los indicados en APP_ORIGENES
        // (separados por comas). Si la aplicación se sirve desde el mismo dominio, no hace falta.
        java.util.List<String> origenes = new java.util.ArrayList<>(List.of("http://localhost:4200"));
        String extra = System.getenv("APP_ORIGENES");
        if (extra != null) for (String o : extra.split(",")) if (!o.isBlank()) origenes.add(o.trim());
        configuration.setAllowedOrigins(origenes);

        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
        );

        configuration.setAllowedHeaders(
                List.of("Authorization", "Content-Type")
        );

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Sin token o con un token inválido: 401 (no autenticado).
                // Autenticado pero sin permiso: 403 (comportamiento por defecto).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/api/auth/**",
                                "/api/recuperacion-contrasena/**",
                                "/api/publico/**",
                                "/error"
                        ).permitAll()

                        // La secretaría consulta usuarios y roles, y registra estudiantes
                        // (UsuarioService limita a la secretaría a crear cuentas ESTUDIANTE).
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/**", "/api/roles/**")
                        .hasAnyRole("ADMIN", "SECRETARIA")

                        // Los roles son globales: solo la plataforma los crea o elimina.
                        .requestMatchers("/api/roles/**").hasRole("PLATAFORMA")

                        // Academias: el ADMIN solo ve y edita la suya (AcademiaService);
                        // registrar, activar o desactivar academias es exclusivo de PLATAFORMA.
                        .requestMatchers("/api/academias/**").hasAnyRole("ADMIN", "PLATAFORMA")
                        .requestMatchers(HttpMethod.POST, "/api/usuarios")
                        .hasAnyRole("ADMIN", "SECRETARIA")

                        // Solo un administrador aprueba a un candidato como profesor.
                        .requestMatchers("/api/candidatos/*/convertir-profesor")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                "/api/usuarios/**",
                                "/api/mantenimiento/**",
                                "/api/suscripcion/**",
                                // Endpoints antiguos sin filtro por academia: sustituidos por /api/seguimiento.
                                "/api/calificaciones/**",
                                "/api/asistencias/**",
                                "/api/evaluaciones/**"
                        ).hasRole("ADMIN")

                        // Datos administrativos y financieros: administración y secretaría.
                        .requestMatchers(
                                "/api/estudiantes/**",
                                "/api/matriculas/**",
                                "/api/pagos/**",
                                "/api/candidatos/**",
                                "/api/evaluaciones-candidato/**",
                                "/api/reportes/**"
                        ).hasAnyRole("ADMIN", "SECRETARIA")

                        // AptiaDoc AI: cuotas de todas las academias solo para la plataforma;
                        // consumo y prueba para administración; el estado, para cualquier usuario.
                        .requestMatchers("/api/aptiadoc/consumo/academias/**").hasRole("PLATAFORMA")
                        .requestMatchers("/api/aptiadoc/consumo/**", "/api/aptiadoc/prueba")
                        .hasAnyRole("ADMIN", "PLATAFORMA")
                        .requestMatchers("/api/aptiadoc/configuracion").hasRole("ADMIN")
                        .requestMatchers("/api/aptiadoc/conocimiento/**", "/api/aptiadoc/conocimiento")
                        .hasAnyRole("ADMIN", "PLATAFORMA")

                        .requestMatchers("/api/portal/**").hasRole("ESTUDIANTE")

                        // Archivos de la aplicación Angular (solo cuando el backend la sirve, en la nube):
                        // todo lo que no es /api es contenido público; la API sigue protegida.
                        .requestMatchers(req -> !req.getRequestURI().startsWith("/api/")).permitAll()

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}

