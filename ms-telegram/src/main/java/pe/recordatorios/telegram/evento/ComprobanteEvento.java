package pe.recordatorios.telegram.evento;

import java.time.LocalDateTime;

// comprobante.recibido → ms-clientes guarda el voucher en la deuda.
// archivoId es el file_id de Telegram: sin el token del bot no sirve para descargar nada.
public record ComprobanteEvento(Long deudaId, Long clienteId, String archivoId, LocalDateTime fecha) {
}
