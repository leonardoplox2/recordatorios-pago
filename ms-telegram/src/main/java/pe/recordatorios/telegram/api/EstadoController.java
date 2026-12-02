package pe.recordatorios.telegram.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.recordatorios.telegram.tg.TelegramApi;

import java.util.Map;

@RestController
public class EstadoController {

    private final TelegramApi api;
    private final String botUsername;

    public EstadoController(TelegramApi api, @Value("${telegram.bot-username:}") String botUsername) {
        this.api = api;
        this.botUsername = botUsername;
    }

    @GetMapping("/api/telegram/estado")
    public Map<String, String> estado() {
        return Map.of("modo", api.esSimulacion() ? "SIMULACION" : "REAL", "botUsername", botUsername);
    }
}