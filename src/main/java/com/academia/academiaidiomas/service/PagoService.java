package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Matricula;
import com.academia.academiaidiomas.model.Pago;
import com.academia.academiaidiomas.repository.EstudianteRepository;
import com.academia.academiaidiomas.repository.MatriculaRepository;
import com.academia.academiaidiomas.repository.PagoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class PagoService {

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of("PENDIENTE", "PAGADO", "VENCIDO", "ANULADO");

    private final PagoRepository pagoRepository;
    private final EstudianteRepository estudianteRepository;
    private final MatriculaRepository matriculaRepository;
    private final AcademiaContextService academiaContextService;

    public PagoService(
            PagoRepository pagoRepository,
            EstudianteRepository estudianteRepository,
            MatriculaRepository matriculaRepository,
            AcademiaContextService academiaContextService) {

        this.pagoRepository = pagoRepository;
        this.estudianteRepository = estudianteRepository;
        this.matriculaRepository = matriculaRepository;
        this.academiaContextService = academiaContextService;
    }

    private Integer academiaActual() {
        return academiaContextService.obtenerContextoActual()
                .academia()
                .getIdAcademia();
    }

    @Transactional(readOnly = true)
    public List<Pago> listarTodos() {
        return pagoRepository.listarPorAcademia(academiaActual());
    }

    @Transactional(readOnly = true)
    public Optional<Pago> buscarPorId(Integer id) {
        return pagoRepository.buscarPorIdYAcademia(id, academiaActual());
    }

    // Registra o actualiza un pago validando que todo pertenezca a la academia.
    public Pago guardar(Pago pago) {

        Integer idAcademia = academiaActual();

        if (pago.getIdPago() != null
                && pagoRepository.buscarPorIdYAcademia(
                pago.getIdPago(), idAcademia).isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pago no encontrado en esta academia"
            );
        }

        if (pago.getEstudiante() == null
                || pago.getEstudiante().getIdEstudiante() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el estudiante"
            );
        }

        pago.setEstudiante(
                estudianteRepository.buscarPorIdYAcademia(
                                pago.getEstudiante().getIdEstudiante(),
                                idAcademia)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "El estudiante no pertenece a esta academia"
                        ))
        );

        if (pago.getMatricula() != null
                && pago.getMatricula().getIdMatricula() != null) {

            Matricula matricula = matriculaRepository
                    .findByIdMatriculaAndCurso_Academia_IdAcademia(
                            pago.getMatricula().getIdMatricula(),
                            idAcademia)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "La matrícula no pertenece a esta academia"
                    ));

            if (!matricula.getEstudiante().getIdEstudiante()
                    .equals(pago.getEstudiante().getIdEstudiante())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La matrícula no corresponde al estudiante"
                );
            }

            pago.setMatricula(matricula);
        } else {
            pago.setMatricula(null);
        }

        if (pago.getMonto() == null
                || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe ser mayor que cero"
            );
        }

        if (pago.getMetodoPago() == null || pago.getMetodoPago().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar el método de pago"
            );
        }

        if (pago.getEstado() != null && !pago.getEstado().isBlank()) {
            String estado = pago.getEstado().trim().toUpperCase();

            if (!ESTADOS_VALIDOS.contains(estado)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Estado de pago no válido"
                );
            }

            pago.setEstado(estado);
        }

        return pagoRepository.save(pago);
    }

    public void eliminar(Integer id) {

        Pago pago = pagoRepository.buscarPorIdYAcademia(id, academiaActual())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pago no encontrado en esta academia"
                ));

        pagoRepository.delete(pago);
    }
}
