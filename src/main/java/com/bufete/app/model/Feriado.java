package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

/** Dia no laborable adicional (puentes, suspensiones de labores decretadas, etc.). */
@Entity
@Data
@Table(name = "feriados")
public class Feriado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(length = 100)
    private String creadoPor;
}
