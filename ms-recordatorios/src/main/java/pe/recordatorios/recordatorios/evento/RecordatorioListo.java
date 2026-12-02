package pe.recordatorios.recordatorios.evento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordatorioListo(
        Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
        String clienteNombre, String concepto, BigDecimal monto,
        LocalDate fechaVencimiento, String nivelRiesgo) {
}