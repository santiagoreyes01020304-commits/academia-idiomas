package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Curso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CursoRepository extends JpaRepository<Curso, Integer> {

    // Cursos pertenecientes a una academia.
    List<Curso> findByAcademia_IdAcademiaOrderByIdCursoDesc(Integer idAcademia);

    // Curso por su identificador dentro de una academia.
    Optional<Curso> findByIdCursoAndAcademia_IdAcademia(
            Integer idCurso,
            Integer idAcademia
    );

    long countByAcademia_IdAcademia(Integer idAcademia);
}
