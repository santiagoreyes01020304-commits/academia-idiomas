package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Matricula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatriculaRepository extends JpaRepository<Matricula, Integer> {

    // Matrículas de los cursos de una academia.
    List<Matricula> findByCurso_Academia_IdAcademiaOrderByIdMatriculaDesc(
            Integer idAcademia
    );

    // Matrícula por su identificador dentro de una academia.
    Optional<Matricula> findByIdMatriculaAndCurso_Academia_IdAcademia(
            Integer idMatricula,
            Integer idAcademia
    );

    // Evita inscribir dos veces al mismo estudiante en un curso.
    boolean existsByEstudiante_IdEstudianteAndCurso_IdCurso(
            Integer idEstudiante,
            Integer idCurso
    );
}
