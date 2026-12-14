package com.academia.academiaidiomas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Especializaciones")
public class Especializacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEspecializacion")
    private Integer idEspecializacion;

    @ManyToOne
    @JoinColumn(name = "IdIdioma", nullable = false)
    private Idioma idioma;

    @Column(name = "NombreEspecializacion", nullable = false)
    private String nombreEspecializacion;

    @Column(name = "Descripcion")
    private String descripcion;

    @Column(name = "DuracionHoras")
    private Integer duracionHoras;

    @Column(name = "Estado")
    private String estado;

    public Especializacion() {
    }

    public Integer getIdEspecializacion() {
        return idEspecializacion;
    }

    public void setIdEspecializacion(Integer idEspecializacion) {
        this.idEspecializacion = idEspecializacion;
    }

    public Idioma getIdioma() {
        return idioma;
    }

    public void setIdioma(Idioma idioma) {
        this.idioma = idioma;
    }

    public String getNombreEspecializacion() {
        return nombreEspecializacion;
    }

    public void setNombreEspecializacion(String nombreEspecializacion) {
        this.nombreEspecializacion = nombreEspecializacion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getDuracionHoras() {
        return duracionHoras;
    }

    public void setDuracionHoras(Integer duracionHoras) {
        this.duracionHoras = duracionHoras;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}