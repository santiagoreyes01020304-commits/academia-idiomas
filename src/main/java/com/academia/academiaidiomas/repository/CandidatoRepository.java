
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Candidato;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CandidatoRepository
        extends JpaRepository<Candidato, Integer> {

    // Listar candidatos de una academia cargando también su idioma.
    @EntityGraph(attributePaths = {"idioma"})
    List<Candidato> findAllByAcademia_IdAcademia(Integer idAcademia);

    // Buscar candidato dentro de su academia cargando su idioma.
    @EntityGraph(attributePaths = {"idioma"})
    Optional<Candidato> findByIdCandidatoAndAcademia_IdAcademia(
            Integer idCandidato,
            Integer idAcademia
    );

    // Comprobar correo duplicado dentro de una academia.
    boolean existsByCorreoIgnoreCaseAndAcademia_IdAcademia(
            String correo,
            Integer idAcademia
    );

    // Buscar correo dentro de una academia.
    Optional<Candidato> findByCorreoIgnoreCaseAndAcademia_IdAcademia(
            String correo,
            Integer idAcademia
    );
}
