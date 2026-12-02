package pe.recordatorios.clientes.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VinculacionInput(
        @NotNull @Pattern(regexp = "[A-Z0-9]{8}", message = "código inválido") String codigo,
        @NotNull Long chatId) {
}
