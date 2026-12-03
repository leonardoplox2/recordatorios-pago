package pe.recordatorios.seguimiento.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record Resumen(LocalDate desde, LocalDate hasta,
                      long enviados, long fallidos, double tasaExito,
                      Map<String, Long> respuestas,      // solo los tipos que aparecieron
                      List<Dia> porDia) {                // ordenado por fecha, sin días vacíos

    public record Dia(LocalDate fecha, long enviados, long fallidos, long respuestas) {}
}