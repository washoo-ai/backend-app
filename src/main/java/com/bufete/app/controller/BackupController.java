package com.bufete.app.controller;

import com.bufete.app.service.BackupService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Solo ADMIN (se exige en SecurityConfig). */
@RestController
@RequestMapping("/api/backup")
public class BackupController {

    private final BackupService service;

    public BackupController(BackupService service) {
        this.service = service;
    }

    @GetMapping
    public void descargar(HttpServletResponse response) throws IOException {
        String fecha = LocalDateTime.now(ZoneId.of("America/Guayaquil"))
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"respaldo-system-lux-" + fecha + ".zip\"");
        service.escribirZip(response.getOutputStream());
    }
}
