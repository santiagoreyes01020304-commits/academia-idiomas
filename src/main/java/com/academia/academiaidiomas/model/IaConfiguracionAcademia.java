package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Configuración de AptiaDoc AI para una academia: activación, límites y cuota propia. */
@Entity
@Table(name = "IaConfiguracionAcademia")
@Getter
@Setter
public class IaConfiguracionAcademia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdConfiguracion")
    private Integer idConfiguracion;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false, unique = true)
    @JsonIgnore
    private Academia academia;

    /** Interruptor general de la IA en la academia (lo controla su administrador). */
    @Column(name = "Habilitado", nullable = false)
    private Boolean habilitado = true;

    /** Funciones permitidas separadas por comas; null significa todas. */
    @Column(name = "FuncionesHabilitadas", length = 500)
    private String funcionesHabilitadas;

    /** Mensajes por usuario y por hora; null usa el valor por defecto. */
    @Column(name = "LimiteMensajesHora")
    private Integer limiteMensajesHora;

    /** Cuota mensual propia asignada por la plataforma; null usa la del plan. */
    @Column(name = "CuotaTokensMes")
    private Integer cuotaTokensMes;

    @Column(name = "FechaActualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    @PreUpdate
    protected void alGuardar() {
        fechaActualizacion = LocalDateTime.now();
    }
}
