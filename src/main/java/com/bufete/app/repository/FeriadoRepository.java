package com.bufete.app.repository;

import com.bufete.app.model.Feriado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FeriadoRepository extends JpaRepository<Feriado, Long> {

    List<Feriado> findAllByOrderByFecha();

    List<Feriado> findByFechaBetweenOrderByFecha(LocalDate desde, LocalDate hasta);

    boolean existsByFecha(LocalDate fecha);
}
