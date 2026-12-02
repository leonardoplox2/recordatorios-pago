package pe.recordatorios.ia.mensaje;

import pe.recordatorios.ia.riesgo.NivelRiesgo;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DatosMensaje(String clienteNombre, String concepto, BigDecimal monto,
                           LocalDate fechaVencimiento, NivelRiesgo nivel) {
}