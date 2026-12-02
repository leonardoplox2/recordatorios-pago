# Contrato API — ms-ia (puerto 8083, vía gateway :8080)

No guarda datos. Calcula el riesgo del cliente, recomienda la estrategia de avisos y redacta mensajes.

## Endpoints

| Método | URL | Body | Respuesta |
|---|---|---|---|
| GET | `/api/ia/estrategias/{clienteId}` | — | 200 `Estrategia` · 404 cliente no existe |
| POST | `/api/ia/mensajes` | `MensajeInput` | 200 `Mensaje` (vista previa para el panel) · 400 |

## Esquemas

```jsonc
// Estrategia (la usa ms-recordatorios para programar los avisos)
{ "clienteId": 1, "puntaje": 10, "nivel": "BAJO",          // BAJO <35 · MEDIO <65 · ALTO
  "diasRelativos": [-3, 0, 3],                              // negativo = antes del vencimiento
  "tono": "AMABLE", "horaEnvio": "10:00",
  "explicacion": ["Sin pagos tardíos", "1 deuda vencida (+10)"] }

// MensajeInput
{ "clienteNombre": "Juan Pérez", "concepto": "Cuota 3", "monto": 350.50,
  "fechaVencimiento": "2026-12-05", "nivel": "MEDIO" }      // nivel opcional (MEDIO)

// Mensaje
{ "texto": "Hola Juan, ...", "generadoPorIa": true }       // false = se usó plantilla
```

## Cálculo del riesgo (0–100)
Sin historial → 30. Con historial:
`40 × (pagadas tarde / pagadas) + 10 × vencidas (máx. 3) + 15 × incumplidas (máx. 2) + 15 × (días promedio de retraso / 30, máx. 1)`.

| Nivel | Avisos (días respecto al vencimiento) | Tono | Hora |
|---|---|---|---|
| BAJO | -3, 0, +3 | AMABLE | 10:00 |
| MEDIO | -5, -2, 0, +2, +5 | CORDIAL | 09:00 |
| ALTO | -7, -3, -1, 0, +1, +3, +7 | FIRME | 08:30 |

## Reglas de la IA (ver `docs/seguridad.md`, amenazas 4–7)
- A Ollama solo se envía: nombre de pila, concepto, monto, fecha y tono. Nunca DNI, teléfono ni chatId.
- La respuesta se descarta y se usa plantilla si: está vacía, supera 600 caracteres, no contiene el monto,
  o Ollama no responde en 60 s.

## Eventos (parte 3)
Escucha `recordatorio.listo` (cola `ia.recordatorios`) → publica `mensaje.generado`.
