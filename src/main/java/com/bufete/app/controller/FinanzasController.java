package com.bufete.app.controller;

import com.bufete.app.dto.FinanzasResponse;
import com.bufete.app.dto.HonorariosRequest;
import com.bufete.app.dto.PagoRequest;
import com.bufete.app.service.FinanzasService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Solo ADMIN y ABOGADO (se exige en SecurityConfig). */
@RestController
public class FinanzasController {

    private final FinanzasService service;

    public FinanzasController(FinanzasService service) {
        this.service = service;
    }

    @GetMapping("/api/casos/{casoId}/finanzas")
    public FinanzasResponse resumen(@PathVariable("casoId") Long casoId) {
        return service.resumen(casoId);
    }

    @PutMapping("/api/casos/{casoId}/honorarios")
    public FinanzasResponse honorarios(@PathVariable("casoId") Long casoId,
                                       @Valid @RequestBody HonorariosRequest request) {
        return service.fijarHonorarios(casoId, request);
    }

    @PostMapping("/api/casos/{casoId}/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    public FinanzasResponse registrar(@PathVariable("casoId") Long casoId,
                                      @Valid @RequestBody PagoRequest request) {
        return service.registrar(casoId, request);
    }

    @DeleteMapping("/api/pagos/{id}")
    public FinanzasResponse eliminar(@PathVariable("id") Long id) {
        return service.eliminar(id);
    }
}
