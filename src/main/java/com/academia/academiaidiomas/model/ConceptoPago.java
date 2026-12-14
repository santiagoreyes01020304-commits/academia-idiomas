package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Concepto de cobro con su tarifa (inscripción, mensualidad, material, examen...).
 */
@Entity
@Table(name = "ConceptosPago")
@Getter
@Setter
public class ConceptoPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdConcepto")
    private Integer idConcepto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @Column(name = "Nombre", nullable = false, length = 100)
    private String nombre;

    // INSCRIPCION, MENSUALIDAD, MATERIAL, EXAMEN u OTRO
    @Column(name = "Tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "Monto", nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "Descripcion", length = 250)
    private String descripcion;

    @Column(name = "Activo", nullable = false)
    private Boolean activo;
}
