package com.bufete.app.controller;

import com.bufete.app.dto.EventoRequest;
import com.bufete.app.model.Evento;
import com.bufete.app.service.EventoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoService service;

    public EventoController(EventoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Evento> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Evento crear(@Valid @RequestBody EventoRequest request) {
        return service.crear(request);
    }

    @GetMapping("/{id}")
    public Evento obtener(@PathVariable("id") Long id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public Evento actualizar(@PathVariable("id") Long id, @Valid @RequestBody EventoRequest request) {
        return service.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
    }

    @GetMapping("/fecha/{fecha}")
    public List<Evento> porFecha(
            @PathVariable("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.obtenerPorFecha(fecha);
    }
}
