package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.AulaVirtual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AulaVirtualRepository extends JpaRepository<AulaVirtual, Integer> {

    List<AulaVirtual> findByCurso_IdCurso(Integer idCurso);

    // Aulas de los cursos de una academia.
    List<AulaVirtual> findByCurso_Academia_IdAcademiaOrderByIdAulaDesc(
            Integer idAcademia
    );

    Optional<AulaVirtual> findByIdAulaAndCurso_Academia_IdAcademia(
            Integer idAula,
            Integer idAcademia
    );

    List<AulaVirtual> findByCurso_IdCursoAndCurso_Academia_IdAcademia(
            Integer idCurso,
            Integer idAcademia
    );
}
