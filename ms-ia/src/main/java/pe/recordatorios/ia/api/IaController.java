package pe.recordatorios.ia.api;

import feign.FeignException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import pe.recordatorios.ia.cliente.ClientesClient;
import pe.recordatorios.ia.mensaje.DatosMensaje;
import pe.recordatorios.ia.mensaje.Mensaje;
import pe.recordatorios.ia.mensaje.RedactorMensajes;
import pe.recordatorios.ia.riesgo.AnalisisRiesgo;
import pe.recordatorios.ia.riesgo.Estrategia;
import pe.recordatorios.ia.riesgo.NivelRiesgo;

@RestController
@RequestMapping("/api/ia")
@RequiredArgsConstructor
public class IaController {

    private final ClientesClient clientes;
    private final AnalisisRiesgo analisis;
    private final RedactorMensajes redactor;

    @GetMapping("/estrategias/{clienteId}")
    public Estrategia estrategia(@PathVariable Long clienteId) {
        try {
            return analisis.evaluar(clientes.perfil(clienteId));
        } catch (FeignException.NotFound e) {   // ms-clientes respondió 404
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente " + clienteId + " no existe");
        }
    }

    @PostMapping("/mensajes")
    public Mensaje mensaje(@Valid @RequestBody MensajeInput in) {
        var nivel = in.nivel() != null ? in.nivel() : NivelRiesgo.MEDIO;
        return redactor.redactar(new DatosMensaje(in.clienteNombre(), in.concepto(), in.monto(), in.fechaVencimiento(), nivel));
    }
}