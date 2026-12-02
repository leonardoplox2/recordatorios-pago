package pe.recordatorios.recordatorios.ia;

import java.time.LocalTime;
import java.util.List;

public record Estrategia(String nivel, List<Integer> diasRelativos, LocalTime horaEnvio) {

    // Si ms-ia no responde, el flujo sigue con la estrategia MEDIO (contrato)
    public static Estrategia porDefecto() {
        return new Estrategia("MEDIO", List.of(-5, -2, 0, 2, 5), LocalTime.of(9, 0));
    }
}