# ADR-0006: Vincular Telegram con un código de un solo uso

## Estado
Aceptada

## Fecha
Tomada en la fase 9; registrada el 2026-12-03

## Contexto
Para enviar avisos hay que saber qué chat de Telegram pertenece a qué cliente. La primera idea era que
el cliente escribiera su DNI al bot, pero el DNI no es secreto: quien conozca el DNI de otra persona
podría vincular su propio Telegram y ver sus deudas (amenaza 1 de `docs/seguridad.md`).

## Decisión
El administrador genera en el panel un **código de 8 caracteres, de un solo uso y válido 48 h**, y envía
al cliente el enlace `t.me/<bot>?start=<código>`. Al abrirlo, el bot recibe `/start <código>` y llama a
`POST /api/clientes/vinculaciones-telegram` (crea una *vinculación*: la URL nombra un recurso, no un verbo).

## Alternativas consideradas
### Vincular con el DNI
- A favor: el cliente no necesita nada más.
- En contra: suplantación trivial.
- Descartada.

### Vincular con el número de teléfono (contacto compartido)
- A favor: Telegram verifica el número.
- En contra: el teléfono registrado puede no coincidir o estar desactualizado; más pasos para el cliente.
- Descartada.

## Consecuencias
- Solo quien recibe el enlace del administrador puede vincularse.
- Cada vinculación requiere que el administrador entregue el enlace por otro canal (WhatsApp, correo).
- Además, cada botón (`PAGUE:<id>`) verifica que la deuda sea del cliente vinculado a ese chat.
