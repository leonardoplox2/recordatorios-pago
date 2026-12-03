package pe.recordatorios.seguimiento.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.recordatorios.seguimiento.evento.NotificacionResultado;
import pe.recordatorios.seguimiento.evento.RespuestaRecibida;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;
import pe.recordatorios.seguimiento.repository.EventoRepository;

import java.time.LocalDateTime;

// Convierte cada evento de RabbitMQ en una fila del historial
@Service
@RequiredArgsConstructor
public class RegistroService {

    static final int MAX_DETALLE = 500;
    static final int MAX_TIPO = 15;

    private final EventoRepository repo;

    public Evento registrarNotificacion(NotificacionResultado n) {
        var e = nuevo(Categoria.NOTIFICACION, n.exito() ? "ENVIADO" : "FALLIDO",
                n.clienteId(), n.deudaId(), n.chatId(), n.error(), n.fecha());
        e.setRecordatorioId(n.recordatorioId());
        return repo.save(e);
    }

    public Evento registrarRespuesta(RespuestaRecibida r) {
        return repo.save(nuevo(Categoria.RESPUESTA, r.tipo(),
                r.clienteId(), r.deudaId(), r.chatId(), r.texto(), r.fecha()));
    }

    private static Evento nuevo(Categoria categoria, String tipo, Long clienteId, Long deudaId, Long chatId,
                                String detalle, LocalDateTime fecha) {
        var e = new Evento();
        e.setCategoria(categoria);
        // tipo es obligatorio (máx. 15): uno vacío o desconocido no debe hacer perder el registro
        e.setTipo(tipo == null || tipo.isBlank() ? "DESCONOCIDO" : tipo.length() > MAX_TIPO ? tipo.substring(0, MAX_TIPO) : tipo);
        e.setClienteId(clienteId);
        e.setDeudaId(deudaId);
        e.setChatId(chatId);
        e.setDetalle(detalle != null && detalle.length() > MAX_DETALLE ? detalle.substring(0, MAX_DETALLE) : detalle);
        e.setFecha(fecha != null ? fecha : LocalDateTime.now());   // sin fecha → hora de llegada
        return e;
    }
}