package pe.recordatorios.telegram.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pe.recordatorios.telegram.cliente.ClientesClient;
import pe.recordatorios.telegram.tg.TelegramApi;

import java.time.Duration;

// El panel muestra el voucher de una deuda: se descarga de Telegram en el momento
// (la imagen no se guarda en nuestras bases de datos, solo su file_id en ms-clientes)
@RestController
@RequiredArgsConstructor
public class ComprobanteController {

    private final ClientesClient clientes;
    private final TelegramApi api;

    @GetMapping("/api/telegram/comprobantes/{deudaId}")
    public ResponseEntity<byte[]> comprobante(@PathVariable Long deudaId) {
        var deuda = clientes.deudaOrNull(deudaId);
        if (deuda == null || deuda.comprobanteId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La deuda " + deudaId + " no tiene voucher");
        }
        var archivo = api.descargar(deuda.comprobanteId());
        if (archivo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo obtener el voucher de Telegram");
        }
        boolean verEnNavegador = !archivo.contentType().equals("application/octet-stream");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.contentType()))
                .header("Content-Disposition", (verEnNavegador ? ContentDisposition.inline() : ContentDisposition.attachment())
                        .filename("voucher-deuda-" + deudaId).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .body(archivo.bytes());
    }
}
