# ADR-0002: Comunicación por eventos con RabbitMQ

## Estado
Aceptada

## Fecha
Tomada en la fase 6; registrada el 2026-12-03

## Contexto
Una deuda nueva debe programar avisos; un aviso listo debe redactarse con IA (hasta 60 s) y luego enviarse
por Telegram; cada envío y respuesta debe quedar en el historial. Si estas llamadas fueran síncronas, una
IA lenta o Telegram caído bloquearían la creación de deudas.

## Decisión
Exchange *topic* `pagos.events` en RabbitMQ, con colas durables por servicio:

| Evento | Publica | Consume |
|---|---|---|
| `deuda.creada / actualizada / cerrada` | ms-clientes | ms-recordatorios |
| `recordatorio.listo` | ms-recordatorios | ms-ia |
| `mensaje.generado` | ms-ia | ms-telegram |
| `notificacion.resultado` | ms-telegram | ms-recordatorios, ms-seguimiento |
| `respuesta.recibida` | ms-telegram | ms-clientes, ms-seguimiento |

Los eventos se publican **después del commit** (`TransactionSynchronization.afterCommit`) para no anunciar
datos que luego se revierten. Los listeners reintentan 3 veces y luego descartan el mensaje.
Las consultas que necesitan respuesta inmediata (datos de una deuda, estrategia de riesgo) siguen siendo
HTTP con Feign.

## Alternativas consideradas
### Solo llamadas HTTP (REST/Feign)
- A favor: más fácil de seguir y depurar.
- En contra: cadena de dependencias en tiempo real; un servicio caído rompe la cadena completa.
- Descartada.

### Apache Kafka
- A favor: historial de eventos reproducible, alto volumen.
- En contra: más pesado de operar (más memoria) y excesivo para cientos de mensajes al día.
- Descartada por costo operativo en una laptop.

## Consecuencias
- Los servicios pueden caerse y retomar: los mensajes esperan en la cola.
- Consistencia eventual: el panel puede tardar unos segundos en reflejar un cambio.
- Sin cola de mensajes muertos (DLQ): un evento que falla 3 veces queda solo en el log (limitación aceptada).
- Si no llega `notificacion.resultado`, el recordatorio queda en `EN_PROCESO` (limitación conocida).
