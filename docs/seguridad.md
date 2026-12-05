# Seguridad — modelo de amenazas y reglas (fases 7–9)

## Fronteras de confianza (por dónde entra información no confiable)
1. **Mensajes de Telegram**: cualquier persona puede escribirle al bot y enviar cualquier `callback_data`.
2. **Respuesta de la IA (Ollama)**: el texto generado es entrada no confiable, no una orden.
3. **Panel web → gateway**: hoy no tiene login (limitación conocida, ver abajo).
4. **Eventos RabbitMQ**: confiables solo si RabbitMQ no es accesible desde fuera.

## Activos
Datos personales de deudores (nombre, DNI, teléfono, deudas), token del bot, estados de pago.

## Amenazas y controles (STRIDE)

| # | Amenaza | Dónde | Control | Fase |
|---|---|---|---|---|
| 1 | **Suplantación al vincular**: alguien que conoce el DNI de otra persona vincula su Telegram y ve sus deudas | ms-telegram | Vincular con **código de un solo uso** generado en el panel (link `t.me/<bot>?start=<código>`), no solo con el DNI | 9 (+ campo en ms-clientes) |
| 2 | **Botón falsificado**: un usuario envía `PAGUE:15` de una deuda ajena | ms-telegram | Antes de publicar `respuesta.recibida`, verificar que la deuda pertenece al cliente vinculado a ese `chatId`; si no, ignorar | 9 |
| 3 | **Fuga del token del bot**: el token va dentro de la URL de la Bot API y aparece en logs de errores HTTP | ms-telegram | Token solo por variable de entorno `TELEGRAM_BOT_TOKEN`; nunca imprimir la URL ni la excepción completa (solo `status` + `description`) | 9 |
| 4 | **Salida de la IA maliciosa o rota** (inventa montos, texto vacío, enorme o con formato) | ms-ia → ms-telegram | Enviar a Telegram **sin `parse_mode`** (texto plano); si el texto está vacío, supera 600 caracteres o no contiene el monto, usar plantilla | 7, 9 |
| 5 | **Inyección de instrucciones** (prompt injection) | ms-ia | La IA solo recibe datos que escribe el admin (nombre, concepto, monto, fecha). **Nunca** pasar al prompt texto escrito por el cliente en Telegram | 7 |
| 6 | **Datos personales a la IA** | ms-ia | Enviar solo nombre de pila, concepto, monto y fecha. Nunca DNI, teléfono, email ni chatId. Ollama es local: los datos no salen de la PC. Si se cambia a una IA en la nube, se necesita acuerdo de tratamiento de datos | 7 |
| 7 | **Bloqueo por IA lenta** (Ollama tarda o se cuelga y la cola se atasca) | ms-ia | Timeout de lectura (60 s); al vencer, usar plantilla | 7 |
| 8 | **Spam al bot** (un chat envía cientos de mensajes) | ms-telegram | Ignorar más de 20 mensajes por minuto del mismo chat | 9 |
| 9 | **Acceso directo a microservicios** saltándose el gateway | Docker | En `docker-compose` solo publicar los puertos 8080 (gateway) y 5173 (frontend); RabbitMQ y Postgres con contraseñas por variable de entorno, no `guest`/`postgres` | 12 |
| 10 | **Repudio**: no saber quién reportó o confirmó un pago | ms-seguimiento | Registrar cada respuesta con `chatId`, tipo y fecha | 10 |
| 11 | **Archivo malicioso como voucher** (ejecutable, HTML, archivo enorme) o voucher pegado a una deuda ajena | ms-telegram, ms-clientes | Solo fotos, `image/*` o PDF de hasta 10 MB; la deuda debe ser del cliente del chat y no estar `PAGADA`. Solo se guarda el `file_id`; la imagen se descarga de Telegram al verla, con su `Content-Type` real y `nosniff` (otro tipo se entrega como descarga, nunca se muestra) | voucher |

## Reglas fijas
- Secretos **solo** en variables de entorno. `.env` está en `.gitignore`; se sube un `.env.example` con valores de ejemplo.
- No registrar en logs: token, DNI completo ni textos completos de mensajes a clientes.
- Errores hacia el usuario: genéricos (Problem Details); el detalle técnico solo en el log del servidor.
- Consultas a BD solo con parámetros (JPA ya lo hace; nunca concatenar texto en `@Query`).

## Limitaciones conocidas (aceptadas para el alcance universitario)
- El panel de administración **no tiene login**. Para producción: autenticación en el gateway (Spring Security + OAuth2 / JWT).
- Sin cola de mensajes muertos (DLQ): un evento que falla 3 veces solo queda en el log.
- Sin política de retención: en producción, borrar historial de notificaciones tras un plazo definido (p. ej. 1 año).
