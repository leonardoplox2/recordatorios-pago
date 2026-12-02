package pe.recordatorios.ia.riesgo;

import java.time.LocalTime;
import java.util.List;

// Cada nivel define su estrategia: cuántos avisos, cuándo, con qué tono y a qué hora
public enum NivelRiesgo {
    BAJO(List.of(-3, 0, 3), "AMABLE", LocalTime.of(10, 0)),
    MEDIO(List.of(-5, -2, 0, 2, 5), "CORDIAL", LocalTime.of(9, 0)),
    ALTO(List.of(-7, -3, -1, 0, 1, 3, 7), "FIRME", LocalTime.of(8, 30));   // más temprano: mayor atención

    public final List<Integer> diasRelativos;   // negativo = días antes del vencimiento
    public final String tono;
    public final LocalTime horaEnvio;

    NivelRiesgo(List<Integer> diasRelativos, String tono, LocalTime horaEnvio) {
        this.diasRelativos = diasRelativos;
        this.tono = tono;
        this.horaEnvio = horaEnvio;
    }

    public static NivelRiesgo segun(int puntaje) {
        if (puntaje < 35) return BAJO;
        if (puntaje < 65) return MEDIO;
        return ALTO;
    }
}