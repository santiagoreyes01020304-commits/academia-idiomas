package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de cada llamada a la API de OpenAI. No guarda el contenido de la
 * conversación, solo los datos necesarios para controlar el uso y el costo.
 */
@Entity
@Table(name = "IaConsumo", indexes = {
        @Index(name = "IX_IaConsumo_Academia_Fecha", columnList = "IdAcademia, Fecha")
})
@Getter
@Setter
public class IaConsumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdConsumo")
    private Long idConsumo;

    /** Null en las consultas del portal público. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdAcademia")
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdUsuario")
    @JsonIgnore
    private Usuario usuario;

    @Column(name = "Funcion", nullable = false, length = 50)
    private String funcion;

    @Column(name = "Modelo", length = 60)
    private String modelo;

    @Column(name = "TokensEntrada", nullable = false)
    private Integer tokensEntrada = 0;

    @Column(name = "TokensSalida", nullable = false)
    private Integer tokensSalida = 0;

    @Column(name = "SegundosAudio")
    private Integer segundosAudio;

    @Column(name = "Exito", nullable = false)
    private Boolean exito = false;

    @Column(name = "CodigoError", length = 60)
    private String codigoError;

    @Column(name = "DuracionMs")
    private Integer duracionMs;

    @Column(name = "Fecha", nullable = false)
    private LocalDateTime fecha;

    @PrePersist
    protected void alCrear() {
        if (fecha == null) fecha = LocalDateTime.now();
    }
}
