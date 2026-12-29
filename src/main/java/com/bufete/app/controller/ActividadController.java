package com.bufete.app.controller;

import com.bufete.app.dto.PendientesResponse;
import com.bufete.app.dto.VistoRequest;
import com.bufete.app.model.Actividad;
import com.bufete.app.service.ActividadService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actividad")
public class ActividadController {

    private final ActividadService service;

    public ActividadController(ActividadService service) {
        this.service = service;
    }

    /** Cambios de OTROS usuarios que aun no has visto (el front lo consulta cada ~10 s). */
    @GetMapping("/pendientes")
    public PendientesResponse pendientes(Authentication auth) {
        return service.pendientes(auth.getName());
    }

    @PostMapping("/visto")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void visto(Authentication auth, @Valid @RequestBody VistoRequest request) {
        service.marcarVisto(auth.getName(), request.getHastaId());
    }

    /** Historial de un caso (quien cambio que y cuando). */
    @GetMapping("/caso/{casoId}")
    public List<Actividad> porCaso(@PathVariable("casoId") Long casoId) {
        return service.porCaso(casoId);
    }
}
