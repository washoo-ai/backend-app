package com.bufete.app.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UsuarioUpdateRequest {

    @NotBlank(message = "El rol es obligatorio")
    @Pattern(regexp = "ADMIN|ABOGADO|SECRETARIA", message = "Rol inválido")
    private String role;

    @Email(message = "El correo no es válido")
    @Size(max = 150)
    private String email;
}
