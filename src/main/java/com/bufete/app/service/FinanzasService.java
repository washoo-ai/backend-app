package com.bufete.app.service;

import com.bufete.app.dto.FinanzasResponse;
import com.bufete.app.dto.HonorariosRequest;
import com.bufete.app.dto.PagoRequest;
import com.bufete.app.model.Caso;
import com.bufete.app.model.Pago;
import com.bufete.app.repository.CasoRepository;
import com.bufete.app.repository.PagoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Honorarios, abonos y gastos por caso. No registra actividad (es informacion economica sensible). */
@Service
@Transactional(readOnly = true)
public class FinanzasService {

    private final PagoRepository pagoRepository;
    private final CasoRepository casoRepository;
    private final AccesoService acceso;

    public FinanzasService(PagoRepository pagoRepository, CasoRepository casoRepository, AccesoService acceso) {
        this.pagoRepository = pagoRepository;
        this.casoRepository = casoRepository;
        this.acceso = acceso;
    }

    public FinanzasResponse resumen(Long casoId) {
        Caso caso = acceso.casoVisible(casoId);
        return armar(caso);
    }

    @Transactional
    public FinanzasResponse fijarHonorarios(Long casoId, HonorariosRequest r) {
        Caso caso = acceso.casoVisible(casoId);
        acceso.exigirGestion(caso);
        caso.setHonorariosPactados(r.getHonorariosPactados() == null ? null : escala(r.getHonorariosPactados()));
        casoRepository.save(caso);
        return armar(caso);
    }

    @Transactional
    public FinanzasResponse registrar(Long casoId, PagoRequest r) {
        Caso caso = acceso.casoVisible(casoId);

        Pago p = new Pago();
        p.setCasoId(casoId);
        p.setTipo(r.getTipo());
        p.setMonto(escala(r.getMonto()));
        p.setFecha(r.getFecha());
        p.setConcepto(limpiar(r.getConcepto()));
        p.setNumeroFactura(limpiar(r.getNumeroFactura()));
        p.setRegistradoPor(ActividadService.usuarioActual());
        p.setCreado(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        pagoRepository.save(p);
        return armar(caso);
    }

    @Transactional
    public FinanzasResponse eliminar(Long pagoId) {
        Pago p = pagoRepository.findById(pagoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimiento no encontrado"));
        Caso caso = acceso.casoVisible(p.getCasoId());
        pagoRepository.delete(p);
        pagoRepository.flush();
        return armar(caso);
    }

    private FinanzasResponse armar(Caso caso) {
        List<Pago> pagos = pagoRepository.findByCasoIdOrderByFechaDescIdDesc(caso.getId());
        BigDecimal abonos = suma(pagos, "ABONO");
        BigDecimal gastos = suma(pagos, "GASTO");
        BigDecimal pactado = caso.getHonorariosPactados();
        BigDecimal saldo = pactado == null ? null : pactado.subtract(abonos);
        return new FinanzasResponse(pactado, abonos, gastos, saldo, pagos);
    }

    private BigDecimal suma(List<Pago> pagos, String tipo) {
        return pagos.stream()
                .filter(p -> tipo.equals(p.getTipo()))
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal escala(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private String limpiar(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
