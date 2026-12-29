package com.bufete.app.controller;

import com.bufete.app.dto.FeriadoItem;
import com.bufete.app.dto.FeriadoRequest;
import com.bufete.app.dto.TerminoResponse;
import com.bufete.app.model.Feriado;
import com.bufete.app.repository.FeriadoRepository;
import com.bufete.app.service.ActividadService;
import com.bufete.app.service.TerminoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
public class TerminoController {

    private final TerminoService service;
    private final FeriadoRepository feriadoRepository;

    public TerminoController(TerminoService service, FeriadoRepository feriadoRepository) {
        this.service = service;
        this.feriadoRepository = feriadoRepository;
    }

    @GetMapping("/api/terminos/calcular")
    public TerminoResponse calcular(
            @RequestParam("inicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam("dias") int dias,
            @RequestParam(value = "tipo", defaultValue = "HABILES") String tipo,
            @RequestParam(value = "prorroga", defaultValue = "true") boolean prorroga) {
        return service.calcular(inicio, dias, tipo, prorroga);
    }

    /** Feriados oficiales (calculados) + los personalizados del año. */
    @GetMapping("/api/feriados")
    public List<FeriadoItem> listar(@RequestParam(value = "anio", required = false) Integer anio) {
        int a = anio != null ? anio : LocalDate.now().getYear();
        if (a < 2000 || a > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El año está fuera de rango");
        }
        List<FeriadoItem> items = new ArrayList<>();
        for (Map.Entry<LocalDate, String> e : service.oficiales(a).entrySet()) {
            items.add(new FeriadoItem(null, e.getKey(), e.getValue(), "OFICIAL"));
        }
        for (Feriado f : feriadoRepository.findByFechaBetweenOrderByFecha(LocalDate.of(a, 1, 1), LocalDate.of(a, 12, 31))) {
            items.add(new FeriadoItem(f.getId(), f.getFecha(), f.getDescripcion(), "PERSONALIZADO"));
        }
        items.sort(Comparator.comparing(FeriadoItem::fecha));
        return items;
    }

    @PostMapping("/api/feriados")
    @ResponseStatus(HttpStatus.CREATED)
    public FeriadoItem crear(@Valid @RequestBody FeriadoRequest request) {
        LocalDate fecha = request.getFecha();
        if (fecha.getYear() < 2000 || fecha.getYear() > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha está fuera de rango");
        }
        if (feriadoRepository.existsByFecha(fecha)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un día no laborable en esa fecha");
        }
        Feriado f = new Feriado();
        f.setFecha(fecha);
        f.setDescripcion(request.getDescripcion().trim());
        f.setCreadoPor(ActividadService.usuarioActual());
        Feriado g = feriadoRepository.save(f);
        return new FeriadoItem(g.getId(), g.getFecha(), g.getDescripcion(), "PERSONALIZADO");
    }

    @DeleteMapping("/api/feriados/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") Long id) {
        if (!feriadoRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Día no encontrado");
        }
        feriadoRepository.deleteById(id);
    }
}
