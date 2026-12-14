package com.academia.academiaidiomas.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "AulasVirtuales")
public class AulaVirtual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdAula")
    private Integer idAula;

    @ManyToOne
    @JoinColumn(name = "IdCurso")
    private Curso curso;

    @Column(name = "NombreAula")
    private String nombreAula;

    @Column(name = "Descripcion")
    private String descripcion;

    @Column(name = "Enlace")
    private String enlace;

    @Column(name = "Plataforma")
    private String plataforma;

    @Column(name = "FechaCreacion")
    private LocalDateTime fechaCreacion;

    @Column(name = "Estado")
    private Boolean estado;

    // Constructor vacío
    public AulaVirtual() {
    }

    // Getters y Setters

    public Integer getIdAula() {
        return idAula;
    }

    public void setIdAula(Integer idAula) {
        this.idAula = idAula;
    }

    public Curso getCurso() {
        return curso;
    }

    public void setCurso(Curso curso) {
        this.curso = curso;
    }

    public String getNombreAula() {
        return nombreAula;
    }

    public void setNombreAula(String nombreAula) {
        this.nombreAula = nombreAula;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEnlace() {
        return enlace;
    }

    public void setEnlace(String enlace) {
        this.enlace = enlace;
    }

    public String getPlataforma() {
        return plataforma;
    }

    public void setPlataforma(String plataforma) {
        this.plataforma = plataforma;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }
}