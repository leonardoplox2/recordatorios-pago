package pe.recordatorios.clientes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.recordatorios.clientes.dto.*;
import pe.recordatorios.clientes.model.Deuda;
import pe.recordatorios.clientes.model.EstadoDeuda;
import pe.recordatorios.clientes.repository.DeudaRepository;
import pe.recordatorios.clientes.evento.EventosDeuda;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;

@Slf4j   // Lombok: crea "log" para escribir mensajes en la consola
@Service
@RequiredArgsConstructor
@Transactional
public class DeudaService {

    private static final int DIAS_PARA_INCUMPLIDA = 30;

    private final DeudaRepository deudas;
    private final ClienteService clienteService;
    private final EventosDeuda eventos;

    @Transactional(readOnly = true)
    public List<DeudaResponse> deCliente(Long clienteId) {
        clienteService.buscar(clienteId);   // 404 si el cliente no existe
        return deudas.findByClienteIdOrderByFechaVencimientoAsc(clienteId).stream()
                .map(DeudaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public Page<DeudaResponse> listar(EstadoDeuda estado, Long clienteId, Pageable pageable) {
        return deudas.buscar(estado, clienteId, pageable).map(DeudaResponse::de);
    }

    @Transactional(readOnly = true)
    public DeudaResponse obtener(Long id) {
        return DeudaResponse.de(buscar(id));
    }

    public DeudaResponse crear(Long clienteId, DeudaInput in) {
        var d = new Deuda();
        d.setCliente(clienteService.buscar(clienteId));
        d.setConcepto(in.concepto());
        d.setMonto(in.monto());
        d.setFechaVencimiento(in.fechaVencimiento());
        d.setEstado(estadoSegunFecha(in.fechaVencimiento()));   // si ya pasó la fecha, nace VENCIDA
        deudas.save(d);
        eventos.publicar("creada", d);
        return DeudaResponse.de(d);
    }

    public DeudaResponse actualizar(Long id, DeudaPatch in) {
        var d = buscar(id);
        // una deuda pagada es historial: cambiar su fecha alteraría el perfil de pago que usa la IA
        if (d.getEstado() == EstadoDeuda.PAGADA
                && (in.concepto() != null || in.monto() != null || in.fechaVencimiento() != null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Una deuda pagada no se puede modificar");
        }
        if (in.concepto() != null) d.setConcepto(in.concepto());
        if (in.monto() != null) d.setMonto(in.monto());
        if (in.fechaVencimiento() != null) {
            d.setFechaVencimiento(in.fechaVencimiento());
            // prórroga: una deuda VENCIDA con nueva fecha futura vuelve a PENDIENTE
            if (d.getEstado() != EstadoDeuda.PAGADA && d.getEstado() != EstadoDeuda.PAGO_REPORTADO) {
                d.setEstado(estadoSegunFecha(in.fechaVencimiento()));
            }
        }
        if (in.estado() != null) cambiarEstado(d, in.estado());
        // pagada = ya no se necesitan recordatorios; si no, que los reprogramen
        eventos.publicar(d.getEstado() == EstadoDeuda.PAGADA ? "cerrada" : "actualizada", d);
        return DeudaResponse.de(d);
    }

    public void eliminar(Long id) {
        var d = buscar(id);
        eventos.publicar("cerrada", d);   // se arma el evento antes de borrar; se envía tras el commit
        deudas.delete(d);
    }

    // Lo llama el listener cuando el cliente presiona "Ya pagué"
    public void reportarPago(Long deudaId) {
        var d = deudas.findById(deudaId).orElse(null);
        // RabbitMQ puede entregar el mismo mensaje 2 veces: si ya está reportada o pagada, no se hace nada
        if (d == null || d.getEstado() == EstadoDeuda.PAGADA || d.getEstado() == EstadoDeuda.PAGO_REPORTADO) {
            return;
        }
        d.setEstado(EstadoDeuda.PAGO_REPORTADO);
        eventos.publicar("actualizada", d);   // ms-recordatorios pausará los avisos de cobro
    }

    // Lo llama el listener cuando el cliente envía el voucher. El voucher también cuenta como
    // reporte de pago: si llega antes que el «Ya pagué» (eventos en colas distintas), igual queda PAGO_REPORTADO
    public void guardarComprobante(Long deudaId, Long clienteId, String archivoId) {
        var d = deudas.findById(deudaId).orElse(null);
        if (d == null || d.getEstado() == EstadoDeuda.PAGADA || !d.getCliente().getId().equals(clienteId)
                || archivoId.length() > 200) {
            return;
        }
        d.setComprobanteId(archivoId);
        d.setComprobanteEn(LocalDateTime.now());
        reportarPago(deudaId);
    }

    @Transactional(readOnly = true)
    public PerfilPago perfil(Long clienteId) {
        clienteService.buscar(clienteId);
        return PerfilPago.de(clienteId, deudas.findByClienteIdOrderByFechaVencimientoAsc(clienteId));
    }

    @Transactional(readOnly = true)
    public ResumenDeudas resumen() {
        var cantidad = new EnumMap<EstadoDeuda, Long>(EstadoDeuda.class);
        var porCobrar = BigDecimal.ZERO;
        var cobrado = BigDecimal.ZERO;
        for (Object[] fila : deudas.totalesPorEstado()) {   // fila = [estado, cantidad, suma]
            var estado = (EstadoDeuda) fila[0];
            var monto = (BigDecimal) fila[2];
            cantidad.put(estado, (Long) fila[1]);
            if (estado == EstadoDeuda.PAGADA) cobrado = cobrado.add(monto);
            else porCobrar = porCobrar.add(monto);
        }
        return new ResumenDeudas(
                cantidad.getOrDefault(EstadoDeuda.PENDIENTE, 0L),
                cantidad.getOrDefault(EstadoDeuda.VENCIDA, 0L),
                cantidad.getOrDefault(EstadoDeuda.PAGO_REPORTADO, 0L),
                cantidad.getOrDefault(EstadoDeuda.PAGADA, 0L),
                cantidad.getOrDefault(EstadoDeuda.INCUMPLIDA, 0L),
                porCobrar, cobrado);
    }

    // Se ejecuta todos los días a las 00:05 y también al arrancar el servicio
    @Scheduled(cron = "0 5 0 * * *")
    @EventListener(ApplicationReadyEvent.class)
    public void actualizarVencimientos() {
        var hoy = LocalDate.now();
        int cambios = 0;
        for (var d : deudas.findByEstadoAndFechaVencimientoBefore(EstadoDeuda.PENDIENTE, hoy)) {
            d.setEstado(EstadoDeuda.VENCIDA);
            cambios++;
        }
        for (var d : deudas.findByEstadoAndFechaVencimientoBefore(EstadoDeuda.VENCIDA, hoy.minusDays(DIAS_PARA_INCUMPLIDA))) {
            d.setEstado(EstadoDeuda.INCUMPLIDA);
            cambios++;
        }
        log.info("Vencimientos actualizados: {} deudas cambiaron de estado", cambios);
    }

    // Reglas del contrato: el admin solo confirma un pago (PAGADA) o rechaza un pago reportado (PENDIENTE)
    private void cambiarEstado(Deuda d, EstadoDeuda nuevo) {
        switch (nuevo) {
            case PAGADA -> {
                if (d.getEstado() != EstadoDeuda.PAGADA) {   // repetir la petición no cambia la fecha de pago
                    d.setEstado(EstadoDeuda.PAGADA);
                    d.setFechaPago(LocalDate.now());
                    eventos.pagoRevisado(d, "CONFIRMADO");
                }
            }
            case PENDIENTE -> {
                if (d.getEstado() != EstadoDeuda.PAGO_REPORTADO) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se puede rechazar un pago reportado");
                }
                d.setEstado(estadoSegunFecha(d.getFechaVencimiento()));
                // "No recibido": el voucher ya no vale; si vuelve a pagar, enviará otro
                d.setComprobanteId(null);
                d.setComprobanteEn(null);
                eventos.pagoRevisado(d, "RECHAZADO");
            }
            default -> throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El estado " + nuevo + " lo asigna el sistema, no se puede poner a mano");
        }
    }

    private static EstadoDeuda estadoSegunFecha(LocalDate vencimiento) {
        var hoy = LocalDate.now();
        if (vencimiento.isBefore(hoy.minusDays(DIAS_PARA_INCUMPLIDA))) return EstadoDeuda.INCUMPLIDA;
        if (vencimiento.isBefore(hoy)) return EstadoDeuda.VENCIDA;
        return EstadoDeuda.PENDIENTE;
    }

    private Deuda buscar(Long id) {
        return deudas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Deuda " + id + " no existe"));
    }
}