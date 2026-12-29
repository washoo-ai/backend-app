package com.bufete.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class IaBorradorRequest {

    @NotBlank(message = "Indica qué quieres redactar")
    @Size(max = 2000, message = "Las instrucciones son demasiado largas (máximo 2000 caracteres)")
    private String instrucciones;
}
