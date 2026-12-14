package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Conversación de un usuario con el asistente AptiaDoc dentro de su academia. */
@Entity
@Table(name = "IaConversaciones", indexes = {
        @Index(name = "IX_IaConversaciones_Usuario", columnList = "IdUsuario, FechaActualizacion")
})
@Getter
@Setter
public class IaConversacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdConversacion")
    private Integer idConversacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdUsuario", nullable = false)
    @JsonIgnore
    private Usuario usuario;

    /** ASISTENTE (consultas) o PRACTICA (conversación para practicar el idioma). */
    @Column(name = "Tipo", nullable = false, length = 20)
    private String tipo = "ASISTENTE";

    @Column(name = "Titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "FechaCreacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "FechaActualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    protected void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        if (fechaCreacion == null) fechaCreacion = ahora;
        if (fechaActualizacion == null) fechaActualizacion = ahora;
    }
}
