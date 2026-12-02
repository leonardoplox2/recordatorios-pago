package pe.recordatorios.recordatorios.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.recordatorios.recordatorios.cliente.ClientesClient;
import pe.recordatorios.recordatorios.dto.RecordatorioInput;
import pe.recordatorios.recordatorios.dto.RecordatorioPatch;
import pe.recordatorios.recordatorios.dto.RecordatorioResponse;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.model.Recordatorio;
import pe.recordatorios.recordatorios.repository.RecordatorioRepository;

import java.time.LocalDateTime;

import static pe.recordatorios.recordatorios.model.EstadoRecordatorio.*;

@Service
@RequiredArgsConstructor
public class RecordatorioService {

    private final RecordatorioRepository repo;
    private final ClientesClient clientes;

    @Transactional(readOnly = true)
    public Page<RecordatorioResponse> listar(EstadoRecordatorio estado, Long clienteId, Long deudaId, Pageable p) {
        return repo.buscar(estado, clienteId, deudaId, p).map(RecordatorioResponse::de);
    }

    @Transactional(readOnly = true)
    public RecordatorioResponse obtener(Long id) {
        return RecordatorioResponse.de(buscar(id));
    }

    @Transactional
    public RecordatorioResponse crear(RecordatorioInput in) {
        var deuda = clientes.deudaOrNull(in.deudaId());
        if (deuda == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Deuda " + in.deudaId() + " no existe");
        if ("PAGADA".equals(deuda.estado()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La deuda ya está pagada");

        var r = new Recordatorio();
        r.setDeudaId(deuda.id());
        r.setClienteId(deuda.clienteId());   // se toma de ms-clientes, no del body: no se puede falsear
        r.setFechaProgramada(in.fechaProgramada() != null ? in.fechaProgramada() : LocalDateTime.now());
        r.setEstado(PROGRAMADO);             // diaRelativo null = manual (no se borra al reprogramar)
        return RecordatorioResponse.de(repo.save(r));
    }

    @Transactional
    public RecordatorioResponse actualizar(Long id, RecordatorioPatch in) {
        var r = buscar(id);
        if (r.getEstado() != PROGRAMADO && r.getEstado() != CANCELADO)   // ya enviado o en proceso: no se toca
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede modificar un recordatorio " + r.getEstado());
        if (in.estado() != null) {
            if (in.estado() != PROGRAMADO && in.estado() != CANCELADO)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "estado solo admite PROGRAMADO o CANCELADO");
            r.setEstado(in.estado());
        }
        if (in.fechaProgramada() != null) r.setFechaProgramada(in.fechaProgramada());
        return RecordatorioResponse.de(r);   // @Transactional guarda el cambio al terminar
    }

    private Recordatorio buscar(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recordatorio " + id + " no existe"));
    }
}