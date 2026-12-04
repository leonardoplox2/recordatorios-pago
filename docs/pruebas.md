# Guía de pruebas del sistema

Pruebas manuales de punta a punta, en orden. Cada prueba dice **qué hacer** y **qué debe pasar**.
Marca ✅ o ❌ en cada una. Si algo falla, anota el paso y el mensaje de error.

Necesitas: la PC con Docker Desktop, tu celular con Telegram y una terminal PowerShell en
`C:\projects\recordatorios-pago`.

---

## 0. Preparación

| # | Hacer | Resultado esperado |
|---|---|---|
| 0.1 | `$env:TELEGRAM_BOT_TOKEN = Read-Host "Pega el token del bot"` | No se muestra nada (el token no queda en pantalla) |
| 0.2 | `docker compose up -d --build` | Termina sin errores |
| 0.3 | `docker compose ps` | 10 contenedores `running`; `postgres` y `rabbitmq` en `healthy` |
| 0.4 | Abrir `http://localhost:8080/api/telegram/estado` | `"modo":"REAL"` y `"botUsername":"RecordatoriosUntelsBot"` |
| 0.5 | Abrir `http://localhost:5173` | Se ve el panel con el menú de 5 secciones |

> Los servicios tardan ~1 minuto en registrarse en Eureka. Si el panel muestra "No se pudo cargar",
> espera y recarga.

Para ver los ids de las deudas en las pruebas con la terminal:

```powershell
(Invoke-RestMethod "http://localhost:8080/api/deudas?size=50").content | Select-Object id, clienteNombre, concepto, estado
```

---

## 1. Clientes

| # | Hacer | Resultado esperado |
|---|---|---|
| 1.1 | Clientes → **Nuevo cliente**: nombres `Ana`, apellidos `Torres`, DNI `12345678` → Guardar | Aparece en la tabla, situación "Al día" |
| 1.2 | Crear otro cliente con el **mismo DNI** `12345678` | Mensaje en rojo "Ya existe un cliente con DNI 12345678" (409) |
| 1.3 | Crear un cliente con DNI `123` | El navegador no deja guardar (debe tener 8 dígitos) |
| 1.4 | Buscar `torres` → Buscar | Solo aparece Ana Torres |
| 1.5 | Buscar `zzz` | "Ningún cliente coincide con «zzz»" |

## 2. Vincular Telegram

Tu celular ya está vinculado a **Juan**. Un chat solo puede pertenecer a un cliente, así que con Ana se
prueba la protección; la vinculación completa se prueba con otro celular (opcional).

| # | Hacer | Resultado esperado |
|---|---|---|
| 2.1 | En Ana, pulsar **Vincular** | Aparece un enlace `https://t.me/RecordatoriosUntelsBot?start=XXXXXXXX` y la fecha en que vence (48 h) |
| 2.2 | **Copiar enlace**, enviártelo y abrirlo en **tu** celular → Iniciar | "Este Telegram ya está vinculado a otro cliente." (no se puede robar un chat ajeno) |
| 2.3 | En el bot escribir `/start ABCD1234` | "Código inválido o vencido. Pide un enlace nuevo a tu asesor." |
| 2.4 | En el bot escribir `/start` | "Hola Juan, tu chat ya está vinculado…" |
| 2.5 | *(Opcional, con otro celular)* abrir el enlace de 2.1 | "Listo, Ana…" y en Clientes Ana pasa a "Vinculado". Abrir el mismo enlace otra vez desde un tercer chat → "Código inválido o vencido" (un solo uso) |

## 3. Deudas y programación de avisos

| # | Hacer | Resultado esperado |
|---|---|---|
| 3.1 | Deudas → **Nueva deuda**: cliente Ana, concepto `Cuota 1`, monto `150`, vence **dentro de 10 días** | Aparece como "Pendiente", "en 10 días" |
| 3.2 | Ir a **Avisos** → filtro "Programados" | Avisos de Cuota 1 según el riesgo. Cliente nuevo = riesgo **BAJO**: 3 avisos (3 días antes, el día, 3 días después) a las 10:00 |
| 3.3 | En Deudas, Cuota 1 → **Prórroga** → nueva fecha +5 días → Guardar prórroga | En Avisos, las fechas de Cuota 1 se movieron 5 días |
| 3.4 | En Avisos, **Cancelar** un aviso programado | Pasa a "Cancelado" |
| 3.5 | Filtro "Cancelados" → **Reactivar** | Vuelve a "Programado" |
| 3.6 | Deudas → filtros "Pendientes", "Pagadas"… | Cada filtro muestra solo ese estado |

## 4. Envío del aviso por Telegram

