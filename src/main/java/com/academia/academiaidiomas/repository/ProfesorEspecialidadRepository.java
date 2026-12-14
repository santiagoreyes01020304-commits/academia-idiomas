
package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.ProfesorEspecialidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProfesorEspecialidadRepository
        extends JpaRepository<ProfesorEspecialidad, Integer> {

    // Listar especialidades de un profesor dentro de una academia.
    List<ProfesorEspecialidad>
    findByProfesor_IdProfesorAndProfesor_Academia_IdAcademia(
            Integer idProfesor,
            Integer idAcademia
    );

    // Listar únicamente especialidades activas.
    List<ProfesorEspecialidad>
    findByProfesor_IdProfesorAndProfesor_Academia_IdAcademiaAndEstadoTrue(
            Integer idProfesor,
            Integer idAcademia
    );

    // Buscar una especialidad específica dentro de la academia.
    Optional<ProfesorEspecialidad>
    findByIdProfesorEspecialidadAndProfesor_Academia_IdAcademia(
            Integer idProfesorEspecialidad,
            Integer idAcademia
    );

    // Comprobar si ya existe una especialidad para ese profesor.
    boolean existsByProfesor_IdProfesorAndProfesor_Academia_IdAcademiaAndNombreEspecialidadIgnoreCase(
            Integer idProfesor,
            Integer idAcademia,
            String nombreEspecialidad
    );
}

