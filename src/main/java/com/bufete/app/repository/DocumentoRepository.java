package com.bufete.app.repository;

import com.bufete.app.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentoRepository extends JpaRepository<Documento, Long> {

    List<DocumentoResumen> findByCasoIdOrderByIdDesc(Long casoId);

    @Modifying
    @Query("delete from Documento d where d.casoId = :casoId")
    void borrarPorCaso(@Param("casoId") Long casoId);

    @Query("select d.id from Documento d order by d.id")
    List<Long> todosLosIds();
}
