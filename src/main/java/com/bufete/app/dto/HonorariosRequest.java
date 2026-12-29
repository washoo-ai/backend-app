package com.bufete.app.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class HonorariosRequest {

    /** null = sin honorarios definidos. */
    @DecimalMin(value = "0.00", message = "Los honorarios no pueden ser negativos")
    @DecimalMax(value = "9999999999.99", message = "El monto es demasiado grande")
    private BigDecimal honorariosPactados;
}
