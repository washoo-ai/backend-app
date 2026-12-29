package com.bufete.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MfaLoginRequest {

    @NotBlank(message = "Falta el token de verificación")
    private String mfaToken;

    @NotBlank(message = "Ingresa el código")
    private String codigo;
}
