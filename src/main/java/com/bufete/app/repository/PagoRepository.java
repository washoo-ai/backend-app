package com.bufete.app.repository;

import com.bufete.app.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByCasoIdOrderByFechaDescIdDesc(Long casoId);

    @Modifying
    @Query("delete from Pago p where p.casoId = :casoId")
    void borrarPorCaso(@Param("casoId") Long casoId);
}
