package com.academia.academiaidiomas.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "RolPermiso")
@Data
public class RolPermiso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdRolPermiso")
    private Integer idRolPermiso;

    @Column(name = "IdRol")
    private Integer idRol;

    @Column(name = "IdPermiso")
    private Integer idPermiso;
}