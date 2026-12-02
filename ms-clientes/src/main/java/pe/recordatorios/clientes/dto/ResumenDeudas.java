package pe.recordatorios.clientes.dto;

import java.math.BigDecimal;

public record ResumenDeudas(
        long pendientes, long vencidas, long pagoReportado, long pagadas, long incumplidas,
        BigDecimal montoPorCobrar, BigDecimal montoCobrado) {
}