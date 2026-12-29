package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/** Registro de quien hizo que (sirve para avisar al resto del equipo y como auditoria). */
@Entity
@Data
@Table(name = "actividades")
public class Actividad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** CASO o EVENTO */
    @Column(nullable = false, length = 20)
    private String entidad;

    private Long entidadId;

    /** Caso relacionado (el propio caso, o el caso del evento). */
    private Long casoId;

    /** CREADO, ACTUALIZADO, ESTADO_CAMBIADO, ELIMINADO */
    @Column(nullable = false, length = 30)
    private String accion;

    @Column(length = 255)
    private String titulo;

    @Column(length = 500)
    private String detalle;

    @Column(nullable = false, length = 100)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;
}
