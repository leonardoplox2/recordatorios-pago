package pe.recordatorios.ia.mensaje;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

@Slf4j
@Service
public class RedactorMensajes {

    private static final int MAX_CARACTERES = 600;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Reglas fijas para la IA. Le prohibimos inventar porque su respuesta llega directo al cliente.
    private static final String SISTEMA = """
            Eres el asistente de cobranza de una empresa peruana.
            Escribe UN solo mensaje corto para Telegram (máximo 60 palabras), en español, dirigido al cliente por su nombre.
            Usa exactamente el monto y la fecha que se te dan. No inventes descuentos, intereses, multas ni acciones legales.
            No uses Markdown ni emojis de más. Tono: %s.
            Responde solo con el texto del mensaje.""";

    private final ChatClient chat;

    public RedactorMensajes(ChatClient.Builder builder) {   // Spring AI ya configuró el builder con Ollama
        this.chat = builder.build();
    }

    public Mensaje redactar(DatosMensaje d) {
        String nombre = d.clienteNombre().trim().split("\\s+")[0];   // solo el nombre de pila (amenaza 6)
        String monto = "%.2f".formatted(d.monto());
        String datos = """
                Cliente: %s
                Concepto: %s
                Monto: S/ %s
                Fecha de vencimiento: %s
                Situación: %s""".formatted(nombre, d.concepto(), monto,
                d.fechaVencimiento().format(FECHA), situacion(d.fechaVencimiento()));
        try {
            String texto = chat.prompt()
                    .system(SISTEMA.formatted(tono(d)))
                    .user(datos)
                    .call()
                    .content();
            if (esValido(texto, monto)) {
                return new Mensaje(texto.trim(), true);
            }
            log.warn("La IA devolvió un mensaje no válido; se usa plantilla");
        } catch (Exception e) {
            log.warn("IA no disponible ({}); se usa plantilla", e.getClass().getSimpleName());
        }
        return new Mensaje(plantilla(nombre, d, monto), false);
    }

    // Salida de la IA = dato no confiable (amenaza 4): vacía, enorme o sin el monto correcto → se descarta
    private static boolean esValido(String texto, String monto) {
        return texto != null && !texto.isBlank() && texto.length() <= MAX_CARACTERES
                && (contieneMonto(texto, monto) || contieneMonto(texto, monto.replace('.', ',')));
    }

    // El monto debe aparecer solo, sin dígitos pegados: "1200.00" no cuenta como "200.00"
    private static boolean contieneMonto(String texto, String monto) {
        return Pattern.compile("(?<![\\d.,])" + Pattern.quote(monto) + "(?!\\d)").matcher(texto).find();
    }

    private static String situacion(LocalDate vencimiento) {
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), vencimiento);
        if (dias > 0) return "vence en " + dias + " día(s)";
        if (dias == 0) return "vence hoy";
        return "venció hace " + (-dias) + " día(s)";
    }

    private static String tono(DatosMensaje d) {
        return switch (d.nivel()) {
            case BAJO -> "amable y cercano";
            case MEDIO -> "cordial y claro";
            case ALTO -> "respetuoso pero firme, pide regularizar cuanto antes";
        };
    }

    private static String plantilla(String nombre, DatosMensaje d, String monto) {
        String fecha = d.fechaVencimiento().format(FECHA);
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), d.fechaVencimiento());
        if (dias > 0)
            return "Hola %s, te recordamos que tu pago de %s por S/ %s vence el %s. ¡Gracias por tu puntualidad!"
                    .formatted(nombre, d.concepto(), monto, fecha);
        if (dias == 0)
            return "Hola %s, hoy %s vence tu pago de %s por S/ %s. Si ya pagaste, presiona «Ya pagué»."
                    .formatted(nombre, fecha, d.concepto(), monto);
        return "Hola %s, tu pago de %s por S/ %s venció el %s. Por favor regulariza o solicita una prórroga."
                .formatted(nombre, d.concepto(), monto, fecha);
    }
}