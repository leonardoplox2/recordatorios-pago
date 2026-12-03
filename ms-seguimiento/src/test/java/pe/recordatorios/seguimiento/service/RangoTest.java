package pe.recordatorios.seguimiento.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RangoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 2);

    @Test
    void sinFechas_sonLosUltimos30DiasIncluyendoHoy() {
        Rango r = Rango.de(null, null, HOY);

        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 11, 3));
        assertThat(r.hasta()).isEqualTo(HOY);
    }

    @Test
    void soloDesde_llegaHastaHoy() {
        Rango r = Rango.de(LocalDate.of(2026, 11, 20), null, HOY);

        assertThat(r.hasta()).isEqualTo(HOY);
    }

    @Test
    void soloHasta_cuenta30DiasHaciaAtras() {
        Rango r = Rango.de(null, LocalDate.of(2026, 11, 30), HOY);

        assertThat(r.desde()).isEqualTo(LocalDate.of(2026, 11, 1));
    }

    @Test
    void desdeDespuesDeHasta_es400() {
        assertThatThrownBy(() -> Rango.de(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1), HOY))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(e -> ((ResponseStatusException) e).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void finEsExclusivo_incluyeTodoElUltimoDia() {
        Rango r = Rango.de(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), HOY);

        assertThat(r.inicio()).isEqualTo(LocalDateTime.of(2026, 12, 1, 0, 0));
        assertThat(r.fin()).isEqualTo(LocalDateTime.of(2026, 12, 2, 0, 0));   // así entra el 01/12 a las 23:59
    }
}