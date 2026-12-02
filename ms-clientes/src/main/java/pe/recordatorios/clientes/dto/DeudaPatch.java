package pe.recordatorios.clientes.dto;

import jakarta.validation.constraints.*;
import pe.recordatorios.clientes.model.EstadoDeuda;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DeudaPatch(
        @Size(min = 1, max = 150) String concepto,
        @Positive @Digits(integer = 10, fraction = 2) BigDecimal monto,
        LocalDate fechaVencimiento,   // cambiarla = prórroga
        EstadoDeuda estado) {         // el admin solo puede enviar PAGADA o PENDIENTE
}