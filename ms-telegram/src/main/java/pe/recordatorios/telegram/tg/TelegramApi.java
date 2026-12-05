package pe.recordatorios.telegram.tg;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pe.recordatorios.telegram.tg.TgTipos.Respuesta;
import pe.recordatorios.telegram.tg.TgTipos.TgFile;
import pe.recordatorios.telegram.tg.TgTipos.Update;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class TelegramApi {

    private static final int ESPERA_SEGUNDOS = 25;   // long polling: Telegram retiene la petición hasta 25 s

    public static final long MAX_ARCHIVO = 10 * 1024 * 1024;   // vouchers: hasta 10 MB

    private final RestClient http;
    private final RestClient archivos;
    private final boolean simulacion;

    public TelegramApi(@Value("${telegram.token:}") String token) {
        this.simulacion = token.isBlank();
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(ESPERA_SEGUNDOS + 10));   // mayor que la espera del polling
        this.http = RestClient.builder()
                .baseUrl("https://api.telegram.org/bot" + token + "/")   // el token va en la URL → nunca loguear la URL
                .requestFactory(factory)
                .build();
        this.archivos = RestClient.builder()
                .baseUrl("https://api.telegram.org/file/bot" + token + "/")   // también lleva el token
                .requestFactory(factory)
                .build();
    }

    /** Archivo descargado de Telegram (voucher). */
    public record Archivo(byte[] bytes, String contentType) {}

    /** Descarga un archivo enviado al bot. null si no existe, es muy grande o Telegram no responde. */
    public Archivo descargar(String fileId) {
        if (simulacion) return null;
        var r = llamar("getFile", Map.of("file_id", fileId), new ParameterizedTypeReference<Respuesta<TgFile>>() {});
        if (!r.ok() || r.result() == null || r.result().filePath() == null) return null;
        var f = r.result();
        if (f.fileSize() != null && f.fileSize() > MAX_ARCHIVO) return null;
        try {
            byte[] bytes = archivos.get().uri(f.filePath()).retrieve().body(byte[].class);
            if (bytes == null || bytes.length > MAX_ARCHIVO) return null;
            return new Archivo(bytes, tipoSegunNombre(f.filePath()));
        } catch (Exception e) {
            log.warn("Telegram descarga no disponible ({})", e.getClass().getSimpleName());   // sin la URL (amenaza 3)
            return null;
        }
    }

    // Solo se sirven imágenes y PDF; cualquier otra extensión se entrega como descarga binaria
    private static String tipoSegunNombre(String ruta) {
        var r = ruta.toLowerCase();
        if (r.endsWith(".jpg") || r.endsWith(".jpeg")) return "image/jpeg";
        if (r.endsWith(".png")) return "image/png";
        if (r.endsWith(".webp")) return "image/webp";
        if (r.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }

    public boolean esSimulacion() {
        return simulacion;
    }

    /** Envía texto plano (sin parse_mode, amenaza 4). Devuelve null si salió bien, o el motivo del fallo. */
    public String enviar(long chatId, String texto, List<List<Map<String, String>>> botones) {
        if (simulacion) {
            log.info("[SIMULACIÓN] mensaje a chat {} ({} caracteres)", chatId, texto.length());   // sin el texto
            return null;
        }
        var cuerpo = new java.util.HashMap<String, Object>(Map.of("chat_id", chatId, "text", texto));
        if (botones != null) cuerpo.put("reply_markup", Map.of("inline_keyboard", botones));
        var r = llamar("sendMessage", cuerpo, new ParameterizedTypeReference<Respuesta<Object>>() {});
        return r.ok() ? null : r.description();
    }

    /** Quita el "cargando" del botón pulsado. */
    public void responderBoton(String callbackId) {
        if (!simulacion) llamar("answerCallbackQuery", Map.of("callback_query_id", callbackId),
                new ParameterizedTypeReference<Respuesta<Object>>() {});
    }

    /** Mensajes nuevos desde offset (espera hasta 25 s si no hay ninguno). */
    /** Confirma a Telegram los updates ya atendidos (< offset) sin esperar nuevos. */
    public void confirmar(long offset) {
        if (!simulacion) llamar("getUpdates", Map.of("offset", offset, "timeout", 0, "limit", 1),
                new ParameterizedTypeReference<Respuesta<Object>>() {});
    }

    public List<Update> actualizaciones(long offset) {
        var r = llamar("getUpdates", Map.of("offset", offset, "timeout", ESPERA_SEGUNDOS,
                        "allowed_updates", List.of("message", "callback_query")),
                new ParameterizedTypeReference<Respuesta<List<Update>>>() {});
        return r.ok() && r.result() != null ? r.result() : List.of();
    }

    // exchange() lee el cuerpo aunque Telegram responda 400/403 (ahí viene "description").
    // Errores de red: su mensaje incluye la URL con el token → solo se guarda el tipo de error (amenaza 3).
    private <T> Respuesta<T> llamar(String metodo, Object cuerpo, ParameterizedTypeReference<Respuesta<T>> tipo) {
        try {
            var r = http.post().uri(metodo).contentType(MediaType.APPLICATION_JSON).body(cuerpo)
                    .exchange((req, res) -> res.bodyTo(tipo));
            if (r == null) return new Respuesta<>(false, null, "Respuesta vacía de Telegram");
            if (!r.ok()) log.warn("Telegram {} falló: {}", metodo, r.description());
            return r;
        } catch (Exception e) {
            log.warn("Telegram {} no disponible ({})", metodo, e.getClass().getSimpleName());
            return new Respuesta<>(false, null, "Telegram no disponible");
        }
    }
}