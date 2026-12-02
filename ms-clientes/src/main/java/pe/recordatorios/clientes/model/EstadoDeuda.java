package pe.recordatorios.clientes.model;

// Los estados posibles de una deuda (ver docs/api/ms-clientes.md)
public enum EstadoDeuda {
    PENDIENTE,        // creada, aún no vence
    VENCIDA,          // pasó la fecha sin pagar (lo pone el sistema)
    INCUMPLIDA,       // más de 30 días vencida (lo pone el sistema)
    PAGO_REPORTADO,   // el cliente presionó "Ya pagué" en Telegram
    PAGADA            // el admin confirmó el pago
}