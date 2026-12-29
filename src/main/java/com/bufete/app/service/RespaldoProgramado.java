package com.bufete.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

/**
 * Respaldo automatico a una carpeta del equipo (activo por defecto en local: ./respaldos).
 * Se hace al arrancar si hoy aun no hay uno, y cada noche a las 02:00. Conserva los ultimos N.
 * En produccion (Render) el disco es temporal: alli usa los respaldos de tu proveedor de base de datos
 * y descarga el ZIP desde la pantalla de Usuarios.
 */
@Component
@ConditionalOnProperty(name = "app.backup.enabled", havingValue = "true")
public class RespaldoProgramado {

    private static final Logger log = LoggerFactory.getLogger(RespaldoProgramado.class);
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    private final BackupService backupService;

    @Value("${app.backup.dir:./respaldos}")
    private String carpeta;

    @Value("${app.backup.keep:14}")
    private int conservar;

    public RespaldoProgramado(BackupService backupService) {
        this.backupService = backupService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        String hoy = LocalDateTime.now(ZONA).format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        try {
            Path dir = Paths.get(carpeta);
            if (Files.isDirectory(dir)) {
                try (Stream<Path> s = Files.list(dir)) {
                    if (s.anyMatch(p -> p.getFileName().toString().startsWith("respaldo-" + hoy))) {
                        return; // ya hay uno de hoy
                    }
                }
            }
        } catch (IOException e) {
            log.warn("No se pudo revisar la carpeta de respaldos: {}", e.getMessage());
        }
        ejecutar();
    }

    @Scheduled(cron = "${app.backup.cron:0 0 2 * * *}", zone = "America/Guayaquil")
    public void ejecutar() {
        try {
            Path dir = Paths.get(carpeta);
            Files.createDirectories(dir);

            String nombre = "respaldo-" + LocalDateTime.now(ZONA).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".zip";
            Path temporal = dir.resolve(nombre + ".tmp");
            try (OutputStream out = Files.newOutputStream(temporal)) {
                backupService.escribirZip(out);
            }
            Files.move(temporal, dir.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
            log.info("Respaldo creado: {}", dir.resolve(nombre).toAbsolutePath());

            rotar(dir);
        } catch (Exception e) {
            log.error("No se pudo crear el respaldo automático: {}", e.getMessage());
        }
    }

    private void rotar(Path dir) throws IOException {
        List<Path> archivos;
        try (Stream<Path> s = Files.list(dir)) {
            archivos = s.filter(p -> p.getFileName().toString().startsWith("respaldo-")
                            && p.getFileName().toString().endsWith(".zip"))
                    .sorted()
                    .toList();
        }
        for (int i = 0; i < archivos.size() - conservar; i++) {
            Files.deleteIfExists(archivos.get(i));
        }
    }
}
