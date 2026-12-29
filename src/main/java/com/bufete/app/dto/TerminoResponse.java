package com.bufete.app.dto;

import java.time.LocalDate;
import java.util.List;

public record TerminoResponse(LocalDate inicio,
                              int dias,
                              String tipo,
                              LocalDate vencimiento,
                              String diaSemana,
                              List<DiaExcluido> excluidos,
                              String advertencia) {

    /** Dia que no se conto (fin de semana o feriado) y por que. */
    public record DiaExcluido(LocalDate fecha, String motivo) {
    }
}
