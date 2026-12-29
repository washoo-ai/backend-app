package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Abono del cliente (ABONO) o gasto del caso (GASTO). */
@Entity
@Data
@Table(name = "pagos", indexes = @Index(name = "idx_pagos_caso", columnList = "caso_id"))
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "caso_id", nullable = false)
    private Long casoId;

    /** ABONO o GASTO */
    @Column(nullable = false, length = 10)
    private String tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(length = 255)
    private String concepto;

    /** Numero de factura electronica emitida (solo referencia; no hay integracion con el SRI). */
    @Column(length = 50)
    private String numeroFactura;

    @Column(length = 100)
    private String registradoPor;

    private LocalDateTime creado;
}
