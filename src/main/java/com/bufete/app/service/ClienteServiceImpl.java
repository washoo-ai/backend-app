package com.bufete.app.service;

import com.bufete.app.dto.ClienteRequest;
import com.bufete.app.model.Cliente;
import com.bufete.app.repository.ClienteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository repo;

    public ClienteServiceImpl(ClienteRepository repo) {
        this.repo = repo;
    }

    @Override
    @Transactional
    public Cliente crearCliente(ClienteRequest r) {
        if (repo.existsByCedula(r.getCedula().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cédula o el RUC ya está registrado");
        }
        return repo.save(aplicar(new Cliente(), r));
    }

    @Override
    public List<Cliente> listarClientes() {
        return repo.findAll();
    }

    @Override
    public Cliente obtenerCliente(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    @Override
    @Transactional
    public Cliente actualizarCliente(Long id, ClienteRequest r) {
        Cliente c = obtenerCliente(id);
        if (repo.existsByCedulaAndIdNot(r.getCedula().trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cédula o el RUC pertenece a otro cliente");
        }
        return repo.save(aplicar(c, r));
    }

    @Override
    @Transactional
    public void eliminarCliente(Long id) {
        repo.delete(obtenerCliente(id));
        repo.flush(); // si tiene casos asociados, responde 409 en vez de 500
    }

    private Cliente aplicar(Cliente c, ClienteRequest r) {
        c.setCedula(r.getCedula().trim());
        c.setNombres(r.getNombres());
        c.setApellidos(r.getApellidos());
        c.setEdad(r.getEdad());
        c.setTelefono(r.getTelefono());
        c.setEstadoCivil(r.getEstadoCivil());
        c.setObservaciones(r.getObservaciones());
        return c;
    }
}
