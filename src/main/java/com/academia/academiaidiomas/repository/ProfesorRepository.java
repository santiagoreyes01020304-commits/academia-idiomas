
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProfesorRepository extends JpaRepository<Profesor, Integer> {

    // Listar profesores pertenecientes a una academia.
    List<Profesor> findByAcademia_IdAcademia(Integer idAcademia);

    // Buscar un profesor por su identificador dentro de una academia.
    Optional<Profesor> findByIdProfesorAndAcademia_IdAcademia(
            Integer idProfesor,
            Integer idAcademia
    );

    // Buscar el expediente de un usuario dentro de una academia.
    Optional<Profesor> findByIdUsuarioAndAcademia_IdAcademia(
            Integer idUsuario,
            Integer idAcademia
    );

    // Comprobar si un usuario ya tiene expediente en esa academia.
    boolean existsByIdUsuarioAndAcademia_IdAcademia(
            Integer idUsuario,
            Integer idAcademia
    );
}
