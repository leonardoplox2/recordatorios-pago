package pe.recordatorios.recordatorios.cliente;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-clientes")
public interface ClientesClient {

    @GetMapping("/api/deudas/{id}")
    DeudaDto deuda(@PathVariable("id") Long id);

    @GetMapping("/api/clientes/{id}")
    ClienteDto cliente(@PathVariable("id") Long id);

        default DeudaDto deudaOrNull(Long id) {
        try {
            return deuda(id);
        } catch (feign.FeignException.NotFound e) {
            return null;
        }
    }
}