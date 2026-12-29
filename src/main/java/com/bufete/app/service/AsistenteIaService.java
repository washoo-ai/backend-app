package com.bufete.app.service;

import com.bufete.app.dto.IaResponse;
import com.bufete.app.model.Actividad;
import com.bufete.app.model.Caso;
import com.bufete.app.repository.ActividadRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resumen y borradores con IA (API de Anthropic). Desactivado hasta definir ANTHROPIC_API_KEY.
 * Privacidad: solo se envian datos del caso (titulo, descripcion, estado, materia, tipo de accion, juzgado,
 * fechas e historial). NO se envian nombres de clientes, cedula, telefono, contraparte, numero de proceso
 * ni el contenido de los documentos adjuntos.
 */
@Service
public class AsistenteIaService {

    private static final Logger log = LoggerFactory.getLogger(AsistenteIaService.class);
    private static final String URL = "https://api.anthropic.com/v1/messages";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static final String AVISO =
            "Texto generado por IA. Es un borrador de apoyo: revísalo y verifica normas, citas y datos antes de usarlo.";

    private static final String SISTEMA =
            "Eres un asistente para abogados de un despacho en Ecuador. Respondes en español, de forma clara y "
                    + "profesional. No inventes artículos, leyes, sentencias ni citas: si no estás seguro de una norma, "
                    + "escribe [VERIFICAR] junto a ella. Si faltan datos para completar algo, deja un campo entre "
                    + "corchetes como [NOMBRE DEL CLIENTE]. Tu texto lo revisará un abogado antes de usarse.";

    private final AccesoService acceso;
    private final ActividadRepository actividadRepository;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ConcurrentHashMap<String, Integer> usoDiario = new ConcurrentHashMap<>();

    @Value("${app.ia.api-key:}")
    private String apiKey;

    @Value("${app.ia.model:claude-sonnet-5-5}")
    private String modelo;

    @Value("${app.ia.max-diario:50}")
    private int maxDiario;

    public AsistenteIaService(AccesoService acceso, ActividadRepository actividadRepository, ObjectMapper mapper) {
        this.acceso = acceso;
        this.actividadRepository = actividadRepository;
        this.mapper = mapper;
    }

    public boolean disponible() {
        return apiKey != null && !apiKey.isBlank();
    }

    public IaResponse resumen(Long casoId) {
        Caso c = acceso.casoVisible(casoId);
        String pedido = "Resume el siguiente caso para el abogado en máximo 200 palabras. Incluye: situación actual, "
                + "plazos próximos y 3 posibles próximos pasos.\n\n" + contexto(c);
        return new IaResponse(llamar(pedido), AVISO);
    }

    public IaResponse borrador(Long casoId, String instrucciones) {
        Caso c = acceso.casoVisible(casoId);
        String pedido = "Redacta un borrador según estas instrucciones del abogado:\n" + instrucciones.trim()
                + "\n\nDatos del caso:\n" + contexto(c);
        return new IaResponse(llamar(pedido), AVISO);
    }

    // ------------------------------------------------------------------

    private String contexto(Caso c) {
        StringBuilder sb = new StringBuilder();
        sb.append("Título: ").append(c.getTitulo()).append('\n');
        sb.append("Estado: ").append(c.getEstado()).append('\n');
        if (c.getMateria() != null) sb.append("Materia: ").append(c.getMateria()).append('\n');
        if (c.getTipoAccion() != null) sb.append("Tipo de acción: ").append(c.getTipoAccion()).append('\n');
        if (c.getJuzgado() != null) sb.append("Juzgado: ").append(c.getJuzgado()).append('\n');
        if (c.getFechaInicio() != null) sb.append("Fecha de inicio: ").append(c.getFechaInicio()).append('\n');
        if (c.getFechaLimite() != null) sb.append("Fecha límite: ").append(c.getFechaLimite()).append('\n');
        sb.append("Fecha de hoy: ").append(LocalDate.now(ZoneId.of("America/Guayaquil"))).append('\n');
        sb.append("Descripción:\n").append(c.getDescripcion() == null ? "(sin descripción)" : c.getDescripcion()).append('\n');

        List<Actividad> historial = new ArrayList<>(actividadRepository.findTop30ByCasoIdOrderByIdDesc(c.getId()));
        Collections.reverse(historial); // mas antiguo primero
        if (!historial.isEmpty()) {
            sb.append("\nHistorial reciente:\n");
            for (Actividad a : historial) {
                sb.append("- ").append(a.getFecha().format(FECHA_HORA)).append(" | ")
                  .append(a.getAccion()).append(" | ")
                  .append(a.getDetalle() == null ? "" : a.getDetalle()).append('\n');
            }
        }
        return sb.toString();
    }

    private String llamar(String pedido) {
        if (!disponible()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La función de IA no está configurada. El administrador debe definir ANTHROPIC_API_KEY.");
        }
        controlarUso();

        try {
            ObjectNode cuerpo = mapper.createObjectNode();
            cuerpo.put("model", modelo);
            cuerpo.put("max_tokens", 2000);
            cuerpo.put("system", SISTEMA);
            ArrayNode mensajes = cuerpo.putArray("messages");
            mensajes.addObject().put("role", "user").put("content", pedido);

            HttpRequest req = HttpRequest.newBuilder(URI.create(URL))
                    .timeout(Duration.ofSeconds(90))
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(cuerpo), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (resp.statusCode() / 100 != 2) {
                String detalle = resp.body() == null ? "" : resp.body().substring(0, Math.min(300, resp.body().length()));
                log.warn("La API de IA respondió {}: {}", resp.statusCode(), detalle);
                String mensaje = resp.statusCode() == 401
                        ? "La clave de IA no es válida. Avisa al administrador."
                        : "El servicio de IA no pudo responder (código " + resp.statusCode() + "). Intenta de nuevo.";
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, mensaje);
            }

            JsonNode raiz = mapper.readTree(resp.body());
            StringBuilder texto = new StringBuilder();
            for (JsonNode bloque : raiz.path("content")) {
                if ("text".equals(bloque.path("type").asText())) {
                    texto.append(bloque.path("text").asText());
                }
            }
            if (texto.length() == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El servicio de IA no devolvió texto.");
            }
            return texto.toString().trim();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La consulta a la IA fue interrumpida.");
        } catch (IOException e) {
            log.warn("Error de red al consultar la IA: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo conectar con el servicio de IA.");
        }
    }

    /** Tope diario por usuario para evitar gastos inesperados. */
    private void controlarUso() {
        String clave = acceso.usuario() + "|" + LocalDate.now(ZoneId.of("America/Guayaquil"));
        int usos = usoDiario.merge(clave, 1, Integer::sum);
        if (usos > maxDiario) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Llegaste al límite diario de consultas a la IA (" + maxDiario + ").");
        }
        if (usoDiario.size() > 1000) {
            String hoy = "|" + LocalDate.now(ZoneId.of("America/Guayaquil"));
            usoDiario.keySet().removeIf(k -> !k.endsWith(hoy));
        }
    }
}
