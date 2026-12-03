package pe.recordatorios.seguimiento.service;

import org.junit.jupiter.api.Test;
import pe.recordatorios.seguimiento.dto.Resumen;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ResumenCalculadorTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 3);

    // Ayudante para crear eventos de prueba
    private static Evento evento(Categoria categoria, String tipo, String fechaHora) {
        var e = new Evento();
        e.setCategoria(categoria);
        e.setTipo(tipo);
        e.setFecha(LocalDateTime.parse(fechaHora));
        return e;
    }

    @Test
    void sinEventos_todoEnCeroYListasVacias() {
        Resumen r = ResumenCalculador.calcular(DESDE, HASTA, List.of());

        assertThat(r.enviados()).isZero();
        assertThat(r.fallidos()).isZero();
        assertThat(r.tasaExito()).isZero();          // sin envíos no se divide entre 0
        assertThat(r.respuestas()).isEmpty();
        assertThat(r.porDia()).isEmpty();
    }

    @Test
    void cuentaEnviadosYFallidos_yCalculaTasaConUnDecimal() {
        var eventos = List.of(
                evento(Categoria.NOTIFICACION, "ENVIADO", "2026-12-01T09:00:00"),
                evento(Categoria.NOTIFICACION, "ENVIADO", "2026-12-01T10:00:00"),
                evento(Categoria.NOTIFICACION, "FALLIDO", "2026-12-02T09:00:00"));

        Resumen r = ResumenCalculador.calcular(DESDE, HASTA, eventos);

        assertThat(r.enviados()).isEqualTo(2);
        assertThat(r.fallidos()).isEqualTo(1);
        assertThat(r.tasaExito()).isEqualTo(66.7);   // 2 de 3
    }

    @Test
    void agrupaLasRespuestasPorTipo() {
        var eventos = List.of(
                evento(Categoria.RESPUESTA, "YA_PAGUE", "2026-12-01T09:00:00"),
                evento(Categoria.RESPUESTA, "YA_PAGUE", "2026-12-02T09:00:00"),
                evento(Categoria.RESPUESTA, "CONSULTA", "2026-12-02T10:00:00"));

        Resumen r = ResumenCalculador.calcular(DESDE, HASTA, eventos);

        assertThat(r.respuestas()).isEqualTo(Map.of("YA_PAGUE", 2L, "CONSULTA", 1L));
    }

    @Test
    void porDia_ordenadoPorFecha_yOmiteDiasSinActividad() {
        var eventos = List.of(
                evento(Categoria.RESPUESTA, "TEXTO", "2026-12-03T08:00:00"),
                evento(Categoria.NOTIFICACION, "ENVIADO", "2026-12-01T09:00:00"),
                evento(Categoria.NOTIFICACION, "FALLIDO", "2026-12-01T11:00:00"));

        Resumen r = ResumenCalculador.calcular(DESDE, HASTA, eventos);

        assertThat(r.porDia()).containsExactly(
                new Resumen.Dia(LocalDate.of(2026, 12, 1), 1, 1, 0),
                new Resumen.Dia(LocalDate.of(2026, 12, 3), 0, 0, 1));   // el 2 no aparece
    }
}