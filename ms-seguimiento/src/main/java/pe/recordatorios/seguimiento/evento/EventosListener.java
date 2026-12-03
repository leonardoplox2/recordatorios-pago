package pe.recordatorios.seguimiento.evento;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pe.recordatorios.seguimiento.service.RegistroService;

@Component
@RequiredArgsConstructor
public class EventosListener {

    private final RegistroService registro;

    @RabbitListener(queues = RabbitConfig.COLA_NOTIFICACIONES)
    public void alNotificar(NotificacionResultado n) {
        registro.registrarNotificacion(n);
    }

    @RabbitListener(queues = RabbitConfig.COLA_RESPUESTAS)
    public void alResponder(RespuestaRecibida r) {
        registro.registrarRespuesta(r);
    }
}