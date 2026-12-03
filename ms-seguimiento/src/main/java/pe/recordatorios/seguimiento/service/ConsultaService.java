package pe.recordatorios.seguimiento.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.recordatorios.seguimiento.dto.EventoResponse;
import pe.recordatorios.seguimiento.dto.Resumen;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.repository.EventoRepository;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // solo lectura: el historial no se modifica por API
public class ConsultaService {

    private final EventoRepository repo;

    public Page<EventoResponse> eventos(Categoria categoria, String tipo, Long clienteId, Long deudaId,
                                        LocalDate desde, LocalDate hasta, Pageable pageable) {
        var rango = Rango.de(desde, hasta, LocalDate.now());
        return repo.buscar(categoria, tipo, clienteId, deudaId, rango.inicio(), rango.fin(), pageable)
                .map(EventoResponse::de);
    }

    public Resumen resumen(LocalDate desde, LocalDate hasta) {
        var rango = Rango.de(desde, hasta, LocalDate.now());
        var eventos = repo.findByFechaGreaterThanEqualAndFechaLessThan(rango.inicio(), rango.fin());
        return ResumenCalculador.calcular(rango.desde(), rango.hasta(), eventos);
    }
}