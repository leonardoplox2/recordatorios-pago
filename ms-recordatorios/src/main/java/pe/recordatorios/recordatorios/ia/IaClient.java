package pe.recordatorios.recordatorios.ia;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-ia")
public interface IaClient {

    @GetMapping("/api/ia/estrategias/{clienteId}")
    Estrategia estrategia(@PathVariable("clienteId") Long clienteId);
}