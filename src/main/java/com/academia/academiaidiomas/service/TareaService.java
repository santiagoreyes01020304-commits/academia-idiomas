package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Tarea;
import com.academia.academiaidiomas.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TareaService {

    private final TareaRepository tareaRepository;

    public TareaService(TareaRepository tareaRepository) {
        this.tareaRepository = tareaRepository;
    }

    public List<Tarea> listarTodas() {
        return tareaRepository.findAll();
    }

    public Optional<Tarea> buscarPorId(Integer id) {
        return tareaRepository.findById(id);
    }

    public Tarea guardar(Tarea tarea) {
        return tareaRepository.save(tarea);
    }

    public Tarea actualizar(Integer id, Tarea tareaActualizada) {

        return tareaRepository.findById(id)
                .map(tarea -> {

                    tarea.setCurso(tareaActualizada.getCurso());
                    tarea.setTitulo(tareaActualizada.getTitulo());
                    tarea.setDescripcion(tareaActualizada.getDescripcion());
                    tarea.setFechaAsignacion(
                            tareaActualizada.getFechaAsignacion()
                    );
                    tarea.setFechaEntrega(
                            tareaActualizada.getFechaEntrega()
                    );
                    tarea.setEstado(tareaActualizada.getEstado());

                    return tareaRepository.save(tarea);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {
        tareaRepository.deleteById(id);
    }
}

