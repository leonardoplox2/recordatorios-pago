package pe.recordatorios.clientes.dto;

import pe.recordatorios.clientes.model.Deuda;
import pe.recordatorios.clientes.model.EstadoDeuda;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record DeudaResponse(
        Long id, Long clienteId, String clienteNombre, String concepto, BigDecimal monto,
        LocalDate fechaVencimiento, EstadoDeuda estado, LocalDate fechaPago,
        long diasParaVencer) {   // negativo = días de atraso

    public static DeudaResponse de(Deuda d) {
        var c = d.getCliente();
        return new DeudaResponse(d.getId(), c.getId(), c.getNombres() + " " + c.getApellidos(),
                d.getConcepto(), d.getMonto(), d.getFechaVencimiento(), d.getEstado(), d.getFechaPago(),
                ChronoUnit.DAYS.between(LocalDate.now(), d.getFechaVencimiento()));
    }
}