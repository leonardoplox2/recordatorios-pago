package pe.recordatorios.clientes.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.recordatorios.clientes.dto.ClienteInput;
import pe.recordatorios.clientes.dto.ClientePatch;
import pe.recordatorios.clientes.dto.ClienteResponse;
import pe.recordatorios.clientes.dto.CodigoVinculacion;
import pe.recordatorios.clientes.dto.VinculacionInput;
import pe.recordatorios.clientes.service.ClienteService;

import java.net.URI;

@RestController                    // devuelve JSON
@RequestMapping("/api/clientes")   // prefijo de todas las rutas
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService service;

    @GetMapping
    public PagedModel<ClienteResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String dni,
            @RequestParam(required = false) Long telegramChatId,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {   // ?page=0&size=20
        // PagedModel = formato de página del contrato: { content: [...], page: {...} }
        return new PagedModel<>(service.listar(q, dni, telegramChatId, pageable));
    }

    @GetMapping("/{id}")
    public ClienteResponse obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> crear(@Valid @RequestBody ClienteInput in) {   // @Valid activa las validaciones
        var creado = service.crear(in);
        return ResponseEntity.created(URI.create("/api/clientes/" + creado.id())).body(creado);   // 201 + Location
    }

    @PatchMapping("/{id}")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClientePatch in) {
        return service.actualizar(id, in);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)   // 204
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }

    @PostMapping("/{id}/codigo-vinculacion")
    @ResponseStatus(HttpStatus.CREATED)
    public CodigoVinculacion generarCodigo(@PathVariable Long id) {
        return service.generarCodigo(id);
    }

    @PostMapping("/vinculaciones-telegram")
    public ClienteResponse vincularTelegram(@Valid @RequestBody VinculacionInput in) {
        return service.vincularTelegram(in);
    }
}