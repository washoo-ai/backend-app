package com.bufete.app.controller;

import com.bufete.app.dto.IaBorradorRequest;
import com.bufete.app.dto.IaResponse;
import com.bufete.app.service.AsistenteIaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Solo ADMIN y ABOGADO (se exige en SecurityConfig). */
@RestController
@RequestMapping("/api/ia")
public class IaController {

    private final AsistenteIaService service;

    public IaController(AsistenteIaService service) {
        this.service = service;
    }

    @GetMapping("/estado")
    public Map<String, Boolean> estado() {
        return Map.of("disponible", service.disponible());
    }

    @PostMapping("/casos/{casoId}/resumen")
    public IaResponse resumen(@PathVariable("casoId") Long casoId) {
        return service.resumen(casoId);
    }

    @PostMapping("/casos/{casoId}/borrador")
    public IaResponse borrador(@PathVariable("casoId") Long casoId, @Valid @RequestBody IaBorradorRequest request) {
        return service.borrador(casoId, request.getInstrucciones());
    }
}
