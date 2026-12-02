package pe.recordatorios.clientes.evento;


import pe.recordatorios.clientes.model.EstadoDeuda;
import java.time.LocalDate;

public record DeudaEvento(Long deudaId, Long clienteId, LocalDate fechaVencimiento, EstadoDeuda estado) {
}