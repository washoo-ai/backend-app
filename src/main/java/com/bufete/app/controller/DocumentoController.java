package com.bufete.app.controller;

import com.bufete.app.model.Documento;
import com.bufete.app.repository.DocumentoResumen;
import com.bufete.app.service.DocumentoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
public class DocumentoController {

    private final DocumentoService service;

    public DocumentoController(DocumentoService service) {
        this.service = service;
    }

    @GetMapping("/api/casos/{casoId}/documentos")
    public List<DocumentoResumen> listar(@PathVariable("casoId") Long casoId) {
        return service.listar(casoId);
    }

    @PostMapping(path = "/api/casos/{casoId}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Documento subir(@PathVariable("casoId") Long casoId,
                           @RequestParam("archivo") MultipartFile archivo) {
        return service.subir(casoId, archivo);
    }

    @GetMapping("/api/documentos/{id}/descargar")
    public ResponseEntity<byte[]> descargar(@PathVariable("id") Long id) {
        Documento d = service.descargar(id);

        MediaType tipo = MediaType.APPLICATION_OCTET_STREAM;
        try {
            if (d.getTipoContenido() != null && !d.getTipoContenido().isBlank()) {
                tipo = MediaType.parseMediaType(d.getTipoContenido());
            }
        } catch (Exception ignorado) {
            // se queda en octet-stream
        }

        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(d.getNombre(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(d.getDatos());
    }

    @DeleteMapping("/api/documentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
    }
}
