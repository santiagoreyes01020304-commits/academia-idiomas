package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.AulaVirtual;
import com.academia.academiaidiomas.repository.AulaVirtualRepository;
import com.academia.academiaidiomas.repository.CursoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class AulaVirtualService {

    private final AulaVirtualRepository aulaVirtualRepository;
    private final CursoRepository cursoRepository;
    private final AcademiaContextService academiaContextService;

    public AulaVirtualService(
            AulaVirtualRepository aulaVirtualRepository,
            CursoRepository cursoRepository,
            AcademiaContextService academiaContextService) {

        this.aulaVirtualRepository = aulaVirtualRepository;
        this.cursoRepository = cursoRepository;
        this.academiaContextService = academiaContextService;
    }

    private Integer academiaActual() {
        return academiaContextService.obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    // El curso del aula debe pertenecer a la academia del usuario.
    private void resolverCurso(AulaVirtual aula, Integer idAcademia) {

        if (aula.getCurso() == null || aula.getCurso().getIdCurso() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el curso del aula"
            );
        }

        aula.setCurso(
                cursoRepository.findByIdCursoAndAcademia_IdAcademia(
                                aula.getCurso().getIdCurso(),
                                idAcademia)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "El curso no pertenece a esta academia"
                        ))
        );
    }

    // Listar las aulas virtuales de la academia
    @Transactional(readOnly = true)
    public List<AulaVirtual> listarTodas() {
        return aulaVirtualRepository
                .findByCurso_Academia_IdAcademiaOrderByIdAulaDesc(academiaActual());
    }

    // Buscar aula por ID dentro de la academia
    @Transactional(readOnly = true)
    public Optional<AulaVirtual> buscarPorId(Integer id) {
        return aulaVirtualRepository
                .findByIdAulaAndCurso_Academia_IdAcademia(id, academiaActual());
    }

    // Buscar aulas de un curso de la academia
    @Transactional(readOnly = true)
    public List<AulaVirtual> buscarPorCurso(Integer idCurso) {
        return aulaVirtualRepository
                .findByCurso_IdCursoAndCurso_Academia_IdAcademia(
                        idCurso,
                        academiaActual());
    }

    // Crear aula
    public AulaVirtual guardar(AulaVirtual aulaVirtual) {

        resolverCurso(aulaVirtual, academiaActual());

        aulaVirtual.setIdAula(null);

        if (aulaVirtual.getFechaCreacion() == null) {
            aulaVirtual.setFechaCreacion(LocalDateTime.now());
        }

        if (aulaVirtual.getEstado() == null) {
            aulaVirtual.setEstado(true);
        }

        return aulaVirtualRepository.save(aulaVirtual);
    }

    // Actualizar aula (el controlador ya verificó que existe en la academia)
    public AulaVirtual actualizar(AulaVirtual aulaVirtual) {

        resolverCurso(aulaVirtual, academiaActual());

        if (aulaVirtual.getFechaCreacion() == null) {
            aulaVirtual.setFechaCreacion(LocalDateTime.now());
        }

        return aulaVirtualRepository.save(aulaVirtual);
    }

    // Eliminar aula
    public void eliminar(Integer id) {

        AulaVirtual aula = aulaVirtualRepository
                .findByIdAulaAndCurso_Academia_IdAcademia(id, academiaActual())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula no encontrada en esta academia"
                ));

        aulaVirtualRepository.delete(aula);
    }
}
