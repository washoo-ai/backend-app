package com.bufete.app.dto;

import com.bufete.app.model.Pago;

import java.math.BigDecimal;
import java.util.List;

/** saldo = honorarios pactados - abonos (null si aun no hay honorarios pactados). Los gastos se muestran aparte. */
public record FinanzasResponse(BigDecimal honorariosPactados,
                               BigDecimal totalAbonos,
                               BigDecimal totalGastos,
                               BigDecimal saldo,
                               List<Pago> pagos) {
}
