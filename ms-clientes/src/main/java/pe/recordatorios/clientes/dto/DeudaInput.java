package pe.recordatorios.clientes.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DeudaInput(
        @NotBlank @Size(max = 150) String concepto,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal monto,   // máx. 2 decimales
        @NotNull LocalDate fechaVencimiento) {
}