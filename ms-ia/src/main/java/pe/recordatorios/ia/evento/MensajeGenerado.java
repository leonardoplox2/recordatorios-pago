package pe.recordatorios.ia.evento;

// Solo lo necesario para enviar: a quién (chatId), qué (texto) y de qué deuda (para los botones)
public record MensajeGenerado(
        Long recordatorioId, Long clienteId, Long deudaId, Long chatId,
        String texto, boolean generadoPorIa) {
}