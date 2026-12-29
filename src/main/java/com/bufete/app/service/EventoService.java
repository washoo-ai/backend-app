package com.bufete.app.service;

import com.bufete.app.dto.EventoRequest;
import com.bufete.app.model.Evento;
import com.bufete.app.repository.EventoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EventoService {

    private final EventoRepository repository;
    private final ActividadService actividadService;
    private final AccesoService acceso;

    public EventoService(EventoRepository repository,
                         ActividadService actividadService,
                         AccesoService acceso) {
        this.repository = repository;
        this.actividadService = actividadService;
        this.acceso = acceso;
    }

    public List<Evento> listar() {
        return visibles(repository.findAll());
    }

    public Evento obtener(Long id) {
        Evento e = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
        if (e.getCaso() != null && !acceso.puedeVer(e.getCaso())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado");
        }
        return e;
    }

    @Transactional
    public Evento crear(EventoRequest r) {
        Evento guardado = repository.save(aplicar(new Evento(), r));
        registrar(guardado, "CREADO");
        return guardado;
    }

    @Transactional
    public Evento actualizar(Long id, EventoRequest r) {
        Evento guardado = repository.save(aplicar(obtener(id), r));
        registrar(guardado, "ACTUALIZADO");
        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {
        Evento e = obtener(id);
        repository.delete(e);
        repository.flush();
        registrar(e, "ELIMINADO");
    }

    public List<Evento> obtenerPorFecha(LocalDate fecha) {
        return visibles(repository.findByFecha(fecha));
    }

    private List<Evento> visibles(List<Evento> eventos) {
        Set<Long> ocultos = acceso.casosOcultos();
        if (ocultos.isEmpty()) {
            return eventos;
        }
        return eventos.stream()
                .filter(e -> e.getCaso() == null || !ocultos.contains(e.getCaso().getId()))
                .toList();
    }

    private Evento aplicar(Evento e, EventoRequest r) {
        e.setTitulo(r.getTitulo());
        e.setDescripcion(r.getDescripcion());
        e.setFecha(r.getFecha());
        e.setHora(r.getHora());
        e.setTipo(r.getTipo());
        e.setEstado(r.getEstado());
        if (r.getCasoId() == null) {
            e.setCaso(null);
        } else {
            try {
                e.setCaso(acceso.casoVisible(r.getCasoId()));
            } catch (ResponseStatusException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El caso no existe");
            }
        }
        return e;
    }

    private void registrar(Evento e, String accion) {
        Long casoId = e.getCaso() == null ? null : e.getCaso().getId();
        String detalle = "Fecha: " + e.getFecha() + (e.getHora() != null ? " " + e.getHora() : "");
        actividadService.registrar("EVENTO", e.getId(), casoId, accion, e.getTitulo(), detalle);
    }
}
