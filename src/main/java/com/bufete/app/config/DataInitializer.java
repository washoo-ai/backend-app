package com.bufete.app.config;

import com.bufete.app.model.User;
import com.bufete.app.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Al arrancar:
 *  1) Si el usuario administrador configurado (ADMIN_USER, por defecto "admin") ya existe
 *     pero no tiene rol ADMIN, se lo asigna (asi no pierdes acceso a la gestion de usuarios).
 *  2) Si NO hay ningun usuario (primer arranque), crea el administrador inicial.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password:}")
    private String adminPassword;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        userRepository.findByUsername(adminUsername).ifPresent(u -> {
            if (!"ADMIN".equals(u.normalizedRole())) {
                u.setRole("ADMIN");
                userRepository.save(u);
                log.info("El usuario '{}' ahora tiene rol ADMIN.", adminUsername);
            }
        });

        if (userRepository.count() > 0) {
            return;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No hay usuarios y ADMIN_PASSWORD no esta definida: no se creo ningun usuario inicial.");
            return;
        }

        User admin = new User();
        admin.setUsername(adminUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");
        userRepository.save(admin);

        log.info("Primer arranque: usuario inicial '{}' creado. Cambia su clave cuanto antes.", adminUsername);
    }
}
