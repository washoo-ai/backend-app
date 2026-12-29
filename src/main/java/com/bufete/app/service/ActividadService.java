package com.bufete.app.service;

import com.bufete.app.dto.PendientesResponse;
import com.bufete.app.model.Actividad;
import com.bufete.app.model.User;
import com.bufete.app.repository.ActividadRepository;
import com.bufete.app.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ActividadService {

    private final ActividadRepository repository;
    private final UserRepository userRepository;
    private final AccesoService acceso;

    public ActividadService(ActividadRepository repository, UserRepository userRepository, AccesoService acceso) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.acceso = acceso;
    }

    /** Usuario autenticado en la peticion actual. */
    public static String usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth == null || auth.getName() == null) ? "sistema" : auth.getName();
    }

    @Transactional
    public void registrar(String entidad, Long entidadId, Long casoId,
                          String accion, String titulo, String detalle) {
        Actividad a = new Actividad();
        a.setEntidad(entidad);
        a.setEntidadId(entidadId);
        a.setCasoId(casoId);
        a.setAccion(accion);
        a.setTitulo(recortar(titulo, 255));
        a.setDetalle(recortar(detalle, 500));
        a.setUsuario(usuarioActual());
        a.setFecha(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        repository.save(a);
    }

    /** Cambios hechos por OTROS usuarios que este usuario aun no ha visto (sin los de casos que no puede ver). */
    @Transactional
    public PendientesResponse pendientes(String username) {
        User u = usuario(username);
        long maxId = repository.maxId();

        // Primera vez de este usuario: se empieza "desde ahora" para no inundarlo con historial
        if (u.getUltimaActividadVista() == null) {
            u.setUltimaActividadVista(maxId);
            userRepository.save(u);
            return new PendientesResponse(maxId, List.of());
        }

        List<Actividad> items = repository
                .findTop100ByIdGreaterThanAndUsuarioNotOrderByIdAsc(u.getUltimaActividadVista(), username);

        long ultimo = items.isEmpty()
                ? Math.max(maxId, u.getUltimaActividadVista())
                : items.get(items.size() - 1).getId();

        Set<Long> ocultos = acceso.casosOcultos();
        List<Actividad> visibles = ocultos.isEmpty()
                ? items
                : items.stream().filter(a -> a.getCasoId() == null || !ocultos.contains(a.getCasoId())).toList();

        // Si todo lo pendiente era de casos ocultos, se avanza el puntero para no quedar atascado
        if (visibles.isEmpty() && !items.isEmpty()) {
            u.setUltimaActividadVista(ultimo);
            userRepository.save(u);
        }

        return new PendientesResponse(ultimo, visibles);
    }

    @Transactional
    public void marcarVisto(String username, Long hastaId) {
        User u = usuario(username);
        long actual = u.getUltimaActividadVista() == null ? 0L : u.getUltimaActividadVista();
        if (hastaId > actual) {
            u.setUltimaActividadVista(hastaId);
            userRepository.save(u);
        }
    }

    public List<Actividad> porCaso(Long casoId) {
        acceso.casoVisible(casoId); // 404 si no existe o es confidencial ajeno
        return repository.findTop30ByCasoIdOrderByIdDesc(casoId);
    }

    private User usuario(String username) {
        return userRepository.findByUsername(username).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private String recortar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
