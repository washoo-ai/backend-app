package com.bufete.app.service;

import com.bufete.app.dto.CasoRequest;
import com.bufete.app.model.Caso;
import com.bufete.app.model.User;
import com.bufete.app.repository.CasoRepository;
import com.bufete.app.repository.ClienteRepository;
import com.bufete.app.repository.DocumentoRepository;
import com.bufete.app.repository.PagoRepository;
import com.bufete.app.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CasoService {

    private final CasoRepository repository;
    private final ClienteRepository clienteRepository;
    private final UserRepository userRepository;
    private final DocumentoRepository documentoRepository;
    private final PagoRepository pagoRepository;
    private final ActividadService actividadService;
    private final AccesoService acceso;
    private final TerminoService terminoService;

    public CasoService(CasoRepository repository,
                       ClienteRepository clienteRepository,
                       UserRepository userRepository,
                       DocumentoRepository documentoRepository,
                       PagoRepository pagoRepository,
                       ActividadService actividadService,
                       AccesoService acceso,
                       TerminoService terminoService) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.userRepository = userRepository;
        this.documentoRepository = documentoRepository;
        this.pagoRepository = pagoRepository;
        this.actividadService = actividadService;
        this.acceso = acceso;
        this.terminoService = terminoService;
    }

    public List<Caso> listar() {
        return visibles(repository.findAll());
    }

    public Caso buscar(Long id) {
        Caso c = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Caso no encontrado"));
        acceso.exigirVer(c);
        return c;
    }

    @Transactional
    public Caso crear(CasoRequest r) {
        Caso c = new Caso();

        String responsable = limpiar(r.getAbogadoResponsable());
        if (responsable == null && acceso.esAbogado()) {
            responsable = acceso.usuario(); // el abogado que crea el caso queda como responsable
        }
        boolean puedeMarcarConfidencial = acceso.esAdmin() || acceso.esAbogado();

        aplicar(c, r, validarResponsable(responsable),
                puedeMarcarConfidencial && Boolean.TRUE.equals(r.getConfidencial()));
        marcar(c);
        Caso guardado = repository.save(c);

        actividadService.registrar("CASO", guardado.getId(), guardado.getId(), "CREADO",
                guardado.getTitulo(), "Cliente: " + nombreCliente(guardado));
        return guardado;
    }

    @Transactional
    public Caso actualizar(Long id, CasoRequest r) {
        Caso c = buscar(id);
        verificarConflicto(c, r);

        // Solo quien gestiona el caso puede cambiar responsable y confidencialidad
        boolean gestiona = acceso.puedeGestionar(c);
        String responsable = gestiona ? validarResponsable(limpiar(r.getAbogadoResponsable()))
                                      : c.getAbogadoResponsable();
        boolean confidencial = gestiona ? Boolean.TRUE.equals(r.getConfidencial())
                                        : Boolean.TRUE.equals(c.getConfidencial());

        String estadoAnterior = c.getEstado();
        List<String> cambios = diferencias(c, r, responsable, confidencial);

        aplicar(c, r, responsable, confidencial);

        if (cambios.isEmpty()) {
            return c; // no cambio nada: no se registra actividad ni se mueve la fecha
        }

        marcar(c);
        Caso guardado = repository.save(c);

        boolean cambioEstado = !Objects.equals(estadoAnterior, guardado.getEstado());
        String detalle;
        if (cambioEstado) {
            detalle = estadoAnterior + " → " + guardado.getEstado();
            if ("FINALIZADO".equals(guardado.getEstado()) && guardado.getUbicacionArchivo() != null) {
                detalle += " · Archivo físico: " + guardado.getUbicacionArchivo();
            } else if (cambios.size() > 1) {
                detalle += " (y otros cambios)";
            }
        } else {
            detalle = "Cambios: " + String.join(", ", cambios);
        }

        actividadService.registrar("CASO", id, id,
                cambioEstado ? "ESTADO_CAMBIADO" : "ACTUALIZADO",
                guardado.getTitulo(), detalle);
        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {
        Caso c = buscar(id);
        acceso.exigirGestion(c);

        String titulo = Boolean.TRUE.equals(c.getConfidencial()) ? "Caso confidencial" : c.getTitulo();

        documentoRepository.borrarPorCaso(id);
        pagoRepository.borrarPorCaso(id);
        repository.delete(c);
        repository.flush(); // si tiene eventos asociados, falla aqui (409) y se deshace todo

        actividadService.registrar("CASO", id, id, "ELIMINADO", titulo, null);
    }

    public Map<String, Long> contarPorEstado() {
        List<Caso> casos = listar();
        Map<String, Long> datos = new LinkedHashMap<>();
        datos.put("activos", casos.stream().filter(c -> "ACTIVO".equals(c.getEstado())).count());
        datos.put("proceso", casos.stream().filter(c -> "EN_PROCESO".equals(c.getEstado())).count());
        datos.put("finalizados", casos.stream().filter(c -> "FINALIZADO".equals(c.getEstado())).count());
        return datos;
    }

    public List<Caso> obtenerPorEstado(String estado) {
        return visibles(repository.findByEstado(estado));
    }

    public List<Caso> obtenerFechas() {
        return visibles(repository.findByFechaLimiteNotNull());
    }

    // ------------------------------------------------------------------

    private List<Caso> visibles(List<Caso> casos) {
        Set<Long> ocultos = acceso.casosOcultos();
        if (ocultos.isEmpty()) {
            return casos;
        }
        return casos.stream().filter(c -> !ocultos.contains(c.getId())).toList();
    }

    private Caso aplicar(Caso c, CasoRequest r, String responsable, boolean confidencial) {
        c.setTitulo(r.getTitulo().trim());
        c.setDescripcion(r.getDescripcion());
        c.setEstado(r.getEstado());
        c.setFechaInicio(r.getFechaInicio());
        aplicarTermino(c, r);
        c.setUbicacionArchivo(limpiar(r.getUbicacionArchivo()));
        c.setNumeroProceso(limpiar(r.getNumeroProceso()));
        c.setJuzgado(limpiar(r.getJuzgado()));
        c.setMateria(limpiar(r.getMateria()));
        c.setTipoAccion(limpiar(r.getTipoAccion()));
        c.setContraparte(limpiar(r.getContraparte()));
        c.setAbogadoResponsable(responsable);
        c.setConfidencial(confidencial);
        c.setCliente(clienteRepository.findById(r.getClienteId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cliente no existe")));
        return c;
    }

    /**
     * Fecha limite y termino de ley. Si llegan los dias del termino, se guardan junto con el tipo de conteo
     * y la fecha de notificacion; y si ademas no se indico la fecha limite, se calcula aqui.
     * Sin dias, el termino se borra y la fecha limite es la elegida a mano.
     */
    private void aplicarTermino(Caso c, CasoRequest r) {
        LocalDate limite = r.getFechaLimite();

        if (r.getTerminoDias() == null) {
            c.setTerminoDias(null);
            c.setTerminoTipo(null);
            c.setTerminoNotificacion(null);
            c.setFechaLimite(limite);
            return;
        }

        String tipo = r.getTerminoTipo() == null ? "HABILES" : r.getTerminoTipo();
        LocalDate notificacion = r.getTerminoNotificacion() != null
                ? r.getTerminoNotificacion() : r.getFechaInicio();
        if (notificacion == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para calcular el término indica la fecha de notificación o la fecha de inicio");
        }
        if (limite == null) {
            limite = terminoService.calcular(notificacion, r.getTerminoDias(), tipo, true).vencimiento();
        }

        c.setTerminoDias(r.getTerminoDias());
        c.setTerminoTipo(tipo);
        c.setTerminoNotificacion(notificacion);
        c.setFechaLimite(limite);
    }

    /** El responsable debe ser un usuario existente con rol ADMIN o ABOGADO. */
    private String validarResponsable(String username) {
        if (username == null) {
            return null;
        }
        User u = userRepository.findByUsername(username).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El abogado responsable no existe"));
        String rol = u.normalizedRole();
        if (!"ADMIN".equals(rol) && !"ABOGADO".equals(rol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El responsable debe ser un abogado o un administrador");
        }
        return u.getUsername();
    }

    private void marcar(Caso c) {
        c.setFechaActualizacion(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        c.setActualizadoPor(ActividadService.usuarioActual());
    }

    /** Si alguien modifico el caso despues de que este usuario lo abrio, no se sobrescribe en silencio. */
    private void verificarConflicto(Caso c, CasoRequest r) {
        LocalDateTime base = r.getFechaActualizacionBase();
        LocalDateTime actual = c.getFechaActualizacion();

        if (base != null && actual != null && !base.equals(actual)) {
            String quien = c.getActualizadoPor() != null ? c.getActualizadoPor() : "otro usuario";
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este caso fue modificado por " + quien
                            + " mientras lo editabas. Recarga el caso para ver los cambios antes de guardar.");
        }
    }

    private List<String> diferencias(Caso c, CasoRequest r, String responsable, boolean confidencial) {
        List<String> d = new ArrayList<>();
        if (!Objects.equals(c.getTitulo(), r.getTitulo().trim())) d.add("título");
        if (!Objects.equals(vacio(c.getDescripcion()), vacio(r.getDescripcion()))) d.add("descripción");
        if (!Objects.equals(c.getEstado(), r.getEstado())) d.add("estado");
        if (!Objects.equals(c.getFechaInicio(), r.getFechaInicio())) d.add("fecha de inicio");
        if (!Objects.equals(c.getFechaLimite(), r.getFechaLimite())) d.add("fecha límite");
        if (!Objects.equals(c.getTerminoDias(), r.getTerminoDias())
                || (r.getTerminoDias() != null
                    && !Objects.equals(c.getTerminoTipo(), r.getTerminoTipo()))) d.add("término");
        if (!Objects.equals(vacio(c.getUbicacionArchivo()), vacio(limpiar(r.getUbicacionArchivo())))) d.add("ubicación del archivo físico");
        Long clienteActual = c.getCliente() == null ? null : c.getCliente().getId();
        if (!Objects.equals(clienteActual, r.getClienteId())) d.add("cliente");
        if (!Objects.equals(vacio(c.getNumeroProceso()), vacio(limpiar(r.getNumeroProceso())))) d.add("número de proceso");
        if (!Objects.equals(vacio(c.getJuzgado()), vacio(limpiar(r.getJuzgado())))) d.add("juzgado");
        if (!Objects.equals(vacio(c.getMateria()), vacio(limpiar(r.getMateria())))) d.add("materia");
        if (!Objects.equals(vacio(c.getTipoAccion()), vacio(limpiar(r.getTipoAccion())))) d.add("tipo de acción");
        if (!Objects.equals(vacio(c.getContraparte()), vacio(limpiar(r.getContraparte())))) d.add("contraparte");
        if (!Objects.equals(vacio(c.getAbogadoResponsable()), vacio(responsable))) d.add("abogado responsable");
        if (Boolean.TRUE.equals(c.getConfidencial()) != confidencial) d.add("confidencialidad");
        return d;
    }

    private String limpiar(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private String vacio(String s) {
        return s == null ? "" : s;
    }

    private String nombreCliente(Caso c) {
        return c.getCliente() == null ? "-" : c.getCliente().getNombres() + " " + c.getCliente().getApellidos();
    }
}
