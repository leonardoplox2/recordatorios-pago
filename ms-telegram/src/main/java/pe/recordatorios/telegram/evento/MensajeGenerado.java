package pe.recordatorios.telegram.evento;

public record MensajeGenerado(Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
                              String texto, boolean generadoPorIa) {
}