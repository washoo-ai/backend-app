package com.bufete.app.dto;

import com.bufete.app.model.Actividad;

import java.util.List;

public record PendientesResponse(Long ultimoId, List<Actividad> items) {
}
