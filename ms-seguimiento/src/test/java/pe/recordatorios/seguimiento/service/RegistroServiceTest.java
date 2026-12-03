package pe.recordatorios.seguimiento.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.recordatorios.seguimiento.evento.NotificacionResultado;
import pe.recordatorios.seguimiento.evento.RespuestaRecibida;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;
import pe.recordatorios.seguimiento.repository.EventoRepository;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class RegistroServiceTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 2, 9, 0);

    @Mock
    EventoRepository repo;

    @InjectMocks
    RegistroService service;

    @BeforeEach
    void saveDevuelveLoQueRecibe() {
        lenient().when(repo.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void notificacionExitosa_seGuardaComoEnviado() {
        var n = new NotificacionResultado(10L, 1L, 6L, 999L, true, null, FECHA);

        Evento e = service.registrarNotificacion(n);

        assertThat(e.getCategoria()).isEqualTo(Categoria.NOTIFICACION);
        assertThat(e.getTipo()).isEqualTo("ENVIADO");
        assertThat(e.getRecordatorioId()).isEqualTo(10L);
        assertThat(e.getFecha()).isEqualTo(FECHA);
        assertThat(e.getDetalle()).isNull();
    }

    @Test
    void notificacionFallida_guardaElErrorEnDetalle() {
        var n = new NotificacionResultado(11L, 1L, 6L, null, false, "Cliente sin Telegram vinculado", FECHA);

        Evento e = service.registrarNotificacion(n);

        assertThat(e.getTipo()).isEqualTo("FALLIDO");
        assertThat(e.getDetalle()).isEqualTo("Cliente sin Telegram vinculado");
    }

    @Test
    void respuesta_guardaTipoYTexto() {
        var r = new RespuestaRecibida(1L, null, 999L, "TEXTO", "¿Puedo pagar el lunes?", FECHA);

        Evento e = service.registrarRespuesta(r);

        assertThat(e.getCategoria()).isEqualTo(Categoria.RESPUESTA);
        assertThat(e.getTipo()).isEqualTo("TEXTO");
        assertThat(e.getDetalle()).isEqualTo("¿Puedo pagar el lunes?");
        assertThat(e.getChatId()).isEqualTo(999L);
    }

    @Test
    void textoLargo_seRecortaA500Caracteres() {
        var r = new RespuestaRecibida(1L, null, 999L, "TEXTO", "a".repeat(800), FECHA);

        Evento e = service.registrarRespuesta(r);

        assertThat(e.getDetalle()).hasSize(500);
    }

    @Test
    void respuestaSinTipo_seGuardaComoDesconocido() {
        var r = new RespuestaRecibida(1L, null, 999L, null, "hola", FECHA);

        Evento e = service.registrarRespuesta(r);

        assertThat(e.getTipo()).isEqualTo("DESCONOCIDO");   // la columna no admite null
    }

    @Test
    void tipoLargo_seRecortaA15Caracteres() {
        var r = new RespuestaRecibida(1L, null, 999L, "RECLAMO_FORMAL_X", null, FECHA);

        Evento e = service.registrarRespuesta(r);

        assertThat(e.getTipo()).isEqualTo("RECLAMO_FORMAL_");   // largo de la columna: 15
    }

    @Test
    void eventoSinFecha_usaLaHoraDeLlegada() {
        var r = new RespuestaRecibida(1L, 6L, 999L, "YA_PAGUE", null, null);

        Evento e = service.registrarRespuesta(r);

        assertThat(e.getFecha()).isNotNull();
    }
}