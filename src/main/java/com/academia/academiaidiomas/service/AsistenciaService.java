package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Asistencia;
import com.academia.academiaidiomas.repository.AsistenciaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AsistenciaService {

    private final AsistenciaRepository asistenciaRepository;

    public AsistenciaService(AsistenciaRepository asistenciaRepository) {
        this.asistenciaRepository = asistenciaRepository;
    }

    // Obtener todas las asistencias
    public List<Asistencia> listarTodas() {
        return asistenciaRepository.findAll();
    }

    // Buscar asistencia por ID
    public Optional<Asistencia> buscarPorId(Integer id) {
        return asistenciaRepository.findById(id);
    }

    // Crear o actualizar asistencia
    public Asistencia guardar(Asistencia asistencia) {
        return asistenciaRepository.save(asistencia);
    }

    // Eliminar asistencia
    public void eliminar(Integer id) {
        asistenciaRepository.deleteById(id);
    }
}