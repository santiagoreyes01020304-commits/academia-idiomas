package com.academia.academiaidiomas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Mensaje de una conversación con el asistente: del usuario o del asistente. */
@Entity
@Table(name = "IaMensajes", indexes = {
        @Index(name = "IX_IaMensajes_Conversacion", columnList = "IdConversacion, Fecha")
})
@Getter
@Setter
public class IaMensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdMensajeIa")
    private Long idMensajeIa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdConversacion", nullable = false)
    @JsonIgnore
    private IaConversacion conversacion;

    /** USUARIO o ASISTENTE. */
    @Column(name = "Emisor", nullable = false, length = 12)
    private String emisor;

    @Column(name = "Contenido", nullable = false, length = 8000)
    private String contenido;

    @Column(name = "Tokens")
    private Integer tokens;

    @Column(name = "Fecha", nullable = false)
    private LocalDateTime fecha;

    @PrePersist
    protected void alCrear() {
        if (fecha == null) fecha = LocalDateTime.now();
    }
}
