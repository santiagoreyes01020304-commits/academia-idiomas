package com.academia.academiaidiomas.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "Evaluaciones")
public class Evaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEvaluacion")
    private Integer idEvaluacion;

    @ManyToOne
    @JoinColumn(name = "IdCurso", nullable = false)
    private Curso curso;

    @Column(name = "NombreEvaluacion")
    private String nombreEvaluacion;

    @Column(name = "Descripcion")
    private String descripcion;

    @Column(name = "FechaEvaluacion")
    private LocalDate fechaEvaluacion;

    @Column(name = "Porcentaje")
    private Double porcentaje;

    public Evaluacion() {
    }

    public Integer getIdEvaluacion() {
        return idEvaluacion;
    }

    public void setIdEvaluacion(Integer idEvaluacion) {
        this.idEvaluacion = idEvaluacion;
    }

    public Curso getCurso() {
        return curso;
    }

    public void setCurso(Curso curso) {
        this.curso = curso;
    }

    public String getNombreEvaluacion() {
        return nombreEvaluacion;
    }

    public void setNombreEvaluacion(String nombreEvaluacion) {
        this.nombreEvaluacion = nombreEvaluacion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDate getFechaEvaluacion() {
        return fechaEvaluacion;
    }

    public void setFechaEvaluacion(LocalDate fechaEvaluacion) {
        this.fechaEvaluacion = fechaEvaluacion;
    }

    public Double getPorcentaje() {
        return porcentaje;
    }

    public void setPorcentaje(Double porcentaje) {
        this.porcentaje = porcentaje;
    }
}