Se usa **Juan** (vinculado a tu celular). Crea en Deudas una deuda para Juan: concepto `Cuota prueba`,
monto `150`, vence en 10 días. Los avisos automáticos salen en su fecha; para no esperar, crea uno
**manual para ahora** (cambia `5` por el id de Cuota prueba):

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/recordatorios -ContentType 'application/json' -Body '{"deudaId": 5}'
```

| # | Hacer | Resultado esperado |
|---|---|---|
| 4.1 | Ejecutar el comando | Responde un recordatorio con `estado: PROGRAMADO` y `diaRelativo` vacío |
| 4.2 | Esperar hasta 1 minuto y mirar el celular | Llega el mensaje con nombre, concepto, **monto exacto** y fecha, y 3 botones: ✅ Ya pagué, 📅 Pedir prórroga y 📋 Mis deudas |
| 4.3 | En Avisos, filtro "Enviados" | El aviso manual aparece "Entregado", momento "Manual" |
| 4.4 | En Historial | "Aviso entregado" para Juan |

## 5. Respuestas del cliente desde Telegram

| # | Hacer (en el celular) | Resultado esperado |
|---|---|---|
| 5.1 | Pulsar **📋 Mis deudas** | Lista de pagos pendientes con monto y vencimiento |
| 5.2 | Pulsar **📅 Pedir prórroga** | "Tu solicitud de prórroga de Cuota prueba fue enviada al administrador." En Historial: "Pidió prórroga" |
| 5.3 | Escribir un texto, p. ej. `pago el viernes` | "Mensaje recibido. El administrador lo revisará." En Historial: "Escribió un mensaje" con el texto |
| 5.4 | Pulsar **✅ Ya pagué** | "Gracias. Registramos tu reporte de pago de Cuota prueba…" |
| 5.5 | En el panel: **Panel** | Cuota prueba aparece en "Pagos por confirmar" |
| 5.6 | En **Avisos** | Los avisos automáticos de Cuota prueba están "Pausado" |

## 6. Confirmar o rechazar el pago

| # | Hacer | Resultado esperado |
|---|---|---|
| 6.1 | En el Panel, Cuota prueba → **No recibido** | Sale de la lista; en Deudas vuelve a "Pendiente"; en Avisos los pausados vuelven a "Programado" |
| 6.2 | En el celular, pulsar otra vez **✅ Ya pagué** (en el mensaje anterior) | Vuelve a aparecer en "Pagos por confirmar" |
| 6.3 | En el Panel → **Confirmar pago** | Se estampa el sello violeta "Pagado" y la fila desaparece |
| 6.4 | Deudas → filtro "Pagadas" | Cuota prueba con sello "Pagado" y "pagada el …" |
| 6.5 | Avisos | Los avisos de Cuota prueba quedaron "Cancelado" |
| 6.6 | En el celular pulsar **✅ Ya pagué** otra vez | "Esa deuda no está disponible." |
| 6.7 | Panel → cifras | "Cobrado" subió S/ 150 |

## 7. Panel e historial

| # | Hacer | Resultado esperado |
|---|---|---|
| 7.1 | Panel | 4 cifras con íconos; gráficos "Deudas por estado" y "Avisos por día" con datos |
| 7.2 | Historial → "Respuestas" | Solo respuestas del cliente (pago, prórroga, texto, vinculación) |
| 7.3 | Historial → "Desde" posterior a "Hasta" | Mensaje de error en rojo; la página no se rompe |
| 7.4 | Cambiar de sección en el menú | El contenido aparece con un fundido suave |

## 8. Errores y resiliencia

| # | Hacer | Resultado esperado |
|---|---|---|
| 8.1 | Clientes → Ana (tiene Cuota 1 sin pagar) → **Eliminar** → Aceptar | Mensaje en rojo "El cliente tiene deudas sin pagar" (409) |
| 8.2 | `docker compose stop ms-telegram`, crear un aviso manual (paso 4) y esperar 1 min | El aviso queda "Enviando" (el mensaje espera en RabbitMQ) |
| 8.3 | `docker compose start ms-telegram` | En ~1 min llega el mensaje al celular y el aviso pasa a "Entregado" |
| 8.4 | `docker compose stop ms-ia`, crear aviso manual, esperar 1 min, `docker compose start ms-ia` | Al volver ms-ia el mensaje se redacta y se envía (nada se pierde) |
| 8.5 | Sin Ollama alcanzable (lo normal en Docker) | Los mensajes salen igual, con **plantilla** |
| 8.6 | Recargar el navegador estando en `http://localhost:5173/deudas` | Carga la página de Deudas (no da 404) |

## 9. Seguridad

| # | Hacer | Resultado esperado |
|---|---|---|
| 9.1 | Abrir `http://localhost:8081/api/clientes` | No conecta: los microservicios no están expuestos, solo el gateway |
| 9.2 | Abrir `http://localhost:8080/api/clientes?sort=xyz` | 400 "No se puede ordenar por…" (no un error 500) |
| 9.3 | Abrir `http://localhost:15672` y entrar con `guest` / `guest` | Login rechazado (RabbitMQ usa las claves del `.env`) |
| 9.4 | `docker compose logs ms-telegram \| Select-String "bot[0-9]"` | No aparece nada: el token nunca se escribe en los logs |
| 9.5 | `git status` | `.env` no aparece (está ignorado) |

## 10. Pruebas automáticas

| # | Hacer | Resultado esperado |
|---|---|---|
| 10.1 | `cd ms-seguimiento; .\mvnw.cmd test` | `Tests run: 16, Failures: 0` |
| 10.2 | `cd frontend; npm run lint; npm run build` | Sin errores |
| 10.3 | GitHub → pestaña **Actions** | Último "CI" en verde (7 servicios + frontend + docker) |

---

## Al terminar

```powershell
docker compose stop        # apaga todo sin borrar datos
```

`docker compose down -v` **borra la base de datos** (clientes, deudas e historial). Úsalo solo si quieres
empezar de cero.
