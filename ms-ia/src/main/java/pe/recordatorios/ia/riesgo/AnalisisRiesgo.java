package pe.recordatorios.ia.riesgo;

import org.springframework.stereotype.Component;
import pe.recordatorios.ia.cliente.PerfilPago;

import java.util.ArrayList;

// Modelo de puntuación explicable: cada punto tiene una razón que se muestra al usuario
@Component
public class AnalisisRiesgo {

    static final int PUNTAJE_CLIENTE_NUEVO = 30;

    public Estrategia evaluar(PerfilPago p) {
        var explicacion = new ArrayList<String>();
        double puntaje;

        if (p.totalDeudas() == 0) {
            puntaje = PUNTAJE_CLIENTE_NUEVO;
            explicacion.add("Cliente sin historial (+30)");
        } else {
            int pagadas = p.pagadasATiempo() + p.pagadasTarde();
            double tasaTarde = pagadas == 0 ? 0 : (double) p.pagadasTarde() / pagadas;
            double porTarde = 40 * tasaTarde;
            int porVencidas = 10 * Math.min(p.vencidas(), 3);
            int porIncumplidas = 15 * Math.min(p.incumplidas(), 2);
            double porRetraso = 15 * Math.min(p.diasPromedioRetraso(), 30) / 30.0;
            puntaje = porTarde + porVencidas + porIncumplidas + porRetraso;

            if (p.pagadasTarde() > 0)
                explicacion.add("%d de %d pagos fueron tardíos (+%.0f)".formatted(p.pagadasTarde(), pagadas, porTarde));
            else
                explicacion.add("Sin pagos tardíos");
            if (porVencidas > 0) explicacion.add("%d deuda(s) vencida(s) (+%d)".formatted(p.vencidas(), porVencidas));
            if (porIncumplidas > 0) explicacion.add("%d deuda(s) incumplida(s) (+%d)".formatted(p.incumplidas(), porIncumplidas));
            if (porRetraso > 0) explicacion.add("Retraso promedio de %d días (+%.0f)".formatted(p.diasPromedioRetraso(), porRetraso));
        }

        int final_ = (int) Math.round(Math.min(puntaje, 100));
        var nivel = NivelRiesgo.segun(final_);
        return new Estrategia(p.clienteId(), final_, nivel, nivel.diasRelativos, nivel.tono, nivel.horaEnvio, explicacion);
    }
}