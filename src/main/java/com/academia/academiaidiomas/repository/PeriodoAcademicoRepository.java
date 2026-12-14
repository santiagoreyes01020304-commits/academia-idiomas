package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.PeriodoAcademico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PeriodoAcademicoRepository extends JpaRepository<PeriodoAcademico, Integer> {

    List<PeriodoAcademico> findByAcademia_IdAcademiaOrderByFechaInicioDesc(Integer idAcademia);

    Optional<PeriodoAcademico> findByIdPeriodoAndAcademia_IdAcademia(Integer idPeriodo, Integer idAcademia);

    List<PeriodoAcademico> findByAcademia_IdAcademiaAndEstado(Integer idAcademia, String estado);

    boolean existsByAcademia_IdAcademiaAndNombreIgnoreCase(Integer idAcademia, String nombre);
}
