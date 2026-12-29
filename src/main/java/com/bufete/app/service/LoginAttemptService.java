package com.bufete.app.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** Limita intentos fallidos de login (fuerza bruta): 5 fallos en 15 minutos por IP+usuario. */
@Service
public class LoginAttemptService {

    private static final int MAX_FALLOS = 5;
    private static final Duration VENTANA = Duration.ofMinutes(15);

    private record Estado(int fallos, Instant inicio) {
    }

    private final ConcurrentHashMap<String, Estado> intentos = new ConcurrentHashMap<>();

    /** Lanza 429 si la clave esta bloqueada. */
    public void verificar(String clave) {
        Estado e = intentos.get(clave);
        if (e == null) {
            return;
        }
        Instant fin = e.inicio().plus(VENTANA);
        if (Instant.now().isAfter(fin)) {
            intentos.remove(clave);
            return;
        }
        if (e.fallos() >= MAX_FALLOS) {
            long minutos = Math.max(1, Duration.between(Instant.now(), fin).toMinutes() + 1);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Intenta de nuevo en " + minutos + " minuto(s).");
        }
    }

    public void fallo(String clave) {
        Instant ahora = Instant.now();
        intentos.compute(clave, (k, e) -> {
            if (e == null || ahora.isAfter(e.inicio().plus(VENTANA))) {
                return new Estado(1, ahora);
            }
            return new Estado(e.fallos() + 1, e.inicio());
        });
        if (intentos.size() > 5000) { // limpieza para que el mapa no crezca sin limite
            intentos.entrySet().removeIf(en -> ahora.isAfter(en.getValue().inicio().plus(VENTANA)));
        }
    }

    public void exito(String clave) {
        intentos.remove(clave);
    }
}
