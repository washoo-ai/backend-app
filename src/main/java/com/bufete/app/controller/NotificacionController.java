package com.bufete.app.controller;

import com.bufete.app.model.NotificacionVista;
import com.bufete.app.repository.NotificacionVistaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Alertas de vencimiento ya vistas por cada usuario (se guardan en el servidor). */
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private static final int MAX_CLAVES = 200;

    private final NotificacionVistaRepository repository;

    public NotificacionController(NotificacionVistaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/vistas")
    public List<String> vistas(Authentication auth) {
        return repository.findByUsuario(auth.getName()).stream()
                .map(NotificacionVista::getClave)
                .toList();
    }

    @PostMapping("/vistas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void marcar(Authentication auth, @RequestBody List<String> claves) {
        String usuario = auth.getName();

        claves.stream()
                .filter(c -> c != null && !c.isBlank() && c.length() <= 100)
                .distinct()
                .limit(MAX_CLAVES)
                .filter(c -> !repository.existsByUsuarioAndClave(usuario, c))
                .forEach(c -> {
                    NotificacionVista v = new NotificacionVista();
                    v.setUsuario(usuario);
                    v.setClave(c);
                    repository.save(v);
                });
    }
}
