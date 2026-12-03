package pe.recordatorios.seguimiento.service;

import pe.recordatorios.seguimiento.dto.Resumen;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

// Función pura: recibe eventos y devuelve números. Sin BD → fácil de probar
public final class ResumenCalculador {

    private ResumenCalculador() {}

    public static Resumen calcular(LocalDate desde, LocalDate hasta, List<Evento> eventos) {
        long enviados = contar(eventos, "ENVIADO");
        long fallidos = contar(eventos, "FALLIDO");
        long total = enviados + fallidos;
        // ×1000, redondeo y ÷10 = porcentaje con 1 decimal (2 de 3 → 66.7). Sin envíos → 0 (no dividir entre 0)
        double tasa = total == 0 ? 0 : Math.round(enviados * 1000.0 / total) / 10.0;

        // TreeMap = ordenado por clave, así la respuesta siempre sale en el mismo orden
        Map<String, Long> respuestas = eventos.stream()
                .filter(e -> e.getCategoria() == Categoria.RESPUESTA)
                .collect(Collectors.groupingBy(Evento::getTipo, TreeMap::new, Collectors.counting()));

        // Agrupa por día (solo los días que tienen eventos) y cuenta cada cosa
        List<Resumen.Dia> porDia = eventos.stream()
                .collect(Collectors.groupingBy(e -> e.getFecha().toLocalDate(), TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(dia -> new Resumen.Dia(dia.getKey(),
                        contar(dia.getValue(), "ENVIADO"),
                        contar(dia.getValue(), "FALLIDO"),
                        dia.getValue().stream().filter(e -> e.getCategoria() == Categoria.RESPUESTA).count()))
                .toList();

        return new Resumen(desde, hasta, enviados, fallidos, tasa, respuestas, porDia);
    }

    private static long contar(List<Evento> eventos, String tipo) {
        return eventos.stream()
                .filter(e -> e.getCategoria() == Categoria.NOTIFICACION && tipo.equals(e.getTipo()))
                .count();
    }
}