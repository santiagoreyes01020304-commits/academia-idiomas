
package com.academia.academiaidiomas.model;

import com.academia.academiaidiomas.entity.Academia;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Usuarios")
@Getter
@Setter
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdUsuario")
    private Integer idUsuario;

    @Column(name = "Nombre")
    private String nombre;

    @Column(name = "Apellido")
    private String apellido;

    @Column(name = "Correo")
    private String correo;

    @Column(name = "Clave")
    private String clave;

    @Column(name = "Estado")
    private Boolean estado;

    @Column(name = "FechaRegistro")
    private LocalDateTime fechaRegistro;

    // Rol antiguo: se conserva temporalmente
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "IdRol",
            referencedColumnName = "IdRol"
    )
    private Rol rol;

    // Academia principal del usuario
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "IdAcademia",
            referencedColumnName = "IdAcademia"
    )
    private Academia academia;

    // Nuevas asignaciones de roles
    @OneToMany(mappedBy = "usuario", fetch = FetchType.LAZY)
    private List<UsuarioRol> asignacionesRoles = new ArrayList<>();
}

