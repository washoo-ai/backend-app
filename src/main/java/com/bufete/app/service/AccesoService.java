package com.bufete.app.service;

import com.bufete.app.model.Caso;
import com.bufete.app.repository.CasoConfidencialView;
import com.bufete.app.repository.CasoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Set;

/**
 * Reglas de visibilidad y permisos por caso.
 *  - Ver: todos, salvo casos confidenciales (solo ADMIN y abogado responsable).
 *  - Gestionar (cambiar responsable/confidencialidad, honorarios, eliminar): ADMIN, o ABOGADO si es el
 *    responsable o el caso no tiene responsable.
 */
@Service
public class AccesoService {

    private final CasoRepository casoRepository;

    public AccesoService(CasoRepository casoRepository) {
        this.casoRepository = casoRepository;
    }

    public String usuario() {
        return ActividadService.usuarioActual();
    }

    /** ADMIN, ABOGADO o SECRETARIA ("" si no hay sesion). */
    public String rol() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return "";
        }
        for (GrantedAuthority a : auth.getAuthorities()) {
            String n = a.getAuthority();
            if (n != null && n.startsWith("ROLE_")) {
                return n.substring(5);
            }
        }
        return "";
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol());
    }

    public boolean esAbogado() {
        return "ABOGADO".equals(rol());
    }

    public boolean puedeVer(Caso c) {
        return c == null
                || !Boolean.TRUE.equals(c.getConfidencial())
                || esAdmin()
                || usuario().equals(c.getAbogadoResponsable());
    }

    /** Un caso que no puedes ver responde 404 (no se revela que existe). */
    public void exigirVer(Caso c) {
        if (!puedeVer(c)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Caso no encontrado");
        }
    }

    public boolean puedeGestionar(Caso c) {
        if (esAdmin()) {
            return true;
        }
        if (!esAbogado()) {
            return false;
        }
        String r = c.getAbogadoResponsable();
        return r == null || r.isBlank() || r.equals(usuario());
    }

    public void exigirGestion(Caso c) {
        if (!puedeGestionar(c)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo el abogado responsable o un administrador puede hacer esto");
        }
    }

    /** Ids de los casos confidenciales que el usuario actual NO puede ver. */
    @Transactional(readOnly = true)
    public Set<Long> casosOcultos() {
        if (esAdmin()) {
            return Set.of();
        }
        String u = usuario();
        Set<Long> ocultos = new HashSet<>();
        for (CasoConfidencialView v : casoRepository.findByConfidencialTrue()) {
            if (!u.equals(v.getAbogadoResponsable())) {
                ocultos.add(v.getId());
            }
        }
        return ocultos;
    }

    /** Busca el caso y verifica que el usuario pueda verlo (404 si no existe o es confidencial ajeno). */
    @Transactional(readOnly = true)
    public Caso casoVisible(Long id) {
        Caso c = casoRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Caso no encontrado"));
        exigirVer(c);
        return c;
    }
}
