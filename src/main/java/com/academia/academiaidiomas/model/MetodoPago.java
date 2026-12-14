package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Método de pago que acepta una academia (efectivo, transferencia, tarjeta...).
 */
@Entity
@Table(name = "MetodosPago")
@Getter
@Setter
public class MetodoPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdMetodoPago")
    private Integer idMetodoPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    // Código en mayúsculas que se guarda en Pago.metodoPago (p. ej., TRANSFERENCIA)
    @Column(name = "Nombre", nullable = false, length = 30)
    private String nombre;

    @Column(name = "Descripcion", length = 150)
    private String descripcion;

    @Column(name = "Activo", nullable = false)
    private Boolean activo;
}
