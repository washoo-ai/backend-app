package com.bufete.app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CasoRequest {

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 255, message = "El título es demasiado largo")
    private String titulo;

    private String descripcion;

    @NotBlank(message = "El estado es obligatorio")
    private String estado;

    private LocalDate fechaInicio;
    private LocalDate fechaLimite;

    @NotNull(message = "Debe seleccionar un cliente")
    private Long clienteId;

    // ---- Datos judiciales ----
    @Size(max = 60, message = "El número de proceso es demasiado largo")
    private String numeroProceso;

    @Size(max = 200, message = "El juzgado es demasiado largo")
    private String juzgado;

    @Size(max = 60, message = "La materia es demasiado larga")
    private String materia;

    @Size(max = 120, message = "El tipo de acción es demasiado largo")
    private String tipoAccion;

    @Size(max = 200, message = "La contraparte es demasiado larga")
    private String contraparte;

    // ---- Termino de ley (opcional) ----
    @Min(value = 1, message = "El término debe ser de al menos 1 día")
    @Max(value = 1000, message = "El término no puede pasar de 1000 días")
    private Integer terminoDias;

    @Pattern(regexp = "HABILES|CALENDARIO", message = "El tipo de conteo debe ser HABILES o CALENDARIO")
    private String terminoTipo;

    private LocalDate terminoNotificacion;

    // ---- Archivo fisico ----
    @Size(max = 300, message = "La ubicación del archivo es demasiado larga (máximo 300 caracteres)")
    private String ubicacionArchivo;

    // ---- Responsable y privacidad ----
    @Size(max = 50)
    private String abogadoResponsable;

    private Boolean confidencial;

    /** Opcional: fechaActualizacion que el usuario tenia al abrir el caso (detecta ediciones simultaneas). */
    private LocalDateTime fechaActualizacionBase;
}
