package com.bufete.app.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EmailRequest {

    /** Vacio = quitar el correo. */
    @Email(message = "El correo no es válido")
    @Size(max = 150, message = "El correo es demasiado largo")
    private String email;
}
