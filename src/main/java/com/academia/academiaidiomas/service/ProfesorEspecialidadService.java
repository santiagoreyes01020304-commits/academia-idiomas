
package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Profesor;
import com.academia.academiaidiomas.model.ProfesorEspecialidad;
import com.academia.academiaidiomas.repository.ProfesorEspecialidadRepository;
import com.academia.academiaidiomas.repository.ProfesorRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
@Service
@Transactional
public class ProfesorEspecialidadService {

    private final ProfesorEspecialidadRepository especialidadRepository;
    private final ProfesorRepository profesorRepository;
    private final AcademiaContextService academiaContextService;

    public ProfesorEspecialidadService(
            ProfesorEspecialidadRepository especialidadRepository,
            ProfesorRepository profesorRepository,
            AcademiaContextService academiaContextService) {

        this.especialidadRepository = especialidadRepository;
        this.profesorRepository = profesorRepository;
        this.academiaContextService = academiaContextService;
    }

    // Listar especialidades de un profesor.
    @Transactional(readOnly = true)
    public List<ProfesorEspecialidad> listarPorProfesor(Integer idProfesor) {

        var contexto = academiaContextService.obtenerContextoActual();
        validarAdministrador(contexto.roles());

        verificarProfesor(idProfesor, contexto.academia().getIdAcademia());

        return especialidadRepository
                .findByProfesor_IdProfesorAndProfesor_Academia_IdAcademia(
                        idProfesor,
                        contexto.academia().getIdAcademia()
                );
    }

    // Listar únicamente especialidades activas.
    @Transactional(readOnly = true)
    public List<ProfesorEspecialidad> listarActivasPorProfesor(
            Integer idProfesor) {

        var contexto = academiaContextService.obtenerContextoActual();
        validarAdministrador(contexto.roles());

        verificarProfesor(idProfesor, contexto.academia().getIdAcademia());

        return especialidadRepository
                .findByProfesor_IdProfesorAndProfesor_Academia_IdAcademiaAndEstadoTrue(
                        idProfesor,
                        contexto.academia().getIdAcademia()
                );
    }

    // Registrar una especialidad.
    public ProfesorEspecialidad guardar(
            Integer idProfesor,
            ProfesorEspecialidad datos) {

        var contexto = academiaContextService.obtenerContextoActual();
        validarAdministrador(contexto.roles());

        Integer idAcademia = contexto.academia().getIdAcademia();

        Profesor profesor = verificarProfesor(idProfesor, idAcademia);

        String nombre = normalizarNombre(datos.getNombreEspecialidad());

        boolean existe = especialidadRepository
                .existsByProfesor_IdProfesorAndProfesor_Academia_IdAcademiaAndNombreEspecialidadIgnoreCase(
                        idProfesor,
                        idAcademia,
                        nombre
                );

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta especialidad ya está registrada para el profesor"
            );
        }

        ProfesorEspecialidad especialidad = new ProfesorEspecialidad();
        especialidad.setProfesor(profesor);
        especialidad.setNombreEspecialidad(nombre);
        especialidad.setEstado(true);

        return especialidadRepository.save(especialidad);
    }

    // Actualizar una especialidad.
    public ProfesorEspecialidad actualizar(
            Integer idEspecialidad,
            ProfesorEspecialidad datos) {

        var contexto = academiaContextService.obtenerContextoActual();
        validarAdministrador(contexto.roles());

        Integer idAcademia = contexto.academia().getIdAcademia();

        ProfesorEspecialidad existente = especialidadRepository
                .findByIdProfesorEspecialidadAndProfesor_Academia_IdAcademia(
                        idEspecialidad,
                        idAcademia
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Especialidad no encontrada en esta academia"
                ));

        String nombre = normalizarNombre(datos.getNombreEspecialidad());

        boolean duplicada = especialidadRepository
                .existsByProfesor_IdProfesorAndProfesor_Academia_IdAcademiaAndNombreEspecialidadIgnoreCase(
                        existente.getProfesor().getIdProfesor(),
                        idAcademia,
                        nombre
                );

        if (duplicada && !existente.getNombreEspecialidad().equalsIgnoreCase(nombre)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El profesor ya tiene registrada esta especialidad"
            );
        }

        existente.setNombreEspecialidad(nombre);

        return especialidadRepository.save(existente);
    }

    // Desactivar una especialidad sin eliminar el registro.
    public void desactivar(Integer idEspecialidad) {

        var contexto = academiaContextService.obtenerContextoActual();
        validarAdministrador(contexto.roles());

        ProfesorEspecialidad existente = especialidadRepository
                .findByIdProfesorEspecialidadAndProfesor_Academia_IdAcademia(
                        idEspecialidad,
                        contexto.academia().getIdAcademia()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Especialidad no encontrada en esta academia"
                ));

        existente.setEstado(false);

        especialidadRepository.save(existente);
    }

    // Verificar que el profesor pertenece a la academia activa.
    private Profesor verificarProfesor(
            Integer idProfesor,
            Integer idAcademia) {

        return profesorRepository
                .findByIdProfesorAndAcademia_IdAcademia(
                        idProfesor,
                        idAcademia
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Profesor no encontrado en esta academia"
                ));
    }

    // Validar permisos administrativos.
    private void validarAdministrador(java.util.Set<String> roles) {

        if (!roles.contains("ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para gestionar especialidades"
            );
        }
    }

    // Validar y normalizar el nombre.
    private String normalizarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la especialidad es obligatorio"
            );
        }

        String resultado = nombre.trim().replaceAll("\\s+", " ");

        if (resultado.length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La especialidad no puede superar 150 caracteres"
            );
        }

        return resultado;
    }
}
