package com.bufete.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DesactivarMfaRequest {

    @NotBlank(message = "Ingresa tu contraseña")
    private String password;

    @NotBlank(message = "Ingresa el código de 6 dígitos")
    private String codigo;
}
