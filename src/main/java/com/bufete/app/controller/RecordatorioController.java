package com.bufete.app.controller;

import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import com.bufete.app.service.RecordatorioService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Solo ADMIN (se exige en SecurityConfig). */
@RestController
@RequestMapping("/api/recordatorios")
public class RecordatorioController {

    private final RecordatorioService service;
    private final UserRepository userRepository;

    public RecordatorioController(RecordatorioService service, UserRepository userRepository) {
        this.service = service;
        this.userRepository = userRepository;
    }

    @GetMapping("/estado")
    public Map<String, Object> estado() {
        return Map.of(
                "habilitado", service.habilitado(),
                "correoConfigurado", service.correoConfigurado(),
                "dias", service.dias(),
                "hora", service.hora());
    }

    /** Envia un resumen de prueba al correo del administrador que lo pide. */
    @PostMapping("/prueba")
    public Map<String, String> prueba(Authentication auth) {
        User u = userRepository.findByUsername(auth.getName()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        service.enviarPrueba(u);
        return Map.of("message", "Correo enviado a " + u.getEmail());
    }
}
