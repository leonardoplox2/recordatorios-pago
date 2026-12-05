# Contrato API — ms-clientes (puerto 8081, vía gateway :8080)

Recursos: **clientes** (deudores) y **deudas** (obligaciones de pago de un cliente).
Convenciones: URLs en plural sin verbos · JSON camelCase · enums en MAYÚSCULAS · fechas ISO (`2026-12-05`).

## Clientes

| Método | URL | Body | Respuesta |
|---|---|---|---|
| GET | `/api/clientes?q=&dni=&telegramChatId=&page=0&size=20` | — | 200 página de `Cliente` |
| GET | `/api/clientes/{id}` | — | 200 `Cliente` · 404 |
| POST | `/api/clientes` | `ClienteInput` | 201 `Cliente` + header `Location` · 400 · 409 DNI duplicado |
| PATCH | `/api/clientes/{id}` | campos de `ClienteInput` y/o `telegramChatId` (solo los enviados cambian) | 200 `Cliente` · 400 · 404 · 409 |
| DELETE | `/api/clientes/{id}` | — | 204 · 404 · 409 si tiene deudas sin pagar |
| GET | `/api/clientes/{id}/perfil-pago` | — | 200 `PerfilPago` (lo usa ms-ia) |
| POST | `/api/clientes/{id}/codigo-vinculacion` | — | 201 `{ "codigo": "K7P2QXM4", "expiraEn": "..." }` (panel; reemplaza el código anterior) |
| POST | `/api/clientes/vinculaciones-telegram` | `{ "codigo": "K7P2QXM4", "chatId": 987654321 }` | 200 `Cliente` · 400 · 404 código inválido o vencido · 409 chat ya vinculado a otro cliente |

- `q` busca por nombres, apellidos o DNI. `dni` y `telegramChatId` son filtros exactos.
- **Vincular Telegram** (ver `docs/seguridad.md`, amenaza 1): el admin genera un código de un solo uso
  (8 caracteres, válido 48 h) y envía al cliente `https://t.me/<bot>?start=<codigo>`. ms-telegram recibe
  `/start <codigo>` y llama a `vinculaciones-telegram`; el código se borra al usarse.
- **¿Quién escribe en el bot?**: `GET /api/clientes?telegramChatId=987654321`.

## Deudas

| Método | URL | Body | Respuesta |
|---|---|---|---|
| GET | `/api/clientes/{id}/deudas` | — | 200 lista de `Deuda` del cliente · 404 |
| POST | `/api/clientes/{id}/deudas` | `DeudaInput` | 201 `Deuda` · 400 · 404 — publica `deuda.creada` |
| GET | `/api/deudas?estado=&clienteId=&page=0&size=20` | — | 200 página de `Deuda` |
| GET | `/api/deudas/{id}` | — | 200 `Deuda` · 404 |
| PATCH | `/api/deudas/{id}` | `concepto`, `monto`, `fechaVencimiento`, `estado` (opcionales) | 200 `Deuda` · 400 · 404 · 409 transición inválida — publica `deuda.actualizada` o `deuda.cerrada` |
| DELETE | `/api/deudas/{id}` | — | 204 · 404 — publica `deuda.cerrada` |
| GET | `/api/deudas/resumen` | — | 200 `ResumenDeudas` (dashboard) |

**Estados de deuda** y quién los cambia:

| Estado | Lo pone |
|---|---|
| `PENDIENTE` | Al crearla · admin al rechazar un pago reportado |
| `VENCIDA` | Tarea diaria: pasó la fecha sin pagar |
| `INCUMPLIDA` | Tarea diaria: más de 30 días vencida |
| `PAGO_REPORTADO` | Cliente presiona "Ya pagué" en Telegram (evento) |
| `PAGADA` | Solo el admin (`PATCH estado=PAGADA`); el servidor pone `fechaPago` |

Por PATCH el admin solo puede enviar `PAGADA` o `PENDIENTE`; otro valor → 409.
Cambiar `fechaVencimiento` (prórroga) reprograma los recordatorios.

## Esquemas

```jsonc
// ClienteInput
{ "nombres": "Juan", "apellidos": "Pérez", "dni": "45678912",       // dni: 8 dígitos, único
  "email": "juan@mail.com", "telefono": "987654321", "direccion": "Av. Lima 123" } // los 3 últimos opcionales

// Cliente
{ "id": 4, "nombres": "Juan", "apellidos": "Pérez", "dni": "45678912",
  "email": "juan@mail.com", "telefono": "987654321", "direccion": "Av. Lima 123",
  "telegramChatId": 987654321, "telegramVinculado": true,
  "estadoPago": "CON_DEUDA",          // AL_DIA | CON_DEUDA | MOROSO (tiene VENCIDA o INCUMPLIDA)
  "montoPendiente": 350.00, "creadoEn": "2026-12-01T10:00:00" }

// DeudaInput
{ "concepto": "Cuota 3 - Préstamo", "monto": 350.00, "fechaVencimiento": "2026-12-05" } // monto > 0

// Deuda
{ "id": 12, "clienteId": 4, "clienteNombre": "Juan Pérez", "concepto": "Cuota 3 - Préstamo",
  "monto": 350.00, "fechaVencimiento": "2026-12-05", "estado": "PENDIENTE",
  "fechaPago": null, "diasParaVencer": 4,    // negativo = días de atraso
  "comprobanteId": null, "comprobanteEn": null }   // voucher de Telegram (lo pone comprobante.recibido)

// PerfilPago
{ "clienteId": 4, "totalDeudas": 6, "pagadasATiempo": 3, "pagadasTarde": 1,
  "vencidas": 1, "incumplidas": 0, "diasPromedioRetraso": 5, "montoPendiente": 350.00 }

// ResumenDeudas
{ "pendientes": 10, "vencidas": 3, "pagoReportado": 1, "pagadas": 20, "incumplidas": 1,
  "montoPorCobrar": 4200.00, "montoCobrado": 7000.00 }
```

**Página** (formato estándar de Spring Data):
```json
{ "content": [ ... ], "page": { "size": 20, "number": 0, "totalElements": 42, "totalPages": 3 } }
```

## Errores (igual en todos los servicios)

Formato estándar **Problem Details (RFC 9457)**, que Spring Boot genera solo:
```json
{ "type": "about:blank", "title": "Conflict", "status": 409,
  "detail": "Ya existe un cliente con DNI 45678912", "instance": "/api/clientes" }
```
Validación (400) agrega `"errores": { "dni": "debe tener 8 dígitos" }`.

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos o JSON mal formado |
| 404 | El id no existe |
| 409 | DNI duplicado · eliminar cliente con deudas sin pagar · transición de estado no permitida |
| 500 | Error inesperado (sin detalles internos) |

## Eventos que publica (RabbitMQ, exchange `pagos.events`)
`deuda.creada`, `deuda.actualizada`, `deuda.cerrada` → `{ deudaId, clienteId, fechaVencimiento, estado }`.
Los consumidores deben tolerar recibir el mismo evento dos veces (RabbitMQ entrega "al menos una vez").
