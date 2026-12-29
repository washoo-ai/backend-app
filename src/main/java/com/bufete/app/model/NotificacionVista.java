package com.bufete.app.model;

import jakarta.persistence.*;
import lombok.Data;

/** Alertas de vencimiento que un usuario ya vio (antes se guardaba solo en el navegador). */
@Entity
@Data
@Table(name = "notificaciones_vistas",
       uniqueConstraints = @UniqueConstraint(columnNames = {"usuario", "clave"}))
public class NotificacionVista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String usuario;

    @Column(nullable = false, length = 100)
    private String clave;
}
