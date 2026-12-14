package com.academia.academiaidiomas.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "Permisos")
@Data
public class Permiso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdPermiso")
    private Integer idPermiso;

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

}
