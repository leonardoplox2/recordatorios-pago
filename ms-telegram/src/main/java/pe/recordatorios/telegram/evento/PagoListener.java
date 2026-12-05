package pe.recordatorios.telegram.evento;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pe.recordatorios.telegram.bot.Botones;
import pe.recordatorios.telegram.tg.TelegramApi;

// Avisa al cliente cuando el administrador revisa su pago en el panel
@Slf4j
@Component
@RequiredArgsConstructor
public class PagoListener {

    private final TelegramApi api;

    @RabbitListener(queues = RabbitConfig.COLA_PAGOS)
    public void alRevisar(PagoRevisado p) {
        if (p.chatId() == null || p.resultado() == null) return;
        var deuda = "%s (S/ %.2f)".formatted(p.concepto(), p.monto());
        String error = switch (p.resultado()) {
            case "CONFIRMADO" -> api.enviar(p.chatId(),
                    "✅ Tu pago de %s fue confirmado. ¡Gracias por pagar!".formatted(deuda), null);
            // con botones: si sí pagó, puede reportarlo otra vez y enviar otro voucher
            case "RECHAZADO" -> api.enviar(p.chatId(), ("❌ No pudimos confirmar tu pago de %s: el pago no figura como recibido.%n"
                    + "Si ya pagaste, pulsa «Ya pagué» y envía de nuevo tu voucher.").formatted(deuda),
                    p.deudaId() != null ? Botones.deDeuda(p.deudaId()) : null);
            default -> null;
        };
        // Sin conexión con Telegram: se lanza para que RabbitMQ lo reintente (máx. 3 veces)
        if ("Telegram no disponible".equals(error)) throw new IllegalStateException(error);
        log.info("Pago de la deuda {} {} → {}", p.deudaId(), p.resultado(), error == null ? "avisado" : "no avisado: " + error);
    }
}
