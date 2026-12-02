package pe.recordatorios.recordatorios.model;

// PROGRAMADO → EN_PROCESO (ya se pidió el mensaje) → ENVIADO | FALLIDO
public enum EstadoRecordatorio {
    PROGRAMADO, EN_PROCESO, ENVIADO, FALLIDO, PAUSADO, CANCELADO
}