package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    // Pagos de los estudiantes que pertenecen a una academia.
    @Query("""
        SELECT p
        FROM Pago p, Usuario u
        WHERE p.estudiante.idUsuario = u.idUsuario
          AND u.academia.idAcademia = :idAcademia
        ORDER BY p.idPago DESC
    """)
    List<Pago> listarPorAcademia(@Param("idAcademia") Integer idAcademia);

    // Pago por su identificador dentro de una academia.
    @Query("""
        SELECT p
        FROM Pago p, Usuario u
        WHERE p.estudiante.idUsuario = u.idUsuario
          AND p.idPago = :idPago
          AND u.academia.idAcademia = :idAcademia
    """)
    Optional<Pago> buscarPorIdYAcademia(
            @Param("idPago") Integer idPago,
            @Param("idAcademia") Integer idAcademia
    );
}
