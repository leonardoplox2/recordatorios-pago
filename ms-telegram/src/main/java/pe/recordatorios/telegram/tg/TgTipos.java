package pe.recordatorios.telegram.tg;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// Solo los campos que usamos de la Bot API (el resto del JSON se ignora)
public final class TgTipos {

    private TgTipos() {}

    // Toda respuesta de Telegram: { ok, result, description }
    public record Respuesta<T>(boolean ok, T result, String description) {}

    public record Update(@JsonProperty("update_id") long updateId, Message message,
                         @JsonProperty("callback_query") CallbackQuery callbackQuery) {}

    // photo: la misma foto en varios tamaños (el último es el más grande); document: archivo enviado como tal (PDF…)
    public record Message(Chat chat, String text, List<PhotoSize> photo, Document document) {}

    public record Chat(long id) {}

    public record PhotoSize(@JsonProperty("file_id") String fileId, @JsonProperty("file_size") Long fileSize) {}

    public record Document(@JsonProperty("file_id") String fileId, @JsonProperty("mime_type") String mimeType,
                           @JsonProperty("file_size") Long fileSize) {}

    // Respuesta de getFile: file_path sirve para descargarlo desde /file/bot<token>/<file_path>
    public record TgFile(@JsonProperty("file_path") String filePath, @JsonProperty("file_size") Long fileSize) {}

    // Cuando el cliente pulsa un botón: data = "PAGUE:15"
    public record CallbackQuery(String id, Message message, String data) {}
}
