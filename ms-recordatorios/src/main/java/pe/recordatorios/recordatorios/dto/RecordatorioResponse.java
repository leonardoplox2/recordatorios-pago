package pe.recordatorios.recordatorios.dto;

import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.model.Recordatorio;
import java.time.LocalDateTime;

public record RecordatorioResponse(
        Long id, Long deudaId, Long clienteId, LocalDateTime fechaProgramada, Integer diaRelativo,
        String nivelRiesgo, EstadoRecordatorio estado, String error,
        LocalDateTime enviadoEn, LocalDateTime creadoEn) {

    public static RecordatorioResponse de(Recordatorio r) {
        return new RecordatorioResponse(r.getId(), r.getDeudaId(), r.getClienteId(), r.getFechaProgramada(),
                r.getDiaRelativo(), r.getNivelRiesgo(), r.getEstado(), r.getError(),
                r.getEnviadoEn(), r.getCreadoEn());
    }
}