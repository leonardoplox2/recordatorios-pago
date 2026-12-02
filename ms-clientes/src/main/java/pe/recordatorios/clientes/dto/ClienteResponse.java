package pe.recordatorios.clientes.dto;

import pe.recordatorios.clientes.model.Cliente;
import pe.recordatorios.clientes.model.Deuda;
import pe.recordatorios.clientes.model.EstadoDeuda;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ClienteResponse(
        Long id, String nombres, String apellidos, String dni,
        String email, String telefono, String direccion,
        Long telegramChatId, boolean telegramVinculado,
        String estadoPago, BigDecimal montoPendiente, LocalDateTime creadoEn) {

    // Convierte la entidad en respuesta. Nunca devolvemos la entidad directo:
    // expondría campos internos y Hibernate podría dar errores al serializar relaciones.
    public static ClienteResponse de(Cliente c) {
        var pendientes = c.getDeudas().stream()
                .filter(d -> d.getEstado() != EstadoDeuda.PAGADA)
                .toList();
        boolean moroso = pendientes.stream().anyMatch(d ->
                d.getEstado() == EstadoDeuda.VENCIDA || d.getEstado() == EstadoDeuda.INCUMPLIDA);
        String estadoPago = moroso ? "MOROSO" : pendientes.isEmpty() ? "AL_DIA" : "CON_DEUDA";
        BigDecimal monto = pendientes.stream()
                .map(Deuda::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ClienteResponse(c.getId(), c.getNombres(), c.getApellidos(), c.getDni(),
                c.getEmail(), c.getTelefono(), c.getDireccion(),
                c.getTelegramChatId(), c.getTelegramChatId() != null,
                estadoPago, monto, c.getCreadoEn());
    }
}