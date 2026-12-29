package com.bufete.app.controller;

import com.bufete.app.dto.CambioClavePropiaRequest;
import com.bufete.app.dto.CodigoRequest;
import com.bufete.app.dto.CuentaResponse;
import com.bufete.app.dto.DesactivarMfaRequest;
import com.bufete.app.dto.EmailRequest;
import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import com.bufete.app.service.LoginAttemptService;
import com.bufete.app.service.TotpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** "Mi cuenta": correo, contraseña propia y verificacion en dos pasos. Cualquier usuario autenticado. */
@RestController
@RequestMapping("/api/cuenta")
public class CuentaController {

    private static final String EMISOR = "System Lux";

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TotpService totp;
    private final LoginAttemptService intentos;

    public CuentaController(UserRepository repository, PasswordEncoder passwordEncoder,
                            TotpService totp, LoginAttemptService intentos) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.totp = totp;
        this.intentos = intentos;
    }

    @GetMapping
    public CuentaResponse ver(Authentication auth) {
        return respuesta(usuario(auth));
    }

    @PutMapping("/email")
    @Transactional
    public CuentaResponse email(Authentication auth, @Valid @RequestBody EmailRequest request) {
        User u = usuario(auth);
        String e = request.getEmail() == null ? null : request.getEmail().trim();
        u.setEmail(e == null || e.isEmpty() ? null : e);
        return respuesta(repository.save(u));
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void password(Authentication auth, @Valid @RequestBody CambioClavePropiaRequest request) {
        User u = usuario(auth);
        String clave = "cuenta|" + u.getUsername();
        intentos.verificar(clave);
        if (!passwordEncoder.matches(request.getActual(), u.getPassword())) {
            intentos.fallo(clave);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña actual es incorrecta");
        }
        intentos.exito(clave);
        u.setPassword(passwordEncoder.encode(request.getNueva()));
        repository.save(u);
    }

    /** Genera un secreto nuevo y lo devuelve para mostrarlo como QR. Aun no queda activo. */
    @PostMapping("/mfa/preparar")
    @Transactional
    public Map<String, String> preparar(Authentication auth) {
        User u = usuario(auth);
        if (u.mfaActivo()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La verificación en dos pasos ya está activa. Desactívala primero para configurarla de nuevo.");
        }
        String secreto = totp.generarSecreto();
        u.setMfaSecret(secreto);
        u.setMfaEnabled(false);
        repository.save(u);
        return Map.of("secreto", secreto, "otpauthUrl", totp.urlOtpAuth(EMISOR, u.getUsername(), secreto));
    }

    /** Confirma con un codigo de la app y activa la verificacion. */
    @PostMapping("/mfa/activar")
    @Transactional
    public CuentaResponse activar(Authentication auth, @Valid @RequestBody CodigoRequest request) {
        User u = usuario(auth);
        if (u.getMfaSecret() == null || u.getMfaSecret().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Primero genera el código QR");
        }
        String clave = "mfa-activar|" + u.getUsername();
        intentos.verificar(clave);
        if (!totp.verificar(u.getMfaSecret(), request.getCodigo())) {
            intentos.fallo(clave);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código incorrecto. Revisa la hora de tu teléfono.");
        }
        intentos.exito(clave);
        u.setMfaEnabled(true);
        return respuesta(repository.save(u));
    }

    @PostMapping("/mfa/desactivar")
    @Transactional
    public CuentaResponse desactivar(Authentication auth, @Valid @RequestBody DesactivarMfaRequest request) {
        User u = usuario(auth);
        String clave = "mfa-desactivar|" + u.getUsername();
        intentos.verificar(clave);
        if (!passwordEncoder.matches(request.getPassword(), u.getPassword())
                || !totp.verificar(u.getMfaSecret(), request.getCodigo())) {
            intentos.fallo(clave);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contraseña o código incorrectos");
        }
        intentos.exito(clave);
        u.setMfaEnabled(false);
        u.setMfaSecret(null);
        return respuesta(repository.save(u));
    }

    private User usuario(Authentication auth) {
        return repository.findByUsername(auth.getName()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private CuentaResponse respuesta(User u) {
        return new CuentaResponse(u.getUsername(), u.normalizedRole(), u.getEmail(), u.mfaActivo());
    }
}
