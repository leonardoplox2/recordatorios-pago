package pe.recordatorios.clientes.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.recordatorios.clientes.dto.*;
import pe.recordatorios.clientes.model.EstadoDeuda;
import pe.recordatorios.clientes.service.DeudaService;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class DeudaController {

    private final DeudaService service;

    // --- Deudas como sub-recurso de un cliente ---
    @GetMapping("/api/clientes/{clienteId}/deudas")
    public List<DeudaResponse> deCliente(@PathVariable Long clienteId) {
        return service.deCliente(clienteId);
    }

    @PostMapping("/api/clientes/{clienteId}/deudas")
    public ResponseEntity<DeudaResponse> crear(@PathVariable Long clienteId, @Valid @RequestBody DeudaInput in) {
        var creada = service.crear(clienteId, in);
        return ResponseEntity.created(URI.create("/api/deudas/" + creada.id())).body(creada);
    }

    @GetMapping("/api/clientes/{clienteId}/perfil-pago")
    public PerfilPago perfil(@PathVariable Long clienteId) {
        return service.perfil(clienteId);
    }

    // --- Deudas como recurso propio ---
    @GetMapping("/api/deudas")
    public PagedModel<DeudaResponse> listar(
            @RequestParam(required = false) EstadoDeuda estado,
            @RequestParam(required = false) Long clienteId,
            @PageableDefault(size = 20, sort = "fechaVencimiento") Pageable pageable) {
        return new PagedModel<>(service.listar(estado, clienteId, pageable));
    }

    @GetMapping("/api/deudas/resumen")   // va antes que /{id} en importancia: Spring prefiere la ruta literal
    public ResumenDeudas resumen() {
        return service.resumen();
    }

    @GetMapping("/api/deudas/{id}")
    public DeudaResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PatchMapping("/api/deudas/{id}")
    public DeudaResponse actualizar(@PathVariable Long id, @Valid @RequestBody DeudaPatch in) {
        return service.actualizar(id, in);
    }

    @DeleteMapping("/api/deudas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}