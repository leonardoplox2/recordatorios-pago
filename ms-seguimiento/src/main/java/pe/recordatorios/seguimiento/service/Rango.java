package pe.recordatorios.seguimiento.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Rango de días [desde, hasta], ambos incluidos
public record Rango(LocalDate desde, LocalDate hasta) {

    static final int DIAS_POR_DEFECTO = 30;

    /** Aplica los valores por defecto; 400 si desde > hasta. */
    public static Rango de(LocalDate desde, LocalDate hasta, LocalDate hoy) {
        if (hasta == null) hasta = (desde != null && desde.isAfter(hoy)) ? desde : hoy;
        if (desde == null) desde = hasta.minusDays(DIAS_POR_DEFECTO - 1);   // 30 días contando "hasta"
        if (desde.isAfter(hasta))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'desde' no puede ser posterior a 'hasta'");
        return new Rango(desde, hasta);
    }

    public LocalDateTime inicio() {   // 00:00 de "desde"
        return desde.atStartOfDay();
    }

    public LocalDateTime fin() {      // 00:00 del día siguiente a "hasta" (exclusivo)
        return hasta.plusDays(1).atStartOfDay();
    }
}
