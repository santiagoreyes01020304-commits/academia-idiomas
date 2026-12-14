package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Período o ciclo académico de una academia (por ejemplo, "Enero - Abril 2027").
 * Solo puede haber un período ACTIVO por academia.
 */
@Entity
@Table(name = "PeriodosAcademicos")
@Getter
@Setter
public class PeriodoAcademico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdPeriodo")
    private Integer idPeriodo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @Column(name = "Nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "FechaInicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "FechaFin", nullable = false)
    private LocalDate fechaFin;

    // PLANIFICADO, ACTIVO o CERRADO
    @Column(name = "Estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "Descripcion", length = 250)
    private String descripcion;

    @Column(name = "FechaRegistro", nullable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    void alCrear() {
        if (fechaRegistro == null) {
            fechaRegistro = LocalDateTime.now();
        }
    }
}
