package pe.recordatorios.clientes.evento;

import java.time.LocalDateTime;

// comprobante.recibido (ms-telegram): archivoId = file_id de Telegram del voucher
public record ComprobanteEvento(Long deudaId, Long clienteId, String archivoId, LocalDateTime fecha) {
}
