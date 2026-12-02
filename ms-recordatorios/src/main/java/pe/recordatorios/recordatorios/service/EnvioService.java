package pe.recordatorios.recordatorios.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pe.recordatorios.recordatorios.cliente.ClientesClient;
import pe.recordatorios.recordatorios.evento.NotificacionResultado;
import pe.recordatorios.recordatorios.evento.RabbitConfig;
import pe.recordatorios.recordatorios.evento.RecordatorioListo;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.model.Recordatorio;
import pe.recordatorios.recordatorios.repository.RecordatorioRepository;

import java.time.LocalDateTime;

import static pe.recordatorios.recordatorios.model.EstadoRecordatorio.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnvioService {

    private final RecordatorioRepository repo;
    private final ClientesClient clientes;
    private final RabbitTemplate rabbit;

    // Cada 60 s (contados desde que termina la vuelta anterior) busca los avisos cuya hora ya llegó
    @Scheduled(fixedDelay = 60_000, initialDelay = 15_000)
    public void enviarPendientes() {
        for (var r : repo.findByEstadoAndFechaProgramadaLessThanEqual(PROGRAMADO, LocalDateTime.now())) {
            try {
                procesar(r);
            } catch (Exception ex) {   // ms-clientes caído: queda PROGRAMADO y se reintenta en la próxima vuelta
                log.warn("Recordatorio {} no procesado ({})", r.getId(), ex.getClass().getSimpleName());
            }
        }
    }

    private void procesar(Recordatorio r) {
        // 1) Se revisa la deuda justo antes de avisar: pudo pagarse después de programar el aviso
        var deuda = clientes.deudaOrNull(r.getDeudaId());
        if (deuda == null || "PAGADA".equals(deuda.estado())) {
            cambiar(r, CANCELADO);
            return;
        }
        if ("PAGO_REPORTADO".equals(deuda.estado())) {
            cambiar(r, PAUSADO);
            return;
        }

        // 2) Sin Telegram vinculado no hay a quién enviar → FALLIDO y se informa (ms-seguimiento lo registra)
        var cliente = clientes.cliente(r.getClienteId());
        if (cliente.telegramChatId() == null) {
            r.setError("Cliente sin Telegram vinculado");
            cambiar(r, FALLIDO);
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, "notificacion.resultado", new NotificacionResultado(
                    r.getId(), r.getClienteId(), r.getDeudaId(), null, false, r.getError(), LocalDateTime.now()));
            return;
        }

        // 3) Todo bien → EN_PROCESO (la tarea no lo vuelve a tomar) y se pide el mensaje a ms-ia
        cambiar(r, EN_PROCESO);
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, "recordatorio.listo", new RecordatorioListo(
                    r.getId(), r.getClienteId(), r.getDeudaId(), cliente.telegramChatId(),
                    cliente.nombres() + " " + cliente.apellidos(), deuda.concepto(), deuda.monto(),
                    deuda.fechaVencimiento(), r.getNivelRiesgo()));
        } catch (RuntimeException ex) {   // RabbitMQ caído: vuelve a PROGRAMADO para reintentar en la próxima vuelta
            cambiar(r, PROGRAMADO);
            throw ex;
        }
        log.info("Recordatorio {} enviado a generar mensaje", r.getId());
    }

    private void cambiar(Recordatorio r, EstadoRecordatorio estado) {
        r.setEstado(estado);
        repo.save(r);   // sin @Transactional aquí: save() guarda en su propia transacción
    }
}