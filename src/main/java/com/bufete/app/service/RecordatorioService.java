package com.bufete.app.service;

import com.bufete.app.model.Caso;
import com.bufete.app.model.Evento;
import com.bufete.app.model.RecordatorioEnviado;
import com.bufete.app.model.User;
import com.bufete.app.repository.CasoRepository;
import com.bufete.app.repository.EventoRepository;
import com.bufete.app.repository.RecordatorioEnviadoRepository;
import com.bufete.app.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Resumen diario por correo: casos vencidos, fechas limite y eventos de los proximos dias.
 * Solo funciona si hay SMTP configurado (SPRING_MAIL_HOST...) y RECORDATORIOS_ACTIVOS=true.
 * Por privacidad el correo lleva solo titulos de caso y numero de proceso (nunca nombres de clientes).
 * Si el servidor gratuito estaba dormido a la hora programada, se envia al despertar (una vez al dia por usuario).
 */
@Service
public class RecordatorioService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioService.class);
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MAX_LINEAS = 30;

    private final ObjectProvider<JavaMailSender> mailProvider;
    private final UserRepository userRepository;
    private final CasoRepository casoRepository;
    private final EventoRepository eventoRepository;
    private final RecordatorioEnviadoRepository enviadoRepository;

    @Value("${app.recordatorios.enabled:false}")
    private boolean habilitado;

    @Value("${app.recordatorios.dias:3}")
    private int dias;

    @Value("${app.recordatorios.hora:7}")
    private int hora;

    @Value("${app.recordatorios.from:}")
    private String remitente;

    @Value("${spring.mail.username:}")
    private String usuarioSmtp;

    public RecordatorioService(ObjectProvider<JavaMailSender> mailProvider,
                               UserRepository userRepository,
                               CasoRepository casoRepository,
                               EventoRepository eventoRepository,
                               RecordatorioEnviadoRepository enviadoRepository) {
        this.mailProvider = mailProvider;
        this.userRepository = userRepository;
        this.casoRepository = casoRepository;
        this.eventoRepository = eventoRepository;
        this.enviadoRepository = enviadoRepository;
    }

    public boolean habilitado() {
        return habilitado;
    }

    public boolean correoConfigurado() {
        return mailProvider.getIfAvailable() != null;
    }

    public int dias() {
        return dias;
    }

    public int hora() {
        return hora;
    }

    @Scheduled(cron = "0 5 * * * *", zone = "America/Guayaquil")
    public void programado() {
        ejecutar();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        ejecutar();
    }

    /** Envia el resumen del dia a quien aun no lo recibio (si ya paso la hora configurada). */
    public void ejecutar() {
        if (!habilitado) {
            return;
        }
        JavaMailSender mail = mailProvider.getIfAvailable();
        if (mail == null) {
            log.warn("Recordatorios activados pero no hay correo configurado (SPRING_MAIL_HOST).");
            return;
        }

        LocalDateTime ahora = LocalDateTime.now(ZONA);
        if (ahora.getHour() < hora) {
            return;
        }
        LocalDate hoy = ahora.toLocalDate();

        for (User u : userRepository.findAll()) {
            if (u.getEmail() == null || u.getEmail().isBlank()) {
                continue;
            }
            if (enviadoRepository.existsByUsuarioAndFecha(u.getUsername(), hoy)) {
                continue;
            }
            try {
                String texto = resumenPara(u, hoy);
                if (texto != null) {
                    enviar(mail, u.getEmail(), "System Lux: tu agenda de hoy", texto);
                }
                RecordatorioEnviado r = new RecordatorioEnviado();
                r.setUsuario(u.getUsername());
                r.setFecha(hoy);
                enviadoRepository.save(r); // tambien si no habia nada que avisar, para no recalcular cada hora
            } catch (Exception e) {
                log.warn("No se pudo enviar el recordatorio a '{}': {}", u.getUsername(), e.getMessage());
            }
        }
    }

    /** Envia ahora un resumen de prueba a un usuario (ignora la hora y los envios previos). */
    public void enviarPrueba(User u) {
        JavaMailSender mail = mailProvider.getIfAvailable();
        if (mail == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El correo no está configurado. Define SPRING_MAIL_HOST, SPRING_MAIL_USERNAME y SPRING_MAIL_PASSWORD.");
        }
        if (u.getEmail() == null || u.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tu usuario no tiene correo. Agrégalo en «Mi cuenta».");
        }
        String texto = resumenPara(u, LocalDate.now(ZONA));
        if (texto == null) {
            texto = "Hola " + u.getUsername() + ",\n\nEsta es una prueba de los recordatorios de System Lux. "
                    + "Hoy no tienes vencimientos ni eventos en los próximos " + dias + " días.\n";
        }
        try {
            enviar(mail, u.getEmail(), "System Lux: correo de prueba", texto);
        } catch (MailException e) {
            log.warn("Fallo el correo de prueba: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo enviar el correo. Revisa el servidor SMTP, el usuario y la contraseña.");
        }
    }

    // ------------------------------------------------------------------

    private void enviar(JavaMailSender mail, String para, String asunto, String texto) {
        SimpleMailMessage m = new SimpleMailMessage();
        String from = !remitente.isBlank() ? remitente : usuarioSmtp;
        if (from != null && !from.isBlank()) {
            m.setFrom(from);
        }
        m.setTo(para);
        m.setSubject(asunto);
        m.setText(texto);
        mail.send(m);
    }

    /** null si no hay nada que avisar. */
    private String resumenPara(User u, LocalDate hoy) {
        LocalDate hasta = hoy.plusDays(dias);

        List<Caso> casos = casoRepository.findByFechaLimiteNotNull().stream()
                .filter(c -> !"FINALIZADO".equals(c.getEstado()))
                .filter(c -> aplica(u, c))
                .toList();

        List<Caso> vencidos = casos.stream()
                .filter(c -> c.getFechaLimite().isBefore(hoy))
                .sorted(Comparator.comparing(Caso::getFechaLimite))
                .toList();
        List<Caso> proximos = casos.stream()
                .filter(c -> !c.getFechaLimite().isBefore(hoy) && !c.getFechaLimite().isAfter(hasta))
                .sorted(Comparator.comparing(Caso::getFechaLimite))
                .toList();
        List<Evento> eventos = eventoRepository.findByFechaBetween(hoy, hasta).stream()
                .filter(e -> e.getCaso() == null || aplica(u, e.getCaso()))
                .sorted(Comparator.comparing(Evento::getFecha)
                        .thenComparing(e -> e.getHora() == null ? java.time.LocalTime.MIN : e.getHora()))
                .toList();

        if (vencidos.isEmpty() && proximos.isEmpty() && eventos.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Hola ").append(u.getUsername()).append(",\n\n");
        sb.append("Este es tu resumen del ").append(hoy.format(FECHA)).append(".\n");

        if (!vencidos.isEmpty()) {
            sb.append("\nCASOS VENCIDOS (sin finalizar)\n");
            int n = 0;
            for (Caso c : vencidos) {
                if (n++ >= MAX_LINEAS) { sb.append("  ... y ").append(vencidos.size() - MAX_LINEAS).append(" más\n"); break; }
                long d = ChronoUnit.DAYS.between(c.getFechaLimite(), hoy);
                sb.append("  - ").append(etiqueta(c)).append(": venció el ").append(c.getFechaLimite().format(FECHA))
                  .append(" (hace ").append(d).append(d == 1 ? " día)\n" : " días)\n");
            }
        }
        if (!proximos.isEmpty()) {
            sb.append("\nFECHAS LÍMITE EN LOS PRÓXIMOS ").append(dias).append(" DÍAS\n");
            int n = 0;
            for (Caso c : proximos) {
                if (n++ >= MAX_LINEAS) { sb.append("  ... y ").append(proximos.size() - MAX_LINEAS).append(" más\n"); break; }
                sb.append("  - ").append(etiqueta(c)).append(": ").append(cuando(c.getFechaLimite(), hoy)).append("\n");
            }
        }
        if (!eventos.isEmpty()) {
            sb.append("\nEVENTOS Y AUDIENCIAS\n");
            int n = 0;
            for (Evento e : eventos) {
                if (n++ >= MAX_LINEAS) { sb.append("  ... y ").append(eventos.size() - MAX_LINEAS).append(" más\n"); break; }
                sb.append("  - ").append(cuando(e.getFecha(), hoy));
                if (e.getHora() != null) sb.append(" ").append(e.getHora().toString(), 0, 5);
                sb.append(": ").append(e.getTitulo());
                if (e.getCaso() != null) sb.append(" (").append(etiqueta(e.getCaso())).append(")");
                sb.append("\n");
            }
        }

        sb.append("\n--\nMensaje automático de System Lux. Por privacidad no incluye nombres de clientes.\n");
        return sb.toString();
    }

    /** Visibilidad sin sesion HTTP: confidenciales solo para ADMIN y su responsable; el abogado recibe lo suyo o lo no asignado. */
    private boolean aplica(User u, Caso c) {
        String rol = u.normalizedRole();
        boolean admin = "ADMIN".equals(rol);
        boolean responsable = u.getUsername().equals(c.getAbogadoResponsable());

        if (Boolean.TRUE.equals(c.getConfidencial()) && !admin && !responsable) {
            return false;
        }
        if ("ABOGADO".equals(rol)) {
            String r = c.getAbogadoResponsable();
            return r == null || r.isBlank() || responsable;
        }
        return true;
    }

    private String etiqueta(Caso c) {
        String num = c.getNumeroProceso() == null || c.getNumeroProceso().isBlank() ? "" : " [" + c.getNumeroProceso() + "]";
        return c.getTitulo() + num;
    }

    private String cuando(LocalDate fecha, LocalDate hoy) {
        long d = ChronoUnit.DAYS.between(hoy, fecha);
        String f = fecha.format(FECHA);
        if (d == 0) return "HOY (" + f + ")";
        if (d == 1) return "mañana (" + f + ")";
        return f + " (en " + d + " días)";
    }
}
