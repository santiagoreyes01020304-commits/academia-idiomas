
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    @Override
    @EntityGraph(attributePaths = {
            "rol",
            "academia",
            "asignacionesRoles.rol",
            "asignacionesRoles.academia"
    })
    Optional<Usuario> findById(Integer id);

    @EntityGraph(attributePaths = {
            "rol",
            "academia",
            "asignacionesRoles.rol",
            "asignacionesRoles.academia"
    })
    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    @EntityGraph(attributePaths = {
            "rol",
            "academia",
            "asignacionesRoles.rol",
            "asignacionesRoles.academia"
    })
    List<Usuario> findByAcademia_IdAcademia(Integer idAcademia);

    @EntityGraph(attributePaths = {
            "rol",
            "academia",
            "asignacionesRoles.rol",
            "asignacionesRoles.academia"
    })
    List<Usuario> findByAcademia_IdAcademiaAndEstado(
            Integer idAcademia,
            Boolean estado
    );

    boolean existsByCorreoAndAcademia_IdAcademia(
            String correo,
            Integer idAcademia
    );
}
