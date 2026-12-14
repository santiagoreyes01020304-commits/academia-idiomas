
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.UsuarioRol;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UsuarioRolRepository extends JpaRepository<UsuarioRol, Integer> {

    @EntityGraph(attributePaths = {"rol"})
    List<UsuarioRol> findByUsuario_IdUsuarioAndAcademia_IdAcademia(
            Integer idUsuario,
            Integer idAcademia
    );

    boolean existsByUsuario_IdUsuarioAndRol_IdRolAndAcademia_IdAcademia(
            Integer idUsuario,
            Integer idRol,
            Integer idAcademia
    );
}
