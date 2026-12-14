package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.RecuperacionContrasena;
import com.academia.academiaidiomas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecuperacionContrasenaRepository
        extends JpaRepository<RecuperacionContrasena, Integer> {

    Optional<RecuperacionContrasena> findByToken(String token);

    Optional<RecuperacionContrasena> findByTokenAndUsadoFalse(String token);

    Optional<RecuperacionContrasena> findByUsuarioAndUsadoFalse(Usuario usuario);
}

