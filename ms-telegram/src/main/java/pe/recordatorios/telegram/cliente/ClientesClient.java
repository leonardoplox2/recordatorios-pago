package pe.recordatorios.telegram.cliente;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "ms-clientes")
public interface ClientesClient {

    @PostMapping("/api/clientes/vinculaciones-telegram")
    ClienteDto vincular(@RequestBody Vinculacion v);

    @GetMapping("/api/clientes")
    Pagina<ClienteDto> porChat(@RequestParam("telegramChatId") long chatId);

    @GetMapping("/api/clientes/{id}/deudas")
    List<DeudaDto> deudas(@PathVariable("id") Long clienteId);

    @GetMapping("/api/deudas/{id}")
    DeudaDto deuda(@PathVariable("id") Long id);

    // ¿Quién escribe? null = chat no vinculado
    default ClienteDto clienteDeChat(long chatId) {
        var lista = porChat(chatId).content();
        return lista.isEmpty() ? null : lista.get(0);
    }

    default DeudaDto deudaOrNull(Long id) {
        try {
            return deuda(id);
        } catch (feign.FeignException.NotFound e) {
            return null;
        }
    }
}