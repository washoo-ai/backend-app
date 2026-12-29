package com.bufete.app.repository;

import com.bufete.app.model.RecordatorioEnviado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface RecordatorioEnviadoRepository extends JpaRepository<RecordatorioEnviado, Long> {

    boolean existsByUsuarioAndFecha(String usuario, LocalDate fecha);
}
