package pe.recordatorios.recordatorios.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.recordatorios.recordatorios.dto.RecordatorioInput;
import pe.recordatorios.recordatorios.dto.RecordatorioPatch;
import pe.recordatorios.recordatorios.dto.RecordatorioResponse;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.service.RecordatorioService;

import java.net.URI;

@RestController
@RequestMapping("/api/recordatorios")
@RequiredArgsConstructor
public class RecordatorioController {

    private final RecordatorioService service;

    @GetMapping
    public PagedModel<RecordatorioResponse> listar(
            @RequestParam(required = false) EstadoRecordatorio estado,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long deudaId,
            @PageableDefault(size = 20, sort = "fechaProgramada") Pageable pageable) {
        return new PagedModel<>(service.listar(estado, clienteId, deudaId, pageable));
    }

    @GetMapping("/{id}")
    public RecordatorioResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<RecordatorioResponse> crear(@Valid @RequestBody RecordatorioInput in) {
        var creado = service.crear(in);
        return ResponseEntity.created(URI.create("/api/recordatorios/" + creado.id())).body(creado);
    }

    @PatchMapping("/{id}")
    public RecordatorioResponse actualizar(@PathVariable Long id, @Valid @RequestBody RecordatorioPatch in) {
        return service.actualizar(id, in);
    }
}