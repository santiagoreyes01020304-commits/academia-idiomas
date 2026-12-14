package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Notificación del sistema dirigida a un usuario (campana de la barra superior). */
@Entity
@Table(name = "Notificaciones")
@Getter
@Setter
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdNotificacion")
    private Integer idNotificacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdUsuario", nullable = false)
    @JsonIgnore
    private Usuario usuario;

    /** MENSAJE, AVISO, CALIFICACION, ASISTENCIA, PAGO, SISTEMA. */
    @Column(name = "Tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "Titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "Mensaje", length = 500)
    private String mensaje;

    /** Ruta del frontend a la que lleva la notificación. */
    @Column(name = "Ruta", length = 100)
    private String ruta;

    @Column(name = "Leida", nullable = false)
    private Boolean leida = false;

    @Column(name = "Fecha", nullable = false)
    private LocalDateTime fecha;

    @PrePersist
    protected void alCrear() {
        if (fecha == null) fecha = LocalDateTime.now();
    }
}
