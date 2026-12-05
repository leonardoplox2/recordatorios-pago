# Contrato API — ms-seguimiento (puerto 8085, vía gateway :8080)

Historial de auditoría (amenaza 10 de `docs/seguridad.md`): qué se envió, qué falló y qué respondió cada cliente.
Base `db_seguimiento`. Solo **escucha eventos y consulta**: nadie modifica el historial por API.

## Endpoints

| Método | URL | Respuesta |
|---|---|---|
| GET | `/api/seguimiento/eventos?categoria=&tipo=&clienteId=&deudaId=&desde=&hasta=&page=&size=` | 200 página de `Evento` (más reciente primero) · 400 filtro inválido |
| GET | `/api/seguimiento/resumen?desde=&hasta=` | 200 `Resumen` (dashboard) · 400 si `desde > hasta` |

- `desde` / `hasta`: fechas `yyyy-MM-dd`, ambas incluidas. Sin ellas: últimos 30 días.
- `categoria`: `NOTIFICACION` | `RESPUESTA`. `tipo`: ver tabla de tipos.

## Esquemas

```jsonc
// Evento
{ "id": 1, "categoria": "NOTIFICACION", "tipo": "ENVIADO",
  "clienteId": 1, "deudaId": 6, "recordatorioId": 10, "chatId": 123456789,
  "detalle": null,                       // error del envío o texto del cliente (máx. 500)
  "fecha": "2026-12-02T01:31:45" }       // cuándo ocurrió (la trae el evento)

// Resumen
{ "desde": "2026-11-03", "hasta": "2026-12-02",
  "enviados": 40, "fallidos": 3, "tasaExito": 93.0,          // % con 1 decimal; 0 si no hubo envíos
  "respuestas": { "YA_PAGUE": 5, "PRORROGA": 2, "CONSULTA": 8, "TEXTO": 1, "VINCULACION": 4 },
  "porDia": [ { "fecha": "2026-12-01", "enviados": 3, "fallidos": 0, "respuestas": 2 } ] }   // días sin datos no aparecen
```

## Tipos

| Categoría | Tipo | Viene de |
|---|---|---|
| `NOTIFICACION` | `ENVIADO` · `FALLIDO` | `notificacion.resultado` (`exito` true/false; `error` → `detalle`) |
| `RESPUESTA` | `YA_PAGUE` · `PRORROGA` · `CONSULTA` · `TEXTO` · `VINCULACION` · `COMPROBANTE` | `respuesta.recibida` (`texto` → `detalle`) |

## Eventos que escucha
| Routing key | Cola |
|---|---|
| `notificacion.resultado` | `seguimiento.notificaciones` |
| `respuesta.recibida` | `seguimiento.respuestas` |

Un evento sin `fecha` se guarda con la hora de llegada. `detalle` se recorta a 500 caracteres.

## Limitaciones conocidas
- Sin política de retención (ver `docs/seguridad.md`).
- RabbitMQ entrega "al menos una vez": un reintento puede duplicar un registro (no afecta pagos).
