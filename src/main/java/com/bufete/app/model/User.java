package com.bufete.app.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.ToString;

@Data
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @JsonIgnore
    @ToString.Exclude
    @Column(nullable = false)
    private String password;

    private String role;

    // Ultimo cambio del equipo que este usuario ya vio (se guarda en el servidor)
    private Long ultimaActividadVista;

    /** Correo para recordatorios (opcional). */
    @Column(length = 150)
    private String email;

    /** Secreto TOTP (Base32) de la verificacion en dos pasos. Nunca se expone por la API. */
    @JsonIgnore
    @ToString.Exclude
    @Column(length = 64)
    private String mfaSecret;

    private Boolean mfaEnabled;

    /**
     * Rol normalizado: ADMIN, ABOGADO o SECRETARIA.
     * Acepta "ROLE_ADMIN", minusculas, vacio y el valor antiguo "USER" (que pasa a SECRETARIA).
     */
    public String normalizedRole() {
        if (role == null || role.isBlank()) {
            return "SECRETARIA";
        }
        String r = role.replaceFirst("^ROLE_", "").trim().toUpperCase();
        return "USER".equals(r) || r.isEmpty() ? "SECRETARIA" : r;
    }

    public boolean mfaActivo() {
        return Boolean.TRUE.equals(mfaEnabled) && mfaSecret != null && !mfaSecret.isBlank();
    }
}
