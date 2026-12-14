package com.academia.academiaidiomas.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    // Si no se define JWT_SECRET (desarrollo local), se genera una clave aleatoria al arrancar.
    // Los tokens dejan de valer al reiniciar el servidor, pero ninguna clave queda escrita en el codigo.
    private static final SecretKey CLAVE_ALEATORIA = Jwts.SIG.HS256.key().build();

    // Vigencia del token: 60 minutos (diseño de la sección 3.6.1)
    private static final long EXPIRATION_TIME =
            1000 * 60 * 60;

    // Obtener la clave para firmar y validar el token
    private SecretKey getSigningKey() {

        // La clave se toma de la variable de entorno JWT_SECRET (configuración de Azure).
        String desdeEntorno = System.getenv("JWT_SECRET");
        if (desdeEntorno == null || desdeEntorno.length() < 32) {
            return CLAVE_ALEATORIA;
        }
        return Keys.hmacShaKeyFor(
                desdeEntorno.getBytes(StandardCharsets.UTF_8)
        );
    }

    // Generar JWT
    public String generateToken(UserDetails userDetails) {

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(new Date())
                .expiration(
                        new Date(
                                System.currentTimeMillis()
                                        + EXPIRATION_TIME
                        )
                )
                .signWith(getSigningKey())
                .compact();
    }

    // Extraer el usuario/correo desde el JWT
    public String extractUsername(String token) {

        return extractAllClaims(token).getSubject();
    }

    // Validar el JWT
    public boolean isTokenValid(
            String token,
            UserDetails userDetails) {

        final String username = extractUsername(token);

        return username.equals(userDetails.getUsername())
                && !isTokenExpired(token);
    }

    // Verificar si el token está expirado
    private boolean isTokenExpired(String token) {

        return extractExpiration(token)
                .before(new Date());
    }

    // Obtener fecha de expiración
    private Date extractExpiration(String token) {

        return extractAllClaims(token).getExpiration();
    }

    // Obtener todos los datos del JWT
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}