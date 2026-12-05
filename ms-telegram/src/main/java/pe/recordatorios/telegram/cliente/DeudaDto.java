package pe.recordatorios.telegram.cliente;

import java.math.BigDecimal;
import java.time.LocalDate;

// comprobanteId: file_id del voucher en Telegram (null = sin voucher)
public record DeudaDto(Long id, Long clienteId, String concepto, BigDecimal monto,
                       LocalDate fechaVencimiento, String estado, String comprobanteId) {
}
