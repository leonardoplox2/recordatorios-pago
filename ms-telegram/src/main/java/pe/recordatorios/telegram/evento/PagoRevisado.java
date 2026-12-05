package pe.recordatorios.telegram.evento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// pago.revisado (ms-clientes). resultado: CONFIRMADO | RECHAZADO
public record PagoRevisado(Long deudaId, Long clienteId, Long chatId, String concepto, BigDecimal monto,
                           String resultado, LocalDateTime fecha) {
}
