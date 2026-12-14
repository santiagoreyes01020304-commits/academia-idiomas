package com.academia.academiaidiomas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "Auditoria")
@Getter
@Setter
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdAuditoria")
    private Long idAuditoria;

    @ManyToOne
    @JoinColumn(name = "IdUsuario")
    private Usuario usuario;

    @Column(name = "Accion")
    private String accion;

    @Column(name = "Modulo")
    private String modulo;

    @Column(name = "Descripcion")
    private String descripcion;

    @Column(name = "FechaHora")
    private LocalDateTime fechaHora;

    @Column(name = "DireccionIP")
    private String direccionIP;
}