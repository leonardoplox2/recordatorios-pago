package pe.recordatorios.recordatorios.evento;

import java.time.LocalDate;

public record DeudaEvento(Long deudaId, Long clienteId, LocalDate fechaVencimiento, String estado) {
}