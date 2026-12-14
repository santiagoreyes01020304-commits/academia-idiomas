package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.ConceptoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConceptoPagoRepository extends JpaRepository<ConceptoPago, Integer> {

    List<ConceptoPago> findByAcademia_IdAcademiaOrderByNombreAsc(Integer idAcademia);

    Optional<ConceptoPago> findByIdConceptoAndAcademia_IdAcademia(Integer idConcepto, Integer idAcademia);

    Optional<ConceptoPago> findByAcademia_IdAcademiaAndNombreIgnoreCase(Integer idAcademia, String nombre);
}
