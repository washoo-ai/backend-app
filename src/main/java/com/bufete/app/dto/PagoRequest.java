package com.bufete.app.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PagoRequest {

    @NotBlank(message = "El tipo es obligatorio")
    @Pattern(regexp = "ABONO|GASTO", message = "El tipo debe ser ABONO o GASTO")
    private String tipo;

    @NotNull(message = "El monto es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
    @DecimalMax(value = "9999999999.99", message = "El monto es demasiado grande")
    private BigDecimal monto;

    @NotNull(message = "La fecha es obligatoria")
    private LocalDate fecha;

    @Size(max = 255, message = "El concepto es demasiado largo")
    private String concepto;

    @Size(max = 50, message = "El número de factura es demasiado largo")
    private String numeroFactura;
}
