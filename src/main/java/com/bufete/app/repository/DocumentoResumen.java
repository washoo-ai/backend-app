package com.bufete.app.repository;

import java.time.LocalDateTime;

/** Datos del documento sin el contenido (para listar sin cargar los archivos). */
public interface DocumentoResumen {
    Long getId();
    Long getCasoId();
    String getNombre();
    String getTipoContenido();
    Long getTamano();
    String getSubidoPor();
    LocalDateTime getFecha();
}
