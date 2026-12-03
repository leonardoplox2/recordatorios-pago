package pe.recordatorios.seguimiento.dto;

import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;
import java.time.LocalDateTime;

public record EventoResponse(Long id, Categoria categoria, String tipo, Long clienteId, Long deudaId,
                             Long recordatorioId, Long chatId, String detalle, LocalDateTime fecha) {

    public static EventoResponse de(Evento e) {
        return new EventoResponse(e.getId(), e.getCategoria(), e.getTipo(), e.getClienteId(), e.getDeudaId(),
                e.getRecordatorioId(), e.getChatId(), e.getDetalle(), e.getFecha());
    }
}