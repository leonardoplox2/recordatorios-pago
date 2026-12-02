package pe.recordatorios.clientes.dto;

import java.time.LocalDateTime;

public record CodigoVinculacion(String codigo, LocalDateTime expiraEn) {
}
