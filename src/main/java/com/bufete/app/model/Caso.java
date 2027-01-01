package com.bufete.app.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Sin @Table: la tabla se sigue llamando "caso", igual que en tu BD actual.
@Entity
@Data
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Caso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    private String estado;

    private LocalDate fechaInicio;
    private LocalDate fechaLimite;

    // Ultima modificacion real (para "sin movimiento" y para detectar ediciones simultaneas)
    private LocalDateTime fechaActualizacion;
    private String actualizadoPor;

    // ---- Datos judiciales ----
    /** Numero de proceso judicial (el que se consulta en el eSATJE). */
    @Column(length = 60)
    private String numeroProceso;

    @Column(length = 200)
    private String juzgado;

    @Column(length = 60)
    private String materia;

    @Column(length = 120)
    private String tipoAccion;

    @Column(length = 200)
    private String contraparte;

    // ---- Termino de ley con el que se calculo la fecha limite (opcional) ----
    /** Dias del termino (si la fecha limite se calculo con la calculadora de terminos). */
    private Integer terminoDias;

    /** HABILES o CALENDARIO. */
    @Column(length = 12)
    private String terminoTipo;

    /** Fecha de notificacion desde la que se conto el termino. */
    private LocalDate terminoNotificacion;

    // ---- Archivo fisico (cuando el caso se finaliza) ----
    /** Donde esta guardado el expediente fisico (estante, caja, archivo general...). */
    @Column(length = 300)
    private String ubicacionArchivo;

    // ---- Responsable y privacidad ----
    /** Username del abogado responsable. */
    @Column(length = 50)
    private String abogadoResponsable;

    /** Si es true, solo lo ven los administradores y el abogado responsable. (Boolean: las filas antiguas tienen null) */
    private Boolean confidencial;

    /** Se maneja solo por /api/casos/{id}/finanzas: no sale en el JSON normal del caso. */
    @JsonIgnore
    @Column(precision = 12, scale = 2)
    private BigDecimal honorariosPactados;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
}
