package pe.recordatorios.telegram.evento;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import pe.recordatorios.telegram.bot.Botones;
import pe.recordatorios.telegram.tg.TelegramApi;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class MensajeListener {

    private static final int MAX_TELEGRAM = 4096;   // límite de Telegram por mensaje

    private final TelegramApi api;
    private final RabbitTemplate rabbit;

    @RabbitListener(queues = RabbitConfig.COLA)
    public void alRecibir(MensajeGenerado m) {
        String error;
        if (m.chatId() == null || m.texto() == null || m.texto().isBlank() || m.texto().length() > MAX_TELEGRAM) {
            error = "Mensaje inválido (sin chat o texto)";   // no se envía basura al cliente
        } else {
            error = api.enviar(m.chatId(), m.texto(), m.deudaId() != null ? Botones.deDeuda(m.deudaId()) : null);
        }

        // Avisa el resultado: ms-recordatorios marca ENVIADO/FALLIDO y ms-seguimiento lo registra
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, "notificacion.resultado", new NotificacionResultado(
                m.recordatorioId(), m.clienteId(), m.deudaId(), m.chatId(), error == null, error, LocalDateTime.now()));
        log.info("Recordatorio {} → {}", m.recordatorioId(), error == null ? "ENVIADO" : "FALLIDO: " + error);
    }
}