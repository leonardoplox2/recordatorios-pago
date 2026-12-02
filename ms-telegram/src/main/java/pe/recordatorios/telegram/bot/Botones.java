package pe.recordatorios.telegram.bot;

import java.util.List;
import java.util.Map;

// inline_keyboard = lista de filas; cada botón = { text, callback_data }
public final class Botones {

    private Botones() {}

    public static List<List<Map<String, String>>> deDeuda(Long deudaId) {
        return List.of(
                List.of(boton("✅ Ya pagué", "PAGUE:" + deudaId), boton("📅 Pedir prórroga", "PRORROGA:" + deudaId)),
                List.of(boton("📋 Mis deudas", "DEUDAS")));
    }

    private static Map<String, String> boton(String texto, String dato) {
        return Map.of("text", texto, "callback_data", dato);
    }
}