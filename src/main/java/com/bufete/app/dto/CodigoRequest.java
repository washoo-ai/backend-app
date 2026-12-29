package com.bufete.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CodigoRequest {

    @NotBlank(message = "Ingresa el código de 6 dígitos")
    private String codigo;
}
