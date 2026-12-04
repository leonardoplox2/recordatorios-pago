# ADR-0001: Microservicios con una base de datos por servicio

## Estado
Aceptada

## Fecha
Tomada en las fases 3–5; registrada el 2026-12-03

## Contexto
El curso pide una arquitectura de microservicios. El dominio tiene partes con ritmos distintos: el registro
de deudores (CRUD), la programación de avisos (tareas por tiempo), la redacción con IA (lenta e inestable),
el bot de Telegram (conexión externa permanente) y el historial (solo escritura y consultas).

## Decisión
Siete proyectos Spring Boot independientes (sin pom padre): `eureka-server`, `api-gateway` y cinco
servicios de negocio. Los que guardan datos tienen **su propia base** en PostgreSQL (`db_clientes`,
`db_recordatorios`, `db_seguimiento`) y ningún servicio lee la base de otro. El panel entra solo por el
gateway (`lb://` vía Eureka).

## Alternativas consideradas
### Monolito modular
- A favor: más simple de desarrollar, desplegar y depurar; una sola transacción.
- En contra: no cumple el objetivo académico; la IA lenta o el bot caído afectarían a todo el sistema.
- Descartada por el alcance del curso.

### Microservicios con una base compartida
- A favor: consultas con JOIN entre deudas, recordatorios e historial.
- En contra: acopla los servicios por el esquema; un cambio de tabla rompe a otros.
- Descartada: elimina la independencia que justifica los microservicios.

## Consecuencias
- Cada servicio se puede reiniciar, escalar o reescribir sin tocar a los demás.
- Los datos de otro servicio se obtienen por API (Feign) o se copian en los eventos
  (p. ej. el recordatorio guarda `clienteId` y `nivelRiesgo`).
- Más piezas que operar: se resolvió con `docker-compose.yml` y CI que construye las 8 imágenes.
- Sin transacciones entre servicios: la consistencia es eventual (ver ADR-0002).
