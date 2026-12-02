package pe.recordatorios.ia.cliente;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Feign: escribes solo la interfaz y Spring genera la llamada HTTP.
// name = nombre en Eureka → no hay URL ni puerto escritos.
@FeignClient(name = "ms-clientes")
public interface ClientesClient {

    @GetMapping("/api/clientes/{id}/perfil-pago")
    PerfilPago perfil(@PathVariable("id") Long id);
}