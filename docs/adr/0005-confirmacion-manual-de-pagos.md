# ADR-0005: El pago reportado lo confirma el administrador

## Estado
Aceptada

## Fecha
Tomada en las fases 6–9; registrada el 2026-12-03

## Contexto
El cliente puede pulsar "Ya pagué" en Telegram. El sistema no está conectado a ningún banco ni pasarela,
así que no puede comprobar que el dinero llegó.

## Decisión
"Ya pagué" deja la deuda en un estado intermedio **`PAGO_REPORTADO`** y pausa los avisos automáticos.
El administrador lo ve en "Pagos por confirmar" del panel y elige:
- **Confirmar pago** → `PAGADA` (se cancelan los avisos pendientes).
- **No recibido** → `PENDIENTE` (los avisos se reanudan).

## Alternativas consideradas
### Marcar `PAGADA` directamente al pulsar el botón
- A favor: cero trabajo manual.
- En contra: cualquiera podría saldar su deuda con un clic; los informes de cobranza serían falsos.
- Descartada.

### Integración con banco o pasarela (Yape, Niubiz…)
- A favor: confirmación automática y confiable.
- En contra: fuera del alcance; requiere convenios y credenciales comerciales.
- Posible evolución futura.

## Consecuencias
- El cliente deja de recibir avisos en cuanto reporta el pago (mejor experiencia).
- Requiere revisión humana diaria de los pagos por confirmar.
- Cada reporte y confirmación queda en el historial (ms-seguimiento) para evitar disputas.
