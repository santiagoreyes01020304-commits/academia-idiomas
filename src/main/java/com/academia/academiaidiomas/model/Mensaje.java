package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Mensaje interno entre dos usuarios de la misma academia. */
@Entity
@Table(name = "Mensajes")
@Getter
@Setter
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdMensaje")
    private Integer idMensaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdRemitente", nullable = false)
    @JsonIgnore
    private Usuario remitente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdDestinatario", nullable = false)
    @JsonIgnore
    private Usuario destinatario;

    @Column(name = "Asunto", nullable = false, length = 150)
    private String asunto;

    @Column(name = "Contenido", nullable = false, length = 4000)
    private String contenido;

    @Column(name = "FechaEnvio", nullable = false)
    private LocalDateTime fechaEnvio;

    @Column(name = "Leido", nullable = false)
    private Boolean leido = false;

    @Column(name = "FechaLectura")
    private LocalDateTime fechaLectura;

    @Column(name = "EliminadoRemitente", nullable = false)
    private Boolean eliminadoRemitente = false;

    @Column(name = "EliminadoDestinatario", nullable = false)
    private Boolean eliminadoDestinatario = false;

    @PrePersist
    protected void alCrear() {
        if (fechaEnvio == null) fechaEnvio = LocalDateTime.now();
    }
}
