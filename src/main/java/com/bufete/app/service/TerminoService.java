package com.bufete.app.service;

import com.bufete.app.dto.TerminoResponse;
import com.bufete.app.dto.TerminoResponse.DiaExcluido;
import com.bufete.app.model.Feriado;
import com.bufete.app.repository.FeriadoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Calculadora de terminos y plazos con los feriados nacionales de Ecuador.
 * Herramienta de APOYO: no reemplaza el criterio juridico ni el calendario oficial
 * (los "puentes" y suspensiones de labores se agregan manualmente como feriados personalizados).
 */
@Service
@Transactional(readOnly = true)
public class TerminoService {

    public static final String ADVERTENCIA =
            "Cálculo de apoyo. Los términos y plazos dependen de la ley aplicable, de la fecha y hora de la "
                    + "notificación y de las suspensiones decretadas por el Consejo de la Judicatura u otras "
                    + "autoridades. Verifica con el calendario oficial y con tu criterio jurídico antes de actuar.";

    private static final Locale ES = Locale.forLanguageTag("es-EC");

    private final FeriadoRepository feriadoRepository;

    public TerminoService(FeriadoRepository feriadoRepository) {
        this.feriadoRepository = feriadoRepository;
    }

    /**
     * @param tipo     HABILES (no cuenta sabados, domingos ni feriados) o CALENDARIO (cuenta todos los dias)
     * @param prorroga en CALENDARIO: si el ultimo dia no es laborable, pasa al siguiente dia laborable
     */
    public TerminoResponse calcular(LocalDate inicio, int dias, String tipo, boolean prorroga) {
        if (dias < 1 || dias > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los días deben estar entre 1 y 1000");
        }
        if (inicio.getYear() < 2000 || inicio.getYear() > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha está fuera de rango");
        }
        String t = tipo == null ? "HABILES" : tipo.toUpperCase(Locale.ROOT);
        if (!t.equals("HABILES") && !t.equals("CALENDARIO")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo debe ser HABILES o CALENDARIO");
        }

        Map<LocalDate, String> personalizados = new HashMap<>();
        for (Feriado f : feriadoRepository.findAllByOrderByFecha()) {
            personalizados.put(f.getFecha(), f.getDescripcion());
        }
        Map<Integer, Map<LocalDate, String>> oficialesPorAnio = new HashMap<>();

        List<DiaExcluido> excluidos = new ArrayList<>();
        LocalDate d = inicio; // el dia de la notificacion no se cuenta: el termino empieza al dia siguiente

        if (t.equals("HABILES")) {
            int contados = 0;
            while (contados < dias) {
                d = d.plusDays(1);
                String motivo = motivoNoLaborable(d, personalizados, oficialesPorAnio);
                if (motivo != null) {
                    excluidos.add(new DiaExcluido(d, motivo));
                } else {
                    contados++;
                }
            }
        } else {
            d = inicio.plusDays(dias);
            if (prorroga) {
                String motivo;
                while ((motivo = motivoNoLaborable(d, personalizados, oficialesPorAnio)) != null) {
                    excluidos.add(new DiaExcluido(d, motivo + " (se prorroga al siguiente día hábil)"));
                    d = d.plusDays(1);
                }
            }
        }

        return new TerminoResponse(inicio, dias, t, d,
                d.getDayOfWeek().getDisplayName(TextStyle.FULL, ES), excluidos, ADVERTENCIA);
    }

    /** Feriados nacionales de un año (calculados, incluida la Semana Santa y el Carnaval). */
    public Map<LocalDate, String> oficiales(int anio) {
        Map<LocalDate, String> m = new TreeMap<>();
        LocalDate pascua = pascua(anio);
        m.put(LocalDate.of(anio, 1, 1), "Año Nuevo");
        m.put(pascua.minusDays(48), "Lunes de Carnaval");
        m.put(pascua.minusDays(47), "Martes de Carnaval");
        m.put(pascua.minusDays(2), "Viernes Santo");
        m.put(LocalDate.of(anio, 5, 1), "Día del Trabajo");
        m.put(LocalDate.of(anio, 5, 24), "Batalla de Pichincha");
        m.put(LocalDate.of(anio, 8, 10), "Primer Grito de Independencia");
        m.put(LocalDate.of(anio, 10, 9), "Independencia de Guayaquil");
        m.put(LocalDate.of(anio, 11, 2), "Día de los Difuntos");
        m.put(LocalDate.of(anio, 11, 3), "Independencia de Cuenca");
        m.put(LocalDate.of(anio, 12, 25), "Navidad");
        return m;
    }

    /** Domingo de Pascua (algoritmo de Meeus/Jones/Butcher). */
    public static LocalDate pascua(int y) {
        int a = y % 19;
        int b = y / 100;
        int c = y % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int mes = (h + l - 7 * m + 114) / 31;
        int dia = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(y, mes, dia);
    }

    private String motivoNoLaborable(LocalDate d, Map<LocalDate, String> personalizados,
                                     Map<Integer, Map<LocalDate, String>> cache) {
        String extra = personalizados.get(d);
        if (extra != null) {
            return extra;
        }
        if (d.getDayOfWeek() == DayOfWeek.SATURDAY) {
            return "Sábado";
        }
        if (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return "Domingo";
        }
        return cache.computeIfAbsent(d.getYear(), this::oficiales).get(d);
    }
}
