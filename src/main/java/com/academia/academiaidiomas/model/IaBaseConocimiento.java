package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Información institucional que usa el asistente. Con academia, pertenece a esa
 * academia; sin academia (IdAcademia nulo), es información del portal público de
 * la plataforma y solo la administra el rol PLATAFORMA.
 */
@Entity
@Table(name = "IaBaseConocimiento")
@Getter
@Setter
public class IaBaseConocimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdDocumento")
    private Integer idDocumento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdAcademia")
    @JsonIgnore
    private Academia academia;

    @Column(name = "Titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "Contenido", nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String contenido;

    /** Visible para el asistente del portal público (además del panel). */
    @Column(name = "Publico", nullable = false)
    private Boolean publico = false;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "IdUsuarioCarga")
    @JsonIgnore
    private Usuario usuarioCarga;

    @Column(name = "FechaActualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    @PreUpdate
    protected void alGuardar() {
        fechaActualizacion = LocalDateTime.now();
    }
}
