package pe.recordatorios.telegram.evento;

import java.time.LocalDateTime;

public record NotificacionResultado(Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
                                    boolean exito, String error, LocalDateTime fecha) {
}