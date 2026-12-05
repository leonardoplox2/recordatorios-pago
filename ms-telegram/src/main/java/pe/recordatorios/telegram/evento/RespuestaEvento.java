package pe.recordatorios.telegram.evento;

import java.time.LocalDateTime;

// tipo: YA_PAGUE | PRORROGA | CONSULTA | TEXTO | VINCULACION | COMPROBANTE
public record RespuestaEvento(Long clienteId, Long deudaId, Long chatId, String tipo, String texto,
                              LocalDateTime fecha) {
}