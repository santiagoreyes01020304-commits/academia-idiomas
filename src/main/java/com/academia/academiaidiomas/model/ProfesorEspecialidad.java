
package com.academia.academiaidiomas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ProfesorEspecialidades")
public class ProfesorEspecialidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdProfesorEspecialidad")
    private Integer idProfesorEspecialidad;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdProfesor", nullable = false)
    @JsonIgnore
    private Profesor profesor;

    @Column(
            name = "NombreEspecialidad",
            nullable = false,
            length = 150
    )
    private String nombreEspecialidad;

    @Column(name = "Estado", nullable = false)
    private Boolean estado;

    @Column(name = "FechaRegistro", nullable = false)
    private LocalDateTime fechaRegistro;

    public ProfesorEspecialidad() {
    }

    public Integer getIdProfesorEspecialidad() {
        return idProfesorEspecialidad;
    }

    public void setIdProfesorEspecialidad(Integer idProfesorEspecialidad) {
        this.idProfesorEspecialidad = idProfesorEspecialidad;
    }

    public Profesor getProfesor() {
        return profesor;
    }

    public void setProfesor(Profesor profesor) {
        this.profesor = profesor;
    }

    public String getNombreEspecialidad() {
        return nombreEspecialidad;
    }

    public void setNombreEspecialidad(String nombreEspecialidad) {
        this.nombreEspecialidad = nombreEspecialidad;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    @PrePersist
    protected void antesDeGuardar() {

        if (fechaRegistro == null) {
            fechaRegistro = LocalDateTime.now();
        }

        if (estado == null) {
            estado = true;
        }
    }
}
