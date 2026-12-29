package com.bufete.app.dto;

import java.time.LocalDate;

/** origen: OFICIAL (calculado) o PERSONALIZADO (agregado por el administrador; solo este tiene id). */
public record FeriadoItem(Long id, LocalDate fecha, String descripcion, String origen) {
}
