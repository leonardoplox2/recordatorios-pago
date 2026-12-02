# Contrato API — ms-recordatorios (puerto 8082, vía gateway :8080)

Programa **cuándo** se avisa a cada deudor. Base `db_recordatorios`. No redacta (ms-ia) ni envía (ms-telegram).

## Endpoints

| Método | URL | Body | Respuesta |
|---|---|---|---|
| GET | `/api/recordatorios?estado=&clienteId=&deudaId=&page=&size=` | — | 200 página de `Recordatorio` (orden: `fechaProgramada`) |
| GET | `/api/recordatorios/{id}` | — | 200 `Recordatorio` · 404 |
| POST | `/api/recordatorios` | `RecordatorioInput` | 201 `Recordatorio` (aviso manual; sin fecha = enviar ahora) · 400 · 404 deuda · 409 deuda pagada |
| PATCH | `/api/recordatorios/{id}` | `RecordatorioPatch` | 200 · 404 · 409 si ya no está `PROGRAMADO`/`CANCELADO` |

## Esquemas

```jsonc
// Recordatorio
{ "id": 1, "deudaId": 2, "clienteId": 1,
  "fechaProgramada": "2026-12-02T09:00:00",
  "diaRelativo": -3,                     // null = manual
  "nivelRiesgo": "MEDIO",
  "estado": "PROGRAMADO",                // ver estados
  "error": null,                         // motivo si FALLIDO
  "enviadoEn": null, "creadoEn": "2026-12-01T10:00:00" }

// RecordatorioInput
{ "deudaId": 2, "fechaProgramada": "2026-12-03T10:00:00" }   // fecha opcional (ahora), no en el pasado

// RecordatorioPatch (reprogramar o cancelar)
{ "fechaProgramada": "2026-12-04T09:00:00", "estado": "CANCELADO" }   // estado: PROGRAMADO | CANCELADO
```

## Estados
`PROGRAMADO` → (llega la hora) `EN_PROCESO` → `ENVIADO` | `FALLIDO`.
`PAUSADO` (deuda en `PAGO_REPORTADO`) · `CANCELADO` (deuda pagada/eliminada o por el admin).

## Programación (al recibir `deuda.creada` / `deuda.actualizada`)
1. Borra los `PROGRAMADO`/`PAUSADO` automáticos de esa deuda (así una prórroga reprograma todo).
2. Estado de la deuda: `PAGADA` → nada · `PAGO_REPORTADO` → se crean en `PAUSADO` · otro → `PROGRAMADO`.
3. Pide `GET /api/ia/estrategias/{clienteId}`; si falla → MEDIO (`-5,-2,0,2,5` a las 09:00).
4. Por cada día: `fechaVencimiento + día` a la `horaEnvio`; se omiten los del pasado.
   Si todos quedaron en el pasado (deuda ya vencida) → uno solo para ahora.

`deuda.cerrada` → todos los pendientes de la deuda pasan a `CANCELADO`.

## Envío (tarea cada 60 s)
Toma los `PROGRAMADO` con `fechaProgramada <= ahora` y por cada uno consulta ms-clientes
(`GET /api/deudas/{id}`, `GET /api/clientes/{id}`):
- Deuda `PAGADA` o no existe → `CANCELADO`.
- Cliente sin `telegramChatId` → `FALLIDO` ("Cliente sin Telegram vinculado") y publica `notificacion.resultado`.
- Si no → `EN_PROCESO` y publica `recordatorio.listo`.
- ms-clientes caído → se deja `PROGRAMADO` y se reintenta en la próxima vuelta.

## Eventos
| Dirección | Routing key | Cola | Payload |
|---|---|---|---|
| Escucha | `deuda.*` | `recordatorios.deudas` | `{deudaId, clienteId, fechaVencimiento, estado}` |
| Escucha | `notificacion.resultado` | `recordatorios.resultados` | `NotificacionResultado` |
| Publica | `recordatorio.listo` | — | `{recordatorioId, clienteId, deudaId, chatId, clienteNombre, concepto, monto, fechaVencimiento, nivelRiesgo}` |

```jsonc
// NotificacionResultado (lo publica ms-telegram; también este servicio si falla antes de enviar)
{ "recordatorioId": 1, "clienteId": 1, "deudaId": 2, "chatId": 123456789,
  "exito": false, "error": "Cliente sin Telegram vinculado", "fecha": "2026-12-02T09:00:05" }
```
`exito: true` → `ENVIADO` (+ `enviadoEn`) · `false` → `FALLIDO` (+ `error`).
