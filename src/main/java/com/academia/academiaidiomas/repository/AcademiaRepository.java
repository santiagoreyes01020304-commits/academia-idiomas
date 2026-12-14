
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.entity.Academia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AcademiaRepository extends JpaRepository<Academia, Integer> {

    @Query(value = """
            SELECT CAST(Estado AS INT)
            FROM dbo.Academias
            WHERE IdAcademia = :id
            """, nativeQuery = true)
    Integer consultarEstadoReal(@Param("id") Integer id);
}
