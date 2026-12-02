package pe.recordatorios.ia.riesgo;

import java.time.LocalTime;
import java.util.List;

public record Estrategia(
        Long clienteId, int puntaje, NivelRiesgo nivel, List<Integer> diasRelativos,
        String tono, LocalTime horaEnvio, List<String> explicacion) {
}