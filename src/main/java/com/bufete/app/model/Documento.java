package com.bufete.app.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/** Archivo adjunto a un caso (se guarda en la base de datos). */
@Entity
@Data
@Table(name = "documentos", indexes = @Index(name = "idx_documentos_caso", columnList = "caso_id"))
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "caso_id", nullable = false)
    private Long casoId;

    @Column(nullable = false, length = 255)
    private String nombre;

    @Column(length = 150)
    private String tipoContenido;

    private Long tamano;

    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    // "bytea" existe en PostgreSQL y como alias en H2 (modo PostgreSQL): sin limite de longitud fijo
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "datos", columnDefinition = "bytea")
    private byte[] datos;

    @Column(length = 100)
    private String subidoPor;

    private LocalDateTime fecha;
}
