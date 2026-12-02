package pe.recordatorios.ia.cliente;

import java.math.BigDecimal;

// Cada microservicio tiene su propia copia: no compartimos clases entre servicios (bajo acoplamiento)
public record PerfilPago(
        Long clienteId, int totalDeudas, int pagadasATiempo, int pagadasTarde,
        int vencidas, int incumplidas, int diasPromedioRetraso, BigDecimal montoPendiente) {
}