package com.bufete.app.controller;

import com.bufete.app.dto.CasoRequest;
import com.bufete.app.model.Caso;
import com.bufete.app.service.CasoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/casos")
public class CasoController {

    private final CasoService service;

    public CasoController(CasoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Caso> listar() {
        return service.listar();
    }

    @GetMapping("/resumen")
    public Map<String, Long> resumen() {
        return service.contarPorEstado();
    }

    @GetMapping("/estado/{estado}")
    public List<Caso> obtenerPorEstado(@PathVariable("estado") String estado) {
        return service.obtenerPorEstado(estado);
    }

    @GetMapping("/fechas")
    public List<Caso> obtenerFechas() {
        return service.obtenerFechas();
    }

    @GetMapping("/{id}")
    public Caso buscar(@PathVariable("id") Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Caso crear(@Valid @RequestBody CasoRequest request) {
        return service.crear(request);
    }

    @PutMapping("/{id}")
    public Caso actualizar(@PathVariable("id") Long id, @Valid @RequestBody CasoRequest request) {
        return service.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
    }
}
