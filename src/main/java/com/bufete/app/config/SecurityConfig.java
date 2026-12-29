package com.bufete.app.config;

import com.bufete.app.security.JwtFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Roles: ADMIN, ABOGADO, SECRETARIA.
 *  - ADMIN: todo (usuarios, respaldos, recordatorios, feriados).
 *  - ABOGADO: casos, clientes, eventos, documentos, honorarios, IA; puede eliminar.
 *  - SECRETARIA: casos, clientes, eventos y documentos (subir/descargar); no elimina casos/clientes/documentos
 *    y no ve honorarios ni usa la IA.
 * El orden de las reglas importa: gana la primera que coincide.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    // application.properties: app.cors.allowed-origins=http://localhost:4200 (varios separados por coma)
    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/health").permitAll()
                // Sin esto, cualquier error interno (500) se disfrazaba de 401 y el front cerraba la sesion
                .requestMatchers("/error").permitAll()

                // Solo administrador
                .requestMatchers("/api/usuarios/**", "/api/backup/**", "/api/recordatorios/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/feriados/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/feriados/**").hasRole("ADMIN")

                // Administrador y abogado
                .requestMatchers("/api/casos/*/finanzas", "/api/casos/*/pagos", "/api/casos/*/honorarios",
                                 "/api/pagos/**", "/api/ia/**").hasAnyRole("ADMIN", "ABOGADO")
                .requestMatchers(HttpMethod.DELETE, "/api/casos/**", "/api/clientes/**", "/api/documentos/**")
                        .hasAnyRole("ADMIN", "ABOGADO")

                // Resto: cualquier usuario autenticado (cuenta, abogados, terminos, feriados GET, etc.)
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
