package com.bufete.app.repository;

import com.bufete.app.model.Evento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    @Override
    @EntityGraph(attributePaths = {"caso", "caso.cliente"})
    List<Evento> findAll();

    @EntityGraph(attributePaths = {"caso", "caso.cliente"})
    List<Evento> findByFecha(LocalDate fecha);

    @EntityGraph(attributePaths = {"caso", "caso.cliente"})
    List<Evento> findByFechaBetween(LocalDate desde, LocalDate hasta);
}
