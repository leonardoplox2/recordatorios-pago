package pe.recordatorios.recordatorios.evento;

import java.time.LocalDateTime;

// Lo publica ms-telegram tras intentar enviar (y este servicio si falla antes de enviar)
public record NotificacionResultado(
        Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
        boolean exito, String error, LocalDateTime fecha) {
}