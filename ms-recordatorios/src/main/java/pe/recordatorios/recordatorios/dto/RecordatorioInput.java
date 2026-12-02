package pe.recordatorios.recordatorios.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

// Aviso manual: sin fecha = enviar ahora
public record RecordatorioInput(@NotNull Long deudaId, @FutureOrPresent LocalDateTime fechaProgramada) {
}