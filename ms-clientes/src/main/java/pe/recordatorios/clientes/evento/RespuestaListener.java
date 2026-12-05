package pe.recordatorios.clientes.evento;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pe.recordatorios.clientes.service.DeudaService;

@Slf4j
@Component
@RequiredArgsConstructor
public class RespuestaListener {

    private final DeudaService deudaService;

    // Spring llama a este método cada vez que llega un mensaje a la cola
    @RabbitListener(queues = RabbitConfig.COLA_RESPUESTAS)
    public void alRecibir(RespuestaEvento e) {
        log.info("Respuesta recibida: {} de la deuda {}", e.tipo(), e.deudaId());
        if ("YA_PAGUE".equals(e.tipo()) && e.deudaId() != null) {
            deudaService.reportarPago(e.deudaId());
        }
        // COMPROBANTE llega aparte, por comprobante.recibido (alRecibirComprobante)
        // los demás tipos (PRORROGA, TEXTO...) solo los registra ms-seguimiento
    }

    // El cliente envió la foto o PDF del voucher por Telegram
    @RabbitListener(queues = RabbitConfig.COLA_COMPROBANTES)
    public void alRecibirComprobante(ComprobanteEvento e) {
        log.info("Voucher recibido de la deuda {}", e.deudaId());
        if (e.deudaId() != null && e.archivoId() != null) deudaService.guardarComprobante(e.deudaId(), e.clienteId(), e.archivoId());
    }
}