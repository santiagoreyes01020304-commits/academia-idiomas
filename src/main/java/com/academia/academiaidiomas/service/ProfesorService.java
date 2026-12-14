
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Profesor;
import com.academia.academiaidiomas.repository.ProfesorRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ProfesorService {

    private final ProfesorRepository profesorRepository;
    private final AcademiaContextService academiaContextService;

    public ProfesorService(
            ProfesorRepository profesorRepository,
            AcademiaContextService academiaContextService) {

        this.profesorRepository = profesorRepository;
        this.academiaContextService = academiaContextService;
    }

    // Listar profesores de la academia activa.
    @Transactional(readOnly = true)
    public List<Profesor> listarProfesores() {

        var contexto = academiaContextService.obtenerContextoActual();

        validarAdministrador(contexto.roles());

        return profesorRepository.findByAcademia_IdAcademia(
                contexto.academia().getIdAcademia()
        );
    }

    // Buscar profesor dentro de la academia activa.
    @Transactional(readOnly = true)
    public Profesor buscarPorId(Integer id) {

        var contexto = academiaContextService.obtenerContextoActual();

        validarAdministrador(contexto.roles());

        return profesorRepository
                .findByIdProfesorAndAcademia_IdAcademia(
                        id,
                        contexto.academia().getIdAcademia()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profesor no encontrado en esta academia"
                ));
    }

    // Registrar profesor en la academia activa.
    public Profesor guardarProfesor(Profesor profesor) {

        var contexto = academiaContextService.obtenerContextoActual();

        validarAdministrador(contexto.roles());

        if (profesor.getIdUsuario() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe especificar el usuario del profesor"
            );
        }

        Integer idAcademia = contexto.academia().getIdAcademia();

        if (profesorRepository.existsByIdUsuarioAndAcademia_IdAcademia(
                profesor.getIdUsuario(),
                idAcademia)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El usuario ya tiene un expediente en esta academia"
            );
        }

        // La academia siempre procede del contexto autenticado.
        profesor.setAcademia(contexto.academia());

        return profesorRepository.save(profesor);
    }

    // Actualizar profesor sin permitir cambiar su academia.
    public Profesor actualizarProfesor(Integer id, Profesor datos) {

        var contexto = academiaContextService.obtenerContextoActual();

        validarAdministrador(contexto.roles());

        Profesor existente = profesorRepository
                .findByIdProfesorAndAcademia_IdAcademia(
                        id,
                        contexto.academia().getIdAcademia()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profesor no encontrado en esta academia"
                ));

        existente.setIdUsuario(datos.getIdUsuario());
        existente.setEspecialidad(datos.getEspecialidad());
        existente.setTelefono(datos.getTelefono());
        existente.setDireccion(datos.getDireccion());
        existente.setFechaContratacion(datos.getFechaContratacion());
        existente.setEstado(datos.getEstado());

        return profesorRepository.save(existente);
    }

    // Desactivar profesor en lugar de eliminar físicamente su expediente.
    public void eliminarProfesor(Integer id) {

        var contexto = academiaContextService.obtenerContextoActual();

        validarAdministrador(contexto.roles());

        Profesor existente = profesorRepository
                .findByIdProfesorAndAcademia_IdAcademia(
                        id,
                        contexto.academia().getIdAcademia()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profesor no encontrado en esta academia"
                ));

        existente.setEstado(false);

        profesorRepository.save(existente);
    }

    private void validarAdministrador(java.util.Set<String> roles) {

        if (!roles.contains("ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos de administrador en esta academia"
            );
        }
    }
}
