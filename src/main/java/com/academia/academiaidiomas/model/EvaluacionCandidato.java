package com.academia.academiaidiomas.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "EvaluacionesCandidato")
@Data
public class EvaluacionCandidato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEvaluacion")
    private Integer idEvaluacion;

    // Muchas evaluaciones pertenecen a un candidato
    @ManyToOne
    @JoinColumn(
            name = "IdCandidato",
            referencedColumnName = "IdCandidato",
            nullable = false
    )
    @JsonIgnoreProperties({"idioma", "evaluaciones", "hibernateLazyInitializer", "handler"})
    private Candidato candidato;

    @Column(name = "PuntuacionIdioma", nullable = false)
    private Double puntuacionIdioma;

    @Column(name = "PuntuacionDocente", nullable = false)
    private Double puntuacionDocente;

    @Column(name = "PuntuacionMetodologia", nullable = false)
    private Double puntuacionMetodologia;

    @Column(name = "PuntuacionFinal", nullable = false)
    private Double puntuacionFinal;

    @Column(name = "Resultado", nullable = false)
    private String resultado;

    @Column(name = "Observaciones")
    private String observaciones;

    @Column(name = "FechaEvaluacion")
    private LocalDateTime fechaEvaluacion;
}