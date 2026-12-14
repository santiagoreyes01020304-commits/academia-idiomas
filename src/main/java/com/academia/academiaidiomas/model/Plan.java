package com.academia.academiaidiomas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Plan de suscripción SaaS que contrata una academia. */
@Entity
@Table(name = "Planes")
@Getter
@Setter
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdPlan")
    private Integer idPlan;

    @Column(name = "Codigo", nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(name = "Nombre", nullable = false, length = 60)
    private String nombre;

    @Column(name = "Descripcion", length = 250)
    private String descripcion;

    @Column(name = "PrecioMensual", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioMensual;

    /** Límites del plan; null significa ilimitado. */
    @Column(name = "MaxEstudiantes")
    private Integer maxEstudiantes;

    @Column(name = "MaxProfesores")
    private Integer maxProfesores;

    @Column(name = "MaxCursos")
    private Integer maxCursos;

    /** Cuota mensual de tokens de AptiaDoc AI incluida en el plan; null usa el valor por defecto. */
    @Column(name = "CuotaIaTokensMes")
    private Integer cuotaIaTokensMes;

    /** Características separadas por "|". */
    @Column(name = "Caracteristicas", length = 1000)
    private String caracteristicas;

    @Column(name = "Destacado", nullable = false)
    private Boolean destacado = false;

    @Column(name = "Orden", nullable = false)
    private Integer orden = 0;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;
}
