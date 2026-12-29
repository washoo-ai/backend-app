package com.bufete.app.controller;

import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lista de usuarios que pueden ser "abogado responsable" (cualquier usuario autenticado puede consultarla). */
@RestController
@RequestMapping("/api/abogados")
public class AbogadoController {

    private final UserRepository repository;

    public AbogadoController(UserRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<String> listar() {
        return repository.findAll().stream()
                .filter(u -> "ADMIN".equals(u.normalizedRole()) || "ABOGADO".equals(u.normalizedRole()))
                .map(User::getUsername)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
