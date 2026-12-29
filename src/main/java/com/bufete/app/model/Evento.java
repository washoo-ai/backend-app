package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Data
@Table(name = "eventos")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @Column(length = 2000)
    private String descripcion;

    private LocalDate fecha;

    private LocalTime hora;

    private String tipo;

    private String estado;

    @ManyToOne
    @JoinColumn(name = "caso_id")
    private Caso caso;
}
