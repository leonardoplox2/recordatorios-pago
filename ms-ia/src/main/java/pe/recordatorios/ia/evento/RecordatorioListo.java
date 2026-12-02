package pe.recordatorios.ia.evento;

import pe.recordatorios.ia.riesgo.NivelRiesgo;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordatorioListo(
        Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
        String clienteNombre, String concepto, BigDecimal monto,
        LocalDate fechaVencimiento, NivelRiesgo nivelRiesgo) {
}