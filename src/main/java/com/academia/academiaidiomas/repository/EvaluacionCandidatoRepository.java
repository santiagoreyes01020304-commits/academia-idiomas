
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.EvaluacionCandidato;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvaluacionCandidatoRepository
        extends JpaRepository<EvaluacionCandidato, Integer> {

    // Método conservado para compatibilidad con el servicio actual.
    List<EvaluacionCandidato> findByCandidatoIdCandidato(
            Integer idCandidato
    );

    // Listar evaluaciones de un candidato dentro de una academia.
    List<EvaluacionCandidato>
    findByCandidato_IdCandidatoAndCandidato_Academia_IdAcademiaOrderByFechaEvaluacionDescIdEvaluacionDesc(
            Integer idCandidato,
            Integer idAcademia
    );

    // Obtener la evaluación más reciente dentro de una academia.
    Optional<EvaluacionCandidato>
    findFirstByCandidato_IdCandidatoAndCandidato_Academia_IdAcademiaOrderByFechaEvaluacionDescIdEvaluacionDesc(
            Integer idCandidato,
            Integer idAcademia
    );
}

