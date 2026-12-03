package pe.recordatorios.seguimiento.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;
import pe.recordatorios.seguimiento.dto.EventoResponse;
import pe.recordatorios.seguimiento.dto.Resumen;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.service.ConsultaService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/seguimiento")
@RequiredArgsConstructor
public class SeguimientoController {

    private final ConsultaService service;

    @GetMapping("/eventos")
    public PagedModel<EventoResponse> eventos(
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long deudaId,
            @RequestParam(required = false) LocalDate desde,     // formato yyyy-MM-dd
            @RequestParam(required = false) LocalDate hasta,
            @PageableDefault(size = 20, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(service.eventos(categoria, tipo, clienteId, deudaId, desde, hasta, pageable));
    }

    @GetMapping("/resumen")
    public Resumen resumen(@RequestParam(required = false) LocalDate desde,
                           @RequestParam(required = false) LocalDate hasta) {
        return service.resumen(desde, hasta);
    }
}