package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Evaluacion;
import com.academia.academiaidiomas.repository.EvaluacionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class EvaluacionService {

    private final EvaluacionRepository evaluacionRepository;

    public EvaluacionService(EvaluacionRepository evaluacionRepository) {
        this.evaluacionRepository = evaluacionRepository;
    }

    public List<Evaluacion> listarTodas() {
        return evaluacionRepository.findAll();
    }

    public Optional<Evaluacion> buscarPorId(Integer id) {
        return evaluacionRepository.findById(id);
    }

    public Evaluacion guardar(Evaluacion evaluacion) {
        return evaluacionRepository.save(evaluacion);
    }

    public Evaluacion actualizar(Integer id, Evaluacion evaluacionActualizada) {

        return evaluacionRepository.findById(id)
                .map(evaluacion -> {

                    evaluacion.setCurso(evaluacionActualizada.getCurso());
                    evaluacion.setNombreEvaluacion(
                            evaluacionActualizada.getNombreEvaluacion()
                    );
                    evaluacion.setDescripcion(
                            evaluacionActualizada.getDescripcion()
                    );
                    evaluacion.setFechaEvaluacion(
                            evaluacionActualizada.getFechaEvaluacion()
                    );
                    evaluacion.setPorcentaje(
                            evaluacionActualizada.getPorcentaje()
                    );

                    return evaluacionRepository.save(evaluacion);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {
        evaluacionRepository.deleteById(id);
    }
}

