package com.bufete.app.controller;

import com.bufete.app.dto.AuthResponse;
import com.bufete.app.dto.LoginRequest;
import com.bufete.app.dto.MfaLoginRequest;
import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import com.bufete.app.security.JwtUtil;
import com.bufete.app.service.LoginAttemptService;
import com.bufete.app.service.TotpService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService intentos;
    private final TotpService totp;

    public AuthController(UserRepository userRepository, JwtUtil jwtUtil, PasswordEncoder passwordEncoder,
                          LoginAttemptService intentos, TotpService totp) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.intentos = intentos;
        this.totp = totp;
    }

    /** Paso 1: usuario y contraseña. Si tiene verificacion en dos pasos, devuelve un token corto para el paso 2. */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {

        String username = request.getUsername().trim();
        String clave = http.getRemoteAddr() + "|" + username.toLowerCase();
        intentos.verificar(clave);

        User user = userRepository.findByUsername(username).orElse(null);

        if (user == null || !passwordMatches(user, request.getPassword())) {
            intentos.fallo(clave);
            log.warn("Intento de login fallido para '{}'", username);
            return ResponseEntity.status(401).body(Map.of("message", "Credenciales incorrectas"));
        }
        intentos.exito(clave);

        if (user.mfaActivo()) {
            return ResponseEntity.ok(AuthResponse.requiereMfa(jwtUtil.generateMfaToken(user.getUsername())));
        }
        return ResponseEntity.ok(AuthResponse.conToken(jwtUtil.generateToken(user.getUsername(), user.normalizedRole())));
    }

    /** Paso 2: codigo de 6 digitos de la app autenticadora. */
    @PostMapping("/mfa")
    public ResponseEntity<?> mfa(@Valid @RequestBody MfaLoginRequest request, HttpServletRequest http) {

        String username;
        try {
            if (!jwtUtil.esTokenMfa(request.getMfaToken())) {
                return expirado();
            }
            username = jwtUtil.extractUsername(request.getMfaToken());
        } catch (JwtException | IllegalArgumentException e) {
            return expirado();
        }

        String clave = "mfa|" + http.getRemoteAddr() + "|" + username.toLowerCase();
        intentos.verificar(clave);

        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !user.mfaActivo() || !totp.verificar(user.getMfaSecret(), request.getCodigo())) {
            intentos.fallo(clave);
            log.warn("Código de verificación incorrecto para '{}'", username);
            return ResponseEntity.status(401).body(Map.of("message", "Código incorrecto"));
        }
        intentos.exito(clave);

        return ResponseEntity.ok(AuthResponse.conToken(jwtUtil.generateToken(user.getUsername(), user.normalizedRole())));
    }

    private ResponseEntity<?> expirado() {
        return ResponseEntity.status(401)
                .body(Map.of("message", "La verificación expiró. Inicia sesión de nuevo."));
    }

    private boolean passwordMatches(User user, String raw) {
        String stored = user.getPassword();
        if (stored == null) {
            return false;
        }

        // Ya esta en BCrypt
        if (stored.startsWith("$2")) {
            return passwordEncoder.matches(raw, stored);
        }

        // Migracion: clave antigua en texto plano -> se guarda hasheada en este login
        if (stored.equals(raw)) {
            user.setPassword(passwordEncoder.encode(raw));
            userRepository.save(user);
            return true;
        }
        return false;
    }
}
