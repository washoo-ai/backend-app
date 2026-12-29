package com.bufete.app.repository;

import com.bufete.app.model.Actividad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ActividadRepository extends JpaRepository<Actividad, Long> {

    List<Actividad> findTop100ByIdGreaterThanAndUsuarioNotOrderByIdAsc(Long id, String usuario);

    List<Actividad> findTop30ByCasoIdOrderByIdDesc(Long casoId);

    @Query("select coalesce(max(a.id), 0L) from Actividad a")
    Long maxId();
}
