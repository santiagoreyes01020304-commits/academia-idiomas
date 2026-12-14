package com.academia.academiaidiomas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Idiomas")
public class Idioma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdIdioma")
    private Integer idIdioma;

    @Column(name = "NombreIdioma")
    private String nombreIdioma;

    @Column(name = "Descripcion")
    private String descripcion;

    public Idioma() {
    }

    public Integer getIdIdioma() {
        return idIdioma;
    }

    public void setIdIdioma(Integer idIdioma) {
        this.idIdioma = idIdioma;
    }

    public String getNombreIdioma() {
        return nombreIdioma;
    }

    public void setNombreIdioma(String nombreIdioma) {
        this.nombreIdioma = nombreIdioma;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}

