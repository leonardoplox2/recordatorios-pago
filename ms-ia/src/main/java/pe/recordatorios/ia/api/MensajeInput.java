package pe.recordatorios.ia.api;

import jakarta.validation.constraints.*;
import pe.recordatorios.ia.riesgo.NivelRiesgo;
import java.math.BigDecimal;
import java.time.LocalDate;

public record MensajeInput(
        @NotBlank @Size(max = 200) String clienteNombre,
        @NotBlank @Size(max = 150) String concepto,
        @NotNull @Positive BigDecimal monto,
        @NotNull LocalDate fechaVencimiento,
        NivelRiesgo nivel) {   // opcional → MEDIO
}