package pe.recordatorios.telegram.cliente;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DeudaDto(Long id, Long clienteId, String concepto, BigDecimal monto,
                       LocalDate fechaVencimiento, String estado) {
}