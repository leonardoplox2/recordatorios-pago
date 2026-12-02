# Contrato — ms-telegram (puerto 8084, vía gateway :8080)

Puente entre el sistema y la **Bot API de Telegram** (HTTP + long polling con `getUpdates`). Sin base de datos.
Seguridad: amenazas 1–4 y 8 de `docs/seguridad.md`.

## Modo de trabajo
| Variable de entorno | Efecto |
|---|---|
| `TELEGRAM_BOT_TOKEN` vacío | **SIMULACIÓN**: no llama a Telegram; registra en el log el envío (sin el texto) y responde éxito |
| `TELEGRAM_BOT_TOKEN` con valor | **REAL**: envía mensajes y escucha al bot con `getUpdates` (espera de 25 s) |
| `TELEGRAM_BOT_USERNAME` | Nombre del bot sin `@`, para armar el enlace de vinculación |

## Endpoint

| Método | URL | Respuesta |
|---|---|---|
| GET | `/api/telegram/estado` | 200 `{ "modo": "REAL", "botUsername": "RecordatoriosPagoBot" }` |

El panel arma el enlace de vinculación: `https://t.me/<botUsername>?start=<codigo>`
(el código lo da `POST /api/clientes/{id}/codigo-vinculacion`).

## Envío (escucha `mensaje.generado`, cola `telegram.mensajes`)
1. `sendMessage` con el texto **sin `parse_mode`** (texto plano, amenaza 4) y botones:
   `✅ Ya pagué` → `PAGUE:<deudaId>` · `📅 Pedir prórroga` → `PRORROGA:<deudaId>` · `📋 Mis deudas` → `DEUDAS`.
2. Publica `notificacion.resultado` = `{recordatorioId, clienteId, deudaId, chatId, exito, error, fecha}`.
   `error` = solo el `description` de Telegram (p. ej. "Forbidden: bot was blocked by the user"), nunca la URL (amenaza 3).
   Sin conexión → `error: "Telegram no disponible"`: ms-recordatorios lo reprograma 5 min después (no queda FALLIDO).
3. Al apagarse, confirma a Telegram el último `offset` atendido (evita respuestas duplicadas al reiniciar).

## Lo que escribe el cliente (`getUpdates`)
| Entrada | Acción | Respuesta del bot |
|---|---|---|
| `/start <codigo>` | `POST /api/clientes/vinculaciones-telegram` → publica `respuesta.recibida` tipo `VINCULACION` | "Listo, <nombre>…" · 404: "Código inválido o vencido" · 409: "Este Telegram ya está vinculado a otro cliente" |
| `/start` sin código | — | Cómo obtener el enlace |
| `/deudas` o botón `DEUDAS` | `GET /api/clientes/{id}/deudas` (solo no pagadas) | Lista con concepto, monto, vencimiento y estado (tipo `CONSULTA`) |
| Botón `PAGUE:<id>` | Verifica que la deuda sea del cliente de ese chat (amenaza 2) → `respuesta.recibida` tipo `YA_PAGUE` | "Gracias, registramos tu reporte; el administrador lo confirmará" |
| Botón `PRORROGA:<id>` | Misma verificación → tipo `PRORROGA` | "Solicitud enviada al administrador" |
| Otro texto | tipo `TEXTO` (máx. 500 caracteres; **nunca** va a la IA, amenaza 5) | "Mensaje recibido" |

- Chat **no vinculado** → solo responde cómo vincularse; no publica nada.
- Botón de una deuda ajena, inexistente o ya `PAGADA` → "Esa deuda no está disponible"; no publica nada.
- Más de **20 mensajes por minuto** del mismo chat → se ignoran (amenaza 8).

`respuesta.recibida` = `{clienteId, deudaId, chatId, tipo, texto, fecha}` (lo consumen ms-clientes y ms-seguimiento).
