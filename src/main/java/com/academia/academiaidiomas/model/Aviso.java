package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Aviso general publicado por la administración para un grupo de usuarios. */
@Entity
@Table(name = "Avisos")
@Getter
@Setter
public class Aviso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdAviso")
    private Integer idAviso;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAutor", nullable = false)
    @JsonIgnore
    private Usuario autor;

    @Column(name = "Titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "Contenido", nullable = false, length = 4000)
    private String contenido;

    /** TODOS, PROFESOR, ESTUDIANTE o SECRETARIA. */
    @Column(name = "DirigidoA", nullable = false, length = 20)
    private String dirigidoA = "TODOS";

    /** NORMAL, IMPORTANTE o URGENTE. */
    @Column(name = "Prioridad", nullable = false, length = 20)
    private String prioridad = "NORMAL";

    @Column(name = "FechaPublicacion", nullable = false)
    private LocalDateTime fechaPublicacion;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;

    @PrePersist
    protected void alCrear() {
        if (fechaPublicacion == null) fechaPublicacion = LocalDateTime.now();
    }
}
