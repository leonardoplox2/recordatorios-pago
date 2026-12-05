package pe.recordatorios.clientes.evento;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pe.recordatorios.clientes.model.Deuda;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class EventosDeuda {

    private final RabbitTemplate rabbit;

    // tipo: "creada" | "actualizada" | "cerrada"  → routing key "deuda.creada", etc.
    public void publicar(String tipo, Deuda d) {
        var evento = new DeudaEvento(d.getId(), d.getCliente().getId(), d.getFechaVencimiento(), d.getEstado());
        despuesDelCommit("deuda." + tipo, evento);
    }

    // El admin confirmó (CONFIRMADO) o rechazó (RECHAZADO) un pago: se avisa al cliente por Telegram
    public void pagoRevisado(Deuda d, String resultado) {
        var c = d.getCliente();
        if (c.getTelegramChatId() == null) return;   // sin Telegram vinculado no hay a quién avisar
        despuesDelCommit("pago.revisado", new PagoRevisado(d.getId(), c.getId(), c.getTelegramChatId(),
                d.getConcepto(), d.getMonto(), resultado, LocalDateTime.now()));
    }

    private void despuesDelCommit(String routingKey, Object evento) {
        // Se envía SOLO cuando la BD confirma la transacción (commit).
        // Si algo falla y se deshace, nadie recibe el aviso de un cambio que no existió.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                rabbit.convertAndSend(RabbitConfig.EXCHANGE, routingKey, evento);
            }
        });
    }
}