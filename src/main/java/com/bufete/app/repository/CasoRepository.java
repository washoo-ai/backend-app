package com.bufete.app.repository;

import com.bufete.app.model.Caso;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CasoRepository extends JpaRepository<Caso, Long> {

    // Una sola consulta con JOIN al cliente (evita N+1)
    @Override
    @EntityGraph(attributePaths = "cliente")
    List<Caso> findAll();

    @EntityGraph(attributePaths = "cliente")
    List<Caso> findByEstado(String estado);

    @EntityGraph(attributePaths = "cliente")
    List<Caso> findByFechaLimiteNotNull();

    long countByEstado(String estado);

    /** Casos confidenciales (solo id y responsable) para calcular que casos debe ocultar a cada usuario. */
    List<CasoConfidencialView> findByConfidencialTrue();
}
