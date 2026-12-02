package pe.recordatorios.telegram.tg;

import com.fasterxml.jackson.annotation.JsonProperty;

// Solo los campos que usamos de la Bot API (el resto del JSON se ignora)
public final class TgTipos {

    private TgTipos() {}

    // Toda respuesta de Telegram: { ok, result, description }
    public record Respuesta<T>(boolean ok, T result, String description) {}

    public record Update(@JsonProperty("update_id") long updateId, Message message,
                         @JsonProperty("callback_query") CallbackQuery callbackQuery) {}

    public record Message(Chat chat, String text) {}

    public record Chat(long id) {}

    // Cuando el cliente pulsa un botón: data = "PAGUE:15"
    public record CallbackQuery(String id, Message message, String data) {}
}