package pe.recordatorios.recordatorios.evento;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.repository.RecordatorioRepository;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResultadoListener {

    static final String TELEGRAM_CAIDO = "Telegram no disponible";   // contrato con ms-telegram

    private final RecordatorioRepository repo;

    @RabbitListener(queues = RabbitConfig.COLA_RESULTADOS)
    public void alRecibir(NotificacionResultado n) {
        // Solo se acepta si esperaba resultado: uno tardío o repetido no pisa CANCELADO/ENVIADO
        repo.findById(n.recordatorioId()).filter(r -> r.getEstado() == EstadoRecordatorio.EN_PROCESO).ifPresent(r -> {
            if (n.exito()) {
                r.setEstado(EstadoRecordatorio.ENVIADO);
                r.setEnviadoEn(n.fecha() != null ? n.fecha() : LocalDateTime.now());
            } else if (TELEGRAM_CAIDO.equals(n.error())) {   // falla temporal (sin internet): se reintenta en 5 min
                r.setEstado(EstadoRecordatorio.PROGRAMADO);
                r.setFechaProgramada(LocalDateTime.now().plusMinutes(5));
                r.setError(n.error());
            } else {
                r.setEstado(EstadoRecordatorio.FALLIDO);
                r.setError(abreviar(n.error()));   // la columna admite 300 caracteres
            }
            repo.save(r);
            log.info("Recordatorio {} → {}", r.getId(), r.getEstado());
        });
    }

    private static String abreviar(String s) {
        return s == null || s.length() <= 300 ? s : s.substring(0, 300);
    }
}