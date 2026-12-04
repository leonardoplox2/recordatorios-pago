package pe.recordatorios.recordatorios.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.recordatorios.recordatorios.evento.DeudaEvento;
import pe.recordatorios.recordatorios.ia.Estrategia;
import pe.recordatorios.recordatorios.ia.IaClient;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.model.Recordatorio;
import pe.recordatorios.recordatorios.repository.RecordatorioRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static pe.recordatorios.recordatorios.model.EstadoRecordatorio.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgramadorService {

    static final List<EstadoRecordatorio> PENDIENTES = List.of(PROGRAMADO, PAUSADO);

    private final RecordatorioRepository repo;
    private final IaClient ia;

    // deuda.creada / deuda.actualizada → se rehace el calendario de avisos de esa deuda
    @Transactional
    public void programar(DeudaEvento e, boolean esNueva) {
        repo.borrarAutomaticos(e.deudaId(), PENDIENTES);   // una prórroga cambia todas las fechas
        if ("PAGADA".equals(e.estado())) return;

        var estado = "PAGO_REPORTADO".equals(e.estado()) ? PAUSADO : PROGRAMADO;   // espera la confirmación del admin
        var est = estrategia(e.clienteId());
        var ahora = LocalDateTime.now();

        List<Recordatorio> nuevos = new ArrayList<>();
        for (int dia : est.diasRelativos()) {
            var fecha = e.fechaVencimiento().plusDays(dia).atTime(est.horaEnvio());
            if (fecha.isAfter(ahora)) nuevos.add(nuevo(e, dia, fecha, est.nivel(), estado));   // los del pasado no
        }
        // Deuda recién registrada: aviso inmediato para que el cliente se entere desde el primer día
        // (solo al crearla, no en cada prórroga). diaRelativo = días respecto al vencimiento (-10 = faltan 10)
        if (esNueva) {
            int dia = (int) ChronoUnit.DAYS.between(e.fechaVencimiento(), ahora.toLocalDate());
            nuevos.add(nuevo(e, dia, ahora, est.nivel(), estado));
        }
        repo.saveAll(nuevos);
        log.info("Deuda {}: {} aviso(s) {} (riesgo {})", e.deudaId(), nuevos.size(), estado, est.nivel());
    }

    // deuda.cerrada (pagada o eliminada) → ya no se avisa
    @Transactional
    public void cancelar(Long deudaId) {
        repo.findByDeudaIdAndEstadoIn(deudaId, PENDIENTES).forEach(r -> r.setEstado(CANCELADO));
    }   // sin save(): JPA guarda los cambios de entidades cargadas al terminar la transacción

    private Estrategia estrategia(Long clienteId) {
        try {
            return ia.estrategia(clienteId);
        } catch (Exception ex) {   // ms-ia caído o lento: el flujo no se detiene
            log.warn("ms-ia no respondió ({}); se usa estrategia MEDIO", ex.getClass().getSimpleName());
            return Estrategia.porDefecto();
        }
    }

    private static Recordatorio nuevo(DeudaEvento e, int dia, LocalDateTime fecha, String nivel, EstadoRecordatorio estado) {
        var r = new Recordatorio();
        r.setDeudaId(e.deudaId());
        r.setClienteId(e.clienteId());
        r.setDiaRelativo(dia);
        r.setFechaProgramada(fecha);
        r.setNivelRiesgo(nivel);
        r.setEstado(estado);
        return r;
    }
}