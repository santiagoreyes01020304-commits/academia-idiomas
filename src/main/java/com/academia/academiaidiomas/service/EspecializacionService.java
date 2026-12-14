package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Especializacion;
import com.academia.academiaidiomas.repository.EspecializacionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class EspecializacionService {

    private final EspecializacionRepository especializacionRepository;

    public EspecializacionService(
            EspecializacionRepository especializacionRepository) {

        this.especializacionRepository = especializacionRepository;
    }

    // Obtener todas las especializaciones
    public List<Especializacion> listarTodas() {
        return especializacionRepository.findAll();
    }

    // Buscar una especialización por ID
    public Optional<Especializacion> buscarPorId(Integer id) {
        return especializacionRepository.findById(id);
    }

    // Crear o actualizar una especialización
    public Especializacion guardar(Especializacion especializacion) {
        return especializacionRepository.save(especializacion);
    }

    // Eliminar una especialización
    public void eliminar(Integer id) {
        especializacionRepository.deleteById(id);
    }
}
