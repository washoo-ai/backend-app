package com.bufete.app.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ClienteRequest {

    @NotBlank(message = "La cédula es obligatoria")
    @Size(max = 10, message = "La cédula admite máximo 10 caracteres")
    private String cedula;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100)
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100)
    private String apellidos;

    @NotNull(message = "La edad es obligatoria")
    @Min(value = 0, message = "Edad inválida")
    @Max(value = 120, message = "Edad inválida")
    private Integer edad;

    @Size(max = 20, message = "El teléfono admite máximo 20 caracteres")
    private String telefono;

    @NotBlank(message = "El estado civil es obligatorio")
    @Size(max = 20)
    private String estadoCivil;

    private String observaciones;
}
