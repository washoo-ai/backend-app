package com.bufete.app.service;

import com.bufete.app.model.Caso;
import com.bufete.app.model.Documento;
import com.bufete.app.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Respaldo completo en un ZIP: datos.json (clientes, casos con honorarios, eventos, pagos, actividad,
 * feriados y usuarios SIN contrasenas ni secretos) + carpeta documentos/ con los archivos adjuntos.
 * Es una copia para guardar y consultar; no hay restauracion automatica.
 */
@Service
public class BackupService {

    private final ClienteRepository clienteRepository;
    private final CasoRepository casoRepository;
    private final EventoRepository eventoRepository;
    private final PagoRepository pagoRepository;
    private final ActividadRepository actividadRepository;
    private final FeriadoRepository feriadoRepository;
    private final UserRepository userRepository;
    private final DocumentoRepository documentoRepository;
    private final ObjectMapper mapper;

    public BackupService(ClienteRepository clienteRepository, CasoRepository casoRepository,
                         EventoRepository eventoRepository, PagoRepository pagoRepository,
                         ActividadRepository actividadRepository, FeriadoRepository feriadoRepository,
                         UserRepository userRepository, DocumentoRepository documentoRepository,
                         ObjectMapper mapper) {
        this.clienteRepository = clienteRepository;
        this.casoRepository = casoRepository;
        this.eventoRepository = eventoRepository;
        this.pagoRepository = pagoRepository;
        this.actividadRepository = actividadRepository;
        this.feriadoRepository = feriadoRepository;
        this.userRepository = userRepository;
        this.documentoRepository = documentoRepository;
        this.mapper = mapper;
    }

    public void escribirZip(OutputStream salida) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(salida)) {

            // 1) Archivos adjuntos (de uno en uno para no cargar todo en memoria)
            List<Map<String, Object>> metadatos = new ArrayList<>();
            for (Long id : documentoRepository.todosLosIds()) {
                Documento d = documentoRepository.findById(id).orElse(null);
                if (d == null) {
                    continue;
                }
                String ruta = "documentos/" + d.getId() + "_" + d.getNombre();
                zip.putNextEntry(new ZipEntry(ruta));
                if (d.getDatos() != null) {
                    zip.write(d.getDatos());
                }
                zip.closeEntry();

                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", d.getId());
                m.put("casoId", d.getCasoId());
                m.put("nombre", d.getNombre());
                m.put("tipoContenido", d.getTipoContenido());
                m.put("tamano", d.getTamano());
                m.put("subidoPor", d.getSubidoPor());
                m.put("fecha", d.getFecha());
                m.put("archivo", ruta);
                metadatos.add(m);
            }

            // 2) Datos
            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("generado", LocalDateTime.now().toString());
            datos.put("version", "System Lux 3");
            datos.put("clientes", clienteRepository.findAll());

            List<Map<String, Object>> casos = new ArrayList<>();
            for (Caso c : casoRepository.findAll()) {
                Map<String, Object> m = mapper.convertValue(c, new TypeReference<LinkedHashMap<String, Object>>() { });
                m.put("honorariosPactados", c.getHonorariosPactados()); // @JsonIgnore en la API normal
                casos.add(m);
            }
            datos.put("casos", casos);
            datos.put("eventos", eventoRepository.findAll());
            datos.put("pagos", pagoRepository.findAll());
            datos.put("actividades", actividadRepository.findAll());
            datos.put("feriados", feriadoRepository.findAll());
            datos.put("documentos", metadatos);

            List<Map<String, Object>> usuarios = new ArrayList<>();
            userRepository.findAll().forEach(u -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", u.getId());
                m.put("username", u.getUsername());
                m.put("role", u.normalizedRole());
                m.put("email", u.getEmail());
                m.put("mfaActivo", u.mfaActivo());
                usuarios.add(m);
            });
            datos.put("usuarios", usuarios);

            zip.putNextEntry(new ZipEntry("datos.json"));
            zip.write(mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(datos));
            zip.closeEntry();

            zip.putNextEntry(new ZipEntry("LEEME.txt"));
            zip.write(("Respaldo de System Lux\r\n"
                    + "datos.json   : clientes, casos, eventos, pagos, historial, feriados y usuarios (sin contrasenas).\r\n"
                    + "documentos/  : archivos adjuntos de los casos.\r\n"
                    + "Contiene informacion confidencial: guardalo en un lugar seguro.\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
    }
}
