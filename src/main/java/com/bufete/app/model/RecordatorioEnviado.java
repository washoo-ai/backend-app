package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

/** Evita enviar dos veces el resumen diario al mismo usuario. */
@Entity
@Data
@Table(name = "recordatorios_enviados",
        uniqueConstraints = @UniqueConstraint(columnNames = {"usuario", "fecha"}))
public class RecordatorioEnviado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String usuario;

    @Column(nullable = false)
    private LocalDate fecha;
}
