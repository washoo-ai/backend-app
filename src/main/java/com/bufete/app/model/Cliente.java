package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Cédula (10 dígitos) o RUC (13 dígitos). */
    @Column(nullable = false, unique = true, length = 13)
    private String cedula;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false)
    private Integer edad;

    private String telefono;

    @Column(name = "estado_civil", nullable = false, length = 20)
    private String estadoCivil;

    @Column(columnDefinition = "TEXT")
    private String observaciones;
}
