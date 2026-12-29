package com.bufete.app.repository;

import com.bufete.app.model.NotificacionVista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionVistaRepository extends JpaRepository<NotificacionVista, Long> {
    List<NotificacionVista> findByUsuario(String usuario);
    boolean existsByUsuarioAndClave(String usuario, String clave);
}
