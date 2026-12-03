package pe.recordatorios.seguimiento.evento;

import java.time.LocalDateTime;

public record RespuestaRecibida(Long clienteId, Long deudaId, Long chatId, String tipo, String texto,
                                LocalDateTime fecha) {
}