package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    // Eventos registrados por usuarios de una academia, del más reciente al más antiguo.
    List<Auditoria> findByUsuario_Academia_IdAcademiaOrderByFechaHoraDesc(
            Integer idAcademia
    );
}
