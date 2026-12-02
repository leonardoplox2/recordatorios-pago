package pe.recordatorios.clientes.dto;

import jakarta.validation.constraints.*;

// Igual que ClienteInput pero sin @NotBlank: solo se cambia lo que se envía
public record ClientePatch(
        @Size(min = 1, max = 100) String nombres,
        @Size(min = 1, max = 100) String apellidos,
        @Pattern(regexp = "\\d{8}", message = "debe tener 8 dígitos") String dni,
        @Email String email,
        @Size(max = 20) String telefono,
        @Size(max = 200) String direccion,
        Long telegramChatId) {               // así vincula ms-telegram (ver contrato)
}