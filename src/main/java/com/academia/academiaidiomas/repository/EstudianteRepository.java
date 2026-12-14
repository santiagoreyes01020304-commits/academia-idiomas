package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Estudiante;
import com.academia.academiaidiomas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

    @Query("""
        SELECT e
        FROM Estudiante e, Usuario u
        WHERE e.idUsuario = u.idUsuario
          AND u.academia.idAcademia = :idAcademia
        ORDER BY e.idEstudiante DESC
    """)
    List<Estudiante> listarPorAcademia(
            @Param("idAcademia") Integer idAcademia
    );

    @Query("""
        SELECT e
        FROM Estudiante e, Usuario u
        WHERE e.idUsuario = u.idUsuario
          AND e.idEstudiante = :idEstudiante
          AND u.academia.idAcademia = :idAcademia
    """)
    Optional<Estudiante> buscarPorIdYAcademia(
            @Param("idEstudiante") Integer idEstudiante,
            @Param("idAcademia") Integer idAcademia
    );

    boolean existsByIdUsuario(Integer idUsuario);

    Optional<Estudiante> findByIdUsuario(Integer idUsuario);
}
