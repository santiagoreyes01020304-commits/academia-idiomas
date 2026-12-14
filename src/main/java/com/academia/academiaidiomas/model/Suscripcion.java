package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Suscripción de una academia a un plan. No almacena datos de tarjetas:
 * solo el método elegido y una referencia de la transacción.
 */
@Entity
@Table(name = "Suscripciones")
@Getter
@Setter
public class Suscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdSuscripcion")
    private Integer idSuscripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(optional = false)
    @JoinColumn(name = "IdPlan", nullable = false)
    private Plan plan;

    /** PRUEBA, ACTIVA, VENCIDA o CANCELADA. */
    @Column(name = "Estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "FechaInicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "FechaFin", nullable = false)
    private LocalDate fechaFin;

    /** TARJETA, TRANSFERENCIA o PAYPAL. */
    @Column(name = "MetodoPago", length = 30)
    private String metodoPago;

    @Column(name = "Referencia", length = 60)
    private String referencia;

    @Column(name = "FechaRegistro", nullable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    protected void alCrear() {
        if (fechaRegistro == null) fechaRegistro = LocalDateTime.now();
    }
}
