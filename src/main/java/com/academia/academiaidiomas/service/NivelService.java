package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Nivel;
import com.academia.academiaidiomas.repository.NivelRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class NivelService {

    private final NivelRepository nivelRepository;

    public NivelService(NivelRepository nivelRepository) {
        this.nivelRepository = nivelRepository;
    }

    // Obtener todos los niveles
    public List<Nivel> listarTodos() {
        return nivelRepository.findAll();
    }

    // Obtener un nivel por ID
    public Optional<Nivel> buscarPorId(Integer id) {
        return nivelRepository.findById(id);
    }

    // Crear o actualizar un nivel
    public Nivel guardar(Nivel nivel) {
        return nivelRepository.save(nivel);
    }

    // Eliminar un nivel
    public void eliminar(Integer id) {
        nivelRepository.deleteById(id);
    }
}
