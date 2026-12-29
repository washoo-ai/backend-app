package com.bufete.app.controller;

import com.bufete.app.dto.CambioClaveRequest;
import com.bufete.app.dto.UsuarioRequest;
import com.bufete.app.dto.UsuarioResponse;
import com.bufete.app.dto.UsuarioUpdateRequest;
import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import com.bufete.app.service.ActividadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/** Gestion de usuarios (solo rol ADMIN; se exige en SecurityConfig). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return repository.findAll().stream().map(this::respuesta).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) {
        String username = request.getUsername().trim();

        if (repository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese usuario ya existe");
        }

        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(request.getPassword()));
        u.setRole(request.getRole() == null ? "SECRETARIA" : request.getRole());
        u.setEmail(limpiar(request.getEmail()));

        return respuesta(repository.save(u));
    }

    /** Cambia el rol y/o el correo de un usuario. */
    @PutMapping("/{id}")
    @Transactional
    public UsuarioResponse actualizar(@PathVariable("id") Long id, @Valid @RequestBody UsuarioUpdateRequest request) {
        User u = buscar(id);

        if (u.getUsername().equals(ActividadService.usuarioActual()) && !"ADMIN".equals(request.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No puedes quitarte a ti mismo el rol de administrador");
        }
        u.setRole(request.getRole());
        u.setEmail(limpiar(request.getEmail()));
        return respuesta(repository.save(u));
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void cambiarClave(@PathVariable("id") Long id, @Valid @RequestBody CambioClaveRequest request) {
        User u = buscar(id);
        u.setPassword(passwordEncoder.encode(request.getPassword()));
        repository.save(u);
    }

    /** Si alguien pierde su telefono, el administrador puede quitarle la verificacion en dos pasos. */
    @DeleteMapping("/{id}/mfa")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void quitarMfa(@PathVariable("id") Long id) {
        User u = buscar(id);
        u.setMfaEnabled(false);
        u.setMfaSecret(null);
        repository.save(u);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(@PathVariable("id") Long id) {
        User u = buscar(id);

        if (u.getUsername().equals(ActividadService.usuarioActual())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propio usuario");
        }
        repository.delete(u);
    }

    private User buscar(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private UsuarioResponse respuesta(User u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.normalizedRole(), u.getEmail(), u.mfaActivo());
    }

    private String limpiar(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
