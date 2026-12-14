
package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "Candidatos")
@Data
public class Candidato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdCandidato")
    private Integer idCandidato;

    @Column(name = "Nombre")
    private String nombre;

    @Column(name = "Apellido")
    private String apellido;

    @Column(name = "Correo")
    private String correo;

    @Column(name = "Telefono")
    private String telefono;

    @Column(name = "Direccion")
    private String direccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "IdAcademia", nullable = false)
    @JsonIgnore
    private Academia academia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "IdIdioma",
            referencedColumnName = "IdIdioma",
            nullable = false
    )
    private Idioma idioma;

    @Column(name = "NivelAcademico")
    private String nivelAcademico;

    @Column(name = "ExperienciaDocente")
    private String experienciaDocente;

    @Column(name = "FechaRegistro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "Estado", nullable = false)
    private Boolean estado;

    @OneToMany(mappedBy = "candidato")
    @JsonIgnore
    private List<EvaluacionCandidato> evaluaciones;
}
