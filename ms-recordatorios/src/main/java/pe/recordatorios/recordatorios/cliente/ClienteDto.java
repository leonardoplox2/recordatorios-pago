package pe.recordatorios.recordatorios.cliente;

public record ClienteDto(Long id, String nombres, String apellidos, Long telegramChatId) {
}