package pe.recordatorios.recordatorios.dto;

import jakarta.validation.constraints.FutureOrPresent;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import java.time.LocalDateTime;

// Reprogramar y/o cancelar; los campos null no se tocan
public record RecordatorioPatch(@FutureOrPresent LocalDateTime fechaProgramada, EstadoRecordatorio estado) {
}