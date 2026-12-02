package pe.recordatorios.clientes.dto;

import pe.recordatorios.clientes.model.Deuda;
import pe.recordatorios.clientes.model.EstadoDeuda;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;

public record PerfilPago(
        Long clienteId, int totalDeudas, int pagadasATiempo, int pagadasTarde,
        int vencidas, int incumplidas, int diasPromedioRetraso, BigDecimal montoPendiente) {

    public static PerfilPago de(Long clienteId, List<Deuda> deudas) {
        var pagadas = deudas.stream().filter(d -> d.getEstado() == EstadoDeuda.PAGADA).toList();
        // días de atraso de cada deuda pagada tarde (fechaPago después del vencimiento)
        var atrasos = pagadas.stream()
                .mapToLong(d -> ChronoUnit.DAYS.between(d.getFechaVencimiento(), d.getFechaPago()))
                .filter(dias -> dias > 0)
                .toArray();

        return new PerfilPago(
                clienteId,
                deudas.size(),
                pagadas.size() - atrasos.length,
                atrasos.length,
                contar(deudas, EstadoDeuda.VENCIDA),
                contar(deudas, EstadoDeuda.INCUMPLIDA),
                (int) java.util.Arrays.stream(atrasos).average().orElse(0),
                deudas.stream().filter(d -> d.getEstado() != EstadoDeuda.PAGADA)
                        .map(Deuda::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static int contar(List<Deuda> deudas, EstadoDeuda estado) {
        return (int) deudas.stream().filter(d -> d.getEstado() == estado).count();
    }
}