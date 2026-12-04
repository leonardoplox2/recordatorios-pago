# Recordatorios de pago inteligentes

Módulo que gestiona deudores y sus deudas, programa recordatorios de pago según el riesgo de cada
cliente, redacta los mensajes con una IA local y los envía por un bot de Telegram. El cliente responde
desde el chat ("Ya pagué", "Pedir prórroga", "Mis deudas") y el administrador confirma los pagos desde
un panel web.

Proyecto universitario: microservicios con Spring Boot, mensajería con RabbitMQ, IA con Ollama y
frontend con React.

## Arquitectura

```mermaid
flowchart LR
    panel["Panel web<br/>React · :5173"] --> gw["API Gateway<br/>:8080"]
    gw --> cli["ms-clientes<br/>deudores y deudas"]
    gw --> rec["ms-recordatorios<br/>programación"]
    gw --> ia["ms-ia<br/>riesgo y mensajes"]
    gw --> tg["ms-telegram<br/>bot"]
    gw --> seg["ms-seguimiento<br/>historial"]
    eureka["Eureka :8761"] -.registro.- gw

    cli -- "deuda.creada / actualizada / cerrada" --> mq(("RabbitMQ<br/>pagos.events"))
    mq --> rec
    rec -- "recordatorio.listo" --> mq --> ia
    ia -- "mensaje.generado" --> mq --> tg
    tg -- "notificacion.resultado<br/>respuesta.recibida" --> mq --> seg
    ia --> ollama["Ollama local<br/>qwen2.5:7b"]
    tg <--> telegram["Telegram Bot API"]

    cli --- db1[(db_clientes)]
    rec --- db2[(db_recordatorios)]
    seg --- db3[(db_seguimiento)]
```

| Servicio | Puerto interno | Responsabilidad |
|---|---|---|
| eureka-server | 8761 | Registro de servicios |
| api-gateway | **8080** | Entrada única; rutas `lb://` hacia cada servicio |
| ms-clientes | 8081 | CRUD de deudores y deudas, código de vinculación con Telegram |
| ms-recordatorios | 8082 | Programa avisos antes, el día y después del vencimiento |
| ms-ia | 8083 | Calcula el riesgo del cliente y redacta el mensaje (con plantilla de respaldo) |
| ms-telegram | 8084 | Envía mensajes con botones y recibe respuestas (long polling) |
| ms-seguimiento | 8085 | Historial de avisos, respuestas y errores; resumen para el panel |
| frontend | **5173** | Panel de administración |

Solo los puertos **8080** y **5173** se publican. Postgres (5433) y el panel de RabbitMQ (15672) quedan
accesibles únicamente desde `127.0.0.1`.

### Flujo principal
1. El administrador registra una deuda → `ms-clientes` publica `deuda.creada`.
2. `ms-recordatorios` pide a `ms-ia` la estrategia según el riesgo y programa los avisos:

   | Riesgo | Días respecto al vencimiento | Tono |
   |---|---|---|
   | Bajo | −3, 0, +3 | Amable |
   | Medio | −5, −2, 0, +2, +5 | Cordial |
   | Alto | −7, −3, −1, 0, +1, +3, +7 | Firme |

3. A la hora programada publica `recordatorio.listo`; `ms-ia` redacta el mensaje y `ms-telegram` lo envía.
4. El cliente pulsa "Ya pagué" → la deuda pasa a `PAGO_REPORTADO` y los avisos se pausan.
5. El administrador confirma en el panel → `PAGADA` (o "No recibido" → vuelve a `PENDIENTE`).
6. `ms-seguimiento` registra cada envío y cada respuesta.

## Puesta en marcha (Docker)

Requisitos: Docker Desktop. Opcional: [Ollama](https://ollama.com) con `ollama pull qwen2.5:7b`.

```powershell
Copy-Item .env.example .env        # luego edita .env y pon tus propias claves
docker compose up -d --build       # la primera vez tarda varios minutos
docker compose ps                  # 10 contenedores; postgres y rabbitmq en "healthy"
```

Abre **http://localhost:5173**.

### Bot de Telegram
Sin token el bot funciona en **modo simulación** (registra los envíos pero no los manda). Para el bot real,
crea uno con @BotFather y pasa el token **solo por variable de entorno** (nunca en un archivo):

```powershell
$env:TELEGRAM_BOT_TOKEN = Read-Host "Pega el token del bot"
docker compose up -d ms-telegram
```

`http://localhost:8080/api/telegram/estado` debe responder `"modo":"REAL"`. Para vincular un cliente, en
**Clientes → Vincular** se genera un enlace de un solo uso (48 h) que el cliente abre en su celular.

### IA local
`ms-ia` usa Ollama en `OLLAMA_URL` (por defecto `http://host.docker.internal:11434`). En Windows Ollama
escucha solo en `127.0.0.1`, así que desde Docker no responde y se usan **plantillas** de mensaje: el flujo
nunca se detiene por la IA. Para usar la IA desde Docker, define `OLLAMA_HOST=0.0.0.0` antes de iniciar
Ollama (expone Ollama a tu red local).

## Desarrollo

| Comando | Dónde | Qué hace |
|---|---|---|
| `.\mvnw.cmd spring-boot:run` | carpeta del servicio | Arranca un servicio fuera de Docker |
| `.\mvnw.cmd test` | carpeta del servicio | Tests (ms-seguimiento tiene 16 tests unitarios) |
| `npm run dev` | `frontend/` | Panel con recarga en caliente en :5173 |
| `npm run lint` / `npm run build` | `frontend/` | Revisión de estilo / compilación |
| `docker compose up -d postgres rabbitmq` | raíz | Solo la infraestructura |

Fuera de Docker, los servicios leen `DB_PASS`, `SPRING_RABBITMQ_USERNAME` y `SPRING_RABBITMQ_PASSWORD`
de variables de entorno (los mismos valores del `.env`).

El CI (`.github/workflows/ci.yml`) corre en cada push: tests de los 7 servicios, lint y build del frontend,
y build de todas las imágenes Docker.

## Documentación
- Contratos de la API: [`docs/api/`](docs/api) (errores en formato Problem Details, RFC 9457).
- Modelo de amenazas y controles: [`docs/seguridad.md`](docs/seguridad.md).
- Decisiones de arquitectura: [`docs/adr/`](docs/adr).
- Guía de pruebas manuales paso a paso: [`docs/pruebas.md`](docs/pruebas.md).

## Limitaciones conocidas
- El panel **no tiene login** (en producción: autenticación en el gateway con Spring Security + OAuth2/JWT).
- Sin cola de mensajes muertos: un evento que falla 3 veces queda solo en el log.
- Si un envío no devuelve resultado, el recordatorio queda en `EN_PROCESO`.
- Sin política de retención del historial.
