# ADR-0004: Bot de Telegram con long polling

## Estado
Aceptada

## Fecha
Tomada en la fase 9; registrada el 2026-12-03

## Contexto
El bot debe recibir los botones y mensajes de los clientes. Telegram entrega actualizaciones por
*webhook* (Telegram llama a una URL HTTPS pública) o por *long polling* (`getUpdates`). El sistema corre
en una laptop, sin dominio ni IP pública.

## Decisión
Long polling desde `ms-telegram` (`getUpdates` con espera de 25 s, cada segundo), con la Bot API HTTP
directamente (RestClient), sin librerías de terceros. El último `offset` se confirma al apagar para no
procesar dos veces la misma actualización. Sin token configurado, el servicio corre en **modo simulación**.

## Alternativas consideradas
### Webhook
- A favor: sin consultas constantes; es lo recomendado en producción.
- En contra: exige URL HTTPS pública (túnel tipo ngrok en desarrollo) y validar el secreto del webhook.
- Descartada para este entorno; es el cambio natural al desplegar en un servidor.

### Librería de bots (TelegramBots, etc.)
- A favor: menos código.
- En contra: otra dependencia que auditar; la API HTTP necesaria es pequeña.
- Descartada.

## Consecuencias
- Funciona detrás de NAT y sin configuración de red.
- **Solo una instancia** de ms-telegram puede hacer polling con el mismo token (dos instancias chocan con
  error 409). No se puede escalar horizontalmente este servicio.
- El token va dentro de la URL de la API: nunca se registra la URL ni la excepción completa en los logs.
