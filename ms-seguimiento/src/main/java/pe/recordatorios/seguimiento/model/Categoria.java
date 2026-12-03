package pe.recordatorios.seguimiento.model;

public enum Categoria {
    NOTIFICACION,   // resultado de un envío (ENVIADO | FALLIDO)
    RESPUESTA       // lo que hizo el cliente en Telegram (YA_PAGUE, PRORROGA...)
}