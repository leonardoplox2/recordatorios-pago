package pe.recordatorios.telegram.bot;

import feign.FeignException;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.recordatorios.telegram.cliente.ClienteDto;
import pe.recordatorios.telegram.cliente.ClientesClient;
import pe.recordatorios.telegram.cliente.DeudaDto;
import pe.recordatorios.telegram.cliente.Vinculacion;
import pe.recordatorios.telegram.evento.ComprobanteEvento;
import pe.recordatorios.telegram.evento.RabbitConfig;
import pe.recordatorios.telegram.evento.RespuestaEvento;
import pe.recordatorios.telegram.tg.TelegramApi;
import pe.recordatorios.telegram.tg.TgTipos.CallbackQuery;
import pe.recordatorios.telegram.tg.TgTipos.Message;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class Bot {

    private static final int MAX_POR_MINUTO = 20;   // amenaza 8
    private static final int MAX_TEXTO = 500;
    private static final long ESPERA_VOUCHER_MS = 30 * 60_000;   // tras «Ya pagué» hay 30 min para enviar el voucher
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String NO_VINCULADO = """
            Hola. Este chat aún no está vinculado.
            Pide a tu asesor tu enlace de vinculación y ábrelo desde este celular.""";

    private final TelegramApi api;
    private final ClientesClient clientes;
    private final RabbitTemplate rabbit;

    private long offset = 0;                               // siguiente update a pedir
    private final Map<Long, long[]> ventanas = new HashMap<>();   // chatId → {minuto, mensajes}
    private final Map<Long, long[]> esperandoVoucher = new HashMap<>();   // chatId → {deudaId, expira (ms)}

    // Al apagar: Telegram solo da por leído un update cuando se pide el siguiente offset.
    // Sin esto, el último lote se atendería otra vez al reiniciar (respuestas duplicadas).
    @PreDestroy
    public void alApagar() {
        if (offset > 0) api.confirmar(offset);
    }

    // Long polling: getUpdates espera hasta 25 s; al volver se atiende y se pide otra vez
    @Scheduled(fixedDelay = 1000)
    public void escuchar() {
        if (api.esSimulacion()) return;
        for (var u : api.actualizaciones(offset)) {
            offset = u.updateId() + 1;   // se confirma aunque falle: un mensaje roto no bloquea a los demás
            try {
                if (u.callbackQuery() != null) {
                    alPulsarBoton(u.callbackQuery());
                } else if (u.message() != null && u.message().text() != null) {
                    alEscribir(u.message().chat().id(), u.message().text().trim());
                } else if (u.message() != null && (u.message().photo() != null || u.message().document() != null)) {
                    alRecibirArchivo(u.message().chat().id(), u.message());
                }
            } catch (Exception e) {
                log.warn("Update {} no atendido ({})", u.updateId(), e.getClass().getSimpleName());
            }
        }
    }

    private void alEscribir(long chatId, String texto) {
        if (!permitido(chatId)) return;
        if (texto.startsWith("/start")) {
            vincular(chatId, texto.substring(6).trim());
            return;
        }
        var cliente = clientes.clienteDeChat(chatId);
        if (cliente == null) {
            api.enviar(chatId, NO_VINCULADO, null);
            return;
        }
        if (texto.equals("/deudas")) {
            enviarDeudas(chatId, cliente);
            return;
        }
        // Texto libre: solo se registra. NUNCA va a la IA (amenaza 5)
        publicar(cliente.id(), null, chatId, "TEXTO", texto.length() > MAX_TEXTO ? texto.substring(0, MAX_TEXTO) : texto);
        api.enviar(chatId, "Mensaje recibido. El administrador lo revisará.", null);
    }

    // /start K7P2QXM4 → llega así al abrir el enlace t.me/<bot>?start=K7P2QXM4 (amenaza 1)
    private void vincular(long chatId, String codigo) {
        if (codigo.isEmpty()) {
            var c = clientes.clienteDeChat(chatId);
            api.enviar(chatId, c == null ? NO_VINCULADO
                    : "Hola %s, tu chat ya está vinculado. Escribe /deudas para ver tus pagos.".formatted(c.nombres()), null);
            return;
        }
        codigo = codigo.toUpperCase();
        if (!codigo.matches("[A-Z0-9]{8}")) {
            api.enviar(chatId, "Código inválido o vencido. Pide un enlace nuevo a tu asesor.", null);
            return;
        }
        try {
            var c = clientes.vincular(new Vinculacion(codigo, chatId));
            publicar(c.id(), null, chatId, "VINCULACION", null);
            api.enviar(chatId, ("Listo, %s. Desde ahora recibirás aquí tus recordatorios de pago.%n"
                    + "Escribe /deudas para ver tus pagos pendientes.").formatted(c.nombres()), null);
        } catch (FeignException.NotFound e) {
            api.enviar(chatId, "Código inválido o vencido. Pide un enlace nuevo a tu asesor.", null);
        } catch (FeignException.Conflict e) {
            api.enviar(chatId, "Este Telegram ya está vinculado a otro cliente.", null);
        }
    }

    private void alPulsarBoton(CallbackQuery cb) {
        api.responderBoton(cb.id());
        if (cb.message() == null || cb.data() == null) return;
        long chatId = cb.message().chat().id();
        if (!permitido(chatId)) return;

        var cliente = clientes.clienteDeChat(chatId);
        if (cliente == null) {
            api.enviar(chatId, NO_VINCULADO, null);
            return;
        }
        if (cb.data().equals("DEUDAS")) {
            enviarDeudas(chatId, cliente);
            return;
        }

        // callback_data lo puede falsificar cualquiera → se valida todo
        var partes = cb.data().split(":");
        String tipo = switch (partes[0]) {
            case "PAGUE" -> "YA_PAGUE";
            case "PRORROGA" -> "PRORROGA";
            default -> null;
        };
        Long deudaId = partes.length == 2 && partes[1].matches("\\d{1,18}") ? Long.valueOf(partes[1]) : null;
        if (tipo == null || deudaId == null) return;

        // Amenaza 2: la deuda tiene que ser del cliente que pulsa
        var deuda = clientes.deudaOrNull(deudaId);
        if (deuda == null || !deuda.clienteId().equals(cliente.id()) || "PAGADA".equals(deuda.estado())) {
            api.enviar(chatId, "Esa deuda no está disponible.", null);
            return;
        }
        publicar(cliente.id(), deudaId, chatId, tipo, null);
        if (tipo.equals("YA_PAGUE")) {
            esperandoVoucher.put(chatId, new long[]{deudaId, System.currentTimeMillis() + ESPERA_VOUCHER_MS});
            api.enviar(chatId, ("Gracias. Registramos tu reporte de pago de %s.%n"
                    + "Ahora envía aquí una foto o PDF del voucher para que el administrador confirme tu pago.")
                    .formatted(deuda.concepto()), null);
        } else {
            api.enviar(chatId, "Tu solicitud de prórroga de %s fue enviada al administrador.".formatted(deuda.concepto()), null);
        }
    }

    // Foto o PDF del voucher. Solo se guarda su file_id: la imagen se queda en Telegram (amenaza 11)
    private void alRecibirArchivo(long chatId, Message m) {
        if (!permitido(chatId)) return;
        var cliente = clientes.clienteDeChat(chatId);
        if (cliente == null) {
            api.enviar(chatId, NO_VINCULADO, null);
            return;
        }
        String archivoId;
        Long tamano;
        if (m.photo() != null && !m.photo().isEmpty()) {
            var foto = m.photo().get(m.photo().size() - 1);   // la de mayor resolución
            archivoId = foto.fileId();
            tamano = foto.fileSize();
        } else {
            var doc = m.document();
            var mime = doc.mimeType() == null ? "" : doc.mimeType();
            if (!mime.startsWith("image/") && !mime.equals("application/pdf")) {
                api.enviar(chatId, "Envía el voucher como foto o como archivo PDF.", null);
                return;
            }
            archivoId = doc.fileId();
            tamano = doc.fileSize();
        }
        if (archivoId == null) return;
        if (tamano != null && tamano > TelegramApi.MAX_ARCHIVO) {
            api.enviar(chatId, "El archivo pesa más de 10 MB. Envía una foto del voucher.", null);
            return;
        }
        var deuda = deudaDelVoucher(chatId, cliente);
        if (deuda == null) {
            api.enviar(chatId, "Para enviar un voucher, primero pulsa «Ya pagué» en el recordatorio de esa deuda.", null);
            return;
        }
        esperandoVoucher.remove(chatId);
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, "comprobante.recibido",
                new ComprobanteEvento(deuda.id(), cliente.id(), archivoId, LocalDateTime.now()));
        publicar(cliente.id(), deuda.id(), chatId, "COMPROBANTE", null);
        api.enviar(chatId, "Voucher recibido para %s. El administrador lo revisará y confirmará tu pago."
                .formatted(deuda.concepto()), null);
    }

    // ¿A qué deuda va el voucher? La del último «Ya pagué» (si no venció la espera)
    // o, si no hay, la única deuda del cliente con pago reportado
    private DeudaDto deudaDelVoucher(long chatId, ClienteDto cliente) {
        var espera = esperandoVoucher.get(chatId);
        if (espera != null && espera[1] > System.currentTimeMillis()) {
            var d = clientes.deudaOrNull(espera[0]);
            if (d != null && d.clienteId().equals(cliente.id()) && !"PAGADA".equals(d.estado())) return d;
        }
        var reportadas = clientes.deudas(cliente.id()).stream()
                .filter(d -> "PAGO_REPORTADO".equals(d.estado())).toList();
        return reportadas.size() == 1 ? reportadas.get(0) : null;
    }

    private void enviarDeudas(long chatId, ClienteDto c) {
        publicar(c.id(), null, chatId, "CONSULTA", null);
        var pendientes = clientes.deudas(c.id()).stream().filter(d -> !"PAGADA".equals(d.estado())).toList();
        if (pendientes.isEmpty()) {
            api.enviar(chatId, "No tienes pagos pendientes. ¡Gracias!", null);
            return;
        }
        var sb = new StringBuilder("Tus pagos pendientes:\n");
        for (var d : pendientes) {
            sb.append("\n• %s: S/ %.2f, vence %s (%s)".formatted(
                    d.concepto(), d.monto(), d.fechaVencimiento().format(FECHA), d.estado()));
        }
        api.enviar(chatId, sb.toString(), null);
    }

    // respuesta.recibida → ms-clientes (YA_PAGUE → PAGO_REPORTADO) y ms-seguimiento (historial)
    private void publicar(Long clienteId, Long deudaId, long chatId, String tipo, String texto) {
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, "respuesta.recibida",
                new RespuestaEvento(clienteId, deudaId, chatId, tipo, texto, LocalDateTime.now()));
    }

    // Máximo 20 mensajes por minuto por chat; el resto se ignora
    private boolean permitido(long chatId) {
        long minuto = System.currentTimeMillis() / 60_000;
        var v = ventanas.computeIfAbsent(chatId, k -> new long[]{minuto, 0});
        if (v[0] != minuto) {
            v[0] = minuto;
            v[1] = 0;
        }
        return ++v[1] <= MAX_POR_MINUTO;
    }
}