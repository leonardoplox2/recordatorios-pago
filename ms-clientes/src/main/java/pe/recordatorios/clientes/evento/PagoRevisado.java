package pe.recordatorios.clientes.evento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// pago.revisado → ms-telegram avisa al cliente. resultado: CONFIRMADO | RECHAZADO
public record PagoRevisado(Long deudaId, Long clienteId, Long chatId, String concepto, BigDecimal monto,
                           String resultado, LocalDateTime fecha) {
}
