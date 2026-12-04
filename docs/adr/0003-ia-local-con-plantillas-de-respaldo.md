# ADR-0003: IA local (Ollama) con plantillas de respaldo

## Estado
Aceptada

## Fecha
Tomada en la fase 7; registrada el 2026-12-03

## Contexto
Los mensajes deben adaptar el tono al riesgo del cliente (amable, cordial, firme). Se manejan datos
personales de deudores. Los modelos de lenguaje pueden tardar, fallar, inventar montos o devolver texto con
formato inesperado.

## Decisión
- Modelo **local** `qwen2.5:7b` en Ollama, integrado con Spring AI: los datos no salen del equipo.
- Al prompt solo van nombre de pila, concepto, monto, fecha y tono. Nunca DNI, teléfono, email, chatId ni
  texto escrito por el cliente (evita inyección de instrucciones).
- La respuesta se valida: si está vacía, supera 600 caracteres, no contiene el monto exacto o la IA tarda
  más de 60 s, se usa una **plantilla** fija por tono.
- El texto se envía a Telegram como texto plano (sin `parse_mode`).
- El riesgo (0–100) se calcula con una fórmula determinista sobre el historial, no con la IA.

## Alternativas consideradas
### API en la nube (OpenAI, Claude, Gemini)
- A favor: mejor redacción, sin requisitos de hardware.
- En contra: envía datos personales a terceros (requiere acuerdo de tratamiento de datos), costo por uso y
  dependencia de internet.
- Descartada para el alcance universitario.

### Solo plantillas
- A favor: predecible, instantáneo.
- En contra: mensajes repetitivos; no cumple el objetivo de usar IA.
- Se conserva como respaldo, no como opción principal.

## Consecuencias
- El flujo de avisos **nunca** se detiene por la IA.
- Requiere un equipo capaz de correr un modelo de 7B; sin Ollama, el sistema funciona solo con plantillas.
- En Docker sobre Windows, Ollama no es alcanzable salvo con `OLLAMA_HOST=0.0.0.0`.
