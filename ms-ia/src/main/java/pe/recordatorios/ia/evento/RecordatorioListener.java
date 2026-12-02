package pe.recordatorios.ia.evento;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import pe.recordatorios.ia.mensaje.DatosMensaje;
import pe.recordatorios.ia.mensaje.RedactorMensajes;
import pe.recordatorios.ia.riesgo.NivelRiesgo;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecordatorioListener {

    private final RedactorMensajes redactor;
    private final RabbitTemplate rabbit;

    @RabbitListener(queues = RabbitConfig.COLA)
    public void alRecibir(RecordatorioListo r) {
        // Evento incompleto: reintentar no lo arregla → se registra y se descarta sin romper el listener
        if (r.clienteNombre() == null || r.clienteNombre().isBlank() || r.monto() == null || r.fechaVencimiento() == null) {
            log.error("Recordatorio {} incompleto (nombre, monto o fecha vacíos); no se genera mensaje", r.recordatorioId());
            return;
        }
        var nivel = r.nivelRiesgo() != null ? r.nivelRiesgo() : NivelRiesgo.MEDIO;
        var mensaje = redactor.redactar(
                new DatosMensaje(r.clienteNombre(), r.concepto(), r.monto(), r.fechaVencimiento(), nivel));

        rabbit.convertAndSend(RabbitConfig.EXCHANGE, "mensaje.generado", new MensajeGenerado(
                r.recordatorioId(), r.clienteId(), r.deudaId(), r.chatId(),
                mensaje.texto(), mensaje.generadoPorIa()));

        log.info("Mensaje del recordatorio {} generado (IA: {})", r.recordatorioId(), mensaje.generadoPorIa());
    }
}