package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.MetodoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, Integer> {

    List<MetodoPago> findByAcademia_IdAcademiaOrderByNombreAsc(Integer idAcademia);

    List<MetodoPago> findByAcademia_IdAcademiaAndActivoTrueOrderByNombreAsc(Integer idAcademia);

    Optional<MetodoPago> findByIdMetodoPagoAndAcademia_IdAcademia(Integer idMetodoPago, Integer idAcademia);

    Optional<MetodoPago> findByAcademia_IdAcademiaAndNombreIgnoreCase(Integer idAcademia, String nombre);
}
