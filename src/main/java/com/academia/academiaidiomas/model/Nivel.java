package com.academia.academiaidiomas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Niveles")
public class Nivel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdNivel")
    private Integer idNivel;

    @ManyToOne
    @JoinColumn(name = "IdIdioma", nullable = false)
    private Idioma idioma;

    @Column(name = "NombreNivel")
    private String nombreNivel;

    @Column(name = "Descripcion")
    private String descripcion;

    public Nivel() {
    }

    public Integer getIdNivel() {
        return idNivel;
    }

    public void setIdNivel(Integer idNivel) {
        this.idNivel = idNivel;
    }

    public Idioma getIdioma() {
        return idioma;
    }

    public void setIdioma(Idioma idioma) {
        this.idioma = idioma;
    }

    public String getNombreNivel() {
        return nombreNivel;
    }

    public void setNombreNivel(String nombreNivel) {
        this.nombreNivel = nombreNivel;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}