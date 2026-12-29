package com.bufete.app.service;

import com.bufete.app.model.Caso;
import com.bufete.app.model.Documento;
import com.bufete.app.repository.DocumentoRepository;
import com.bufete.app.repository.DocumentoResumen;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class DocumentoService {

    public static final long MAX_BYTES = 10L * 1024 * 1024;

    private static final Set<String> EXTENSIONES = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "txt", "rtf", "csv",
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "tif", "tiff");

    private final DocumentoRepository repository;
    private final AccesoService acceso;
    private final ActividadService actividadService;

    public DocumentoService(DocumentoRepository repository, AccesoService acceso, ActividadService actividadService) {
        this.repository = repository;
        this.acceso = acceso;
        this.actividadService = actividadService;
    }

    public List<DocumentoResumen> listar(Long casoId) {
        acceso.casoVisible(casoId);
        return repository.findByCasoIdOrderByIdDesc(casoId);
    }

    @Transactional
    public Documento subir(Long casoId, MultipartFile archivo) {
        Caso caso = acceso.casoVisible(casoId);

        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un archivo");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el límite de 10 MB");
        }

        String nombre = limpiarNombre(archivo.getOriginalFilename());
        String extension = extension(nombre);
        if (!EXTENSIONES.contains(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de archivo no permitido. Permitidos: PDF, Word, Excel, PowerPoint, texto e imágenes");
        }

        Documento d = new Documento();
        d.setCasoId(casoId);
        d.setNombre(nombre);
        d.setTipoContenido(archivo.getContentType());
        d.setTamano(archivo.getSize());
        try {
            d.setDatos(archivo.getBytes());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el archivo");
        }
        d.setSubidoPor(ActividadService.usuarioActual());
        d.setFecha(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        Documento guardado = repository.save(d);

        actividadService.registrar("DOCUMENTO", guardado.getId(), casoId, "SUBIDO",
                tituloSeguro(caso), nombre);
        return guardado;
    }

    /** Devuelve el documento con su contenido (para descargar). */
    public Documento descargar(Long id) {
        Documento d = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento no encontrado"));
        acceso.casoVisible(d.getCasoId());
        return d;
    }

    @Transactional
    public void eliminar(Long id) {
        Documento d = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento no encontrado"));
        Caso caso = acceso.casoVisible(d.getCasoId());
        repository.delete(d);
        actividadService.registrar("DOCUMENTO", id, d.getCasoId(), "ELIMINADO", tituloSeguro(caso), d.getNombre());
    }

    private String tituloSeguro(Caso c) {
        return c.getTitulo();
    }

    private String limpiarNombre(String original) {
        String n = original == null ? "" : original;
        int i = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (i >= 0) {
            n = n.substring(i + 1);
        }
        n = n.replaceAll("[\\p{Cntrl}\"<>:|?*]", "_").trim();
        if (n.isEmpty()) {
            n = "documento";
        }
        if (n.length() > 200) {
            String ext = extension(n);
            n = n.substring(0, 190) + (ext.isEmpty() ? "" : "." + ext);
        }
        return n;
    }

    private String extension(String nombre) {
        int i = nombre.lastIndexOf('.');
        return i < 0 ? "" : nombre.substring(i + 1).toLowerCase(Locale.ROOT);
    }
}
