package pe.recordatorios.recordatorios.evento;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import pe.recordatorios.recordatorios.service.ProgramadorService;

@Component
@RequiredArgsConstructor
public class DeudaListener {

    private final ProgramadorService programador;

    // La routing key dice qué pasó con la deuda
    @RabbitListener(queues = RabbitConfig.COLA_DEUDAS)
    public void alCambiarDeuda(DeudaEvento e, @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String clave) {
        if ("deuda.cerrada".equals(clave)) {
            programador.cancelar(e.deudaId());
        } else {
            programador.programar(e, "deuda.creada".equals(clave));
        }
    }
}