package pe.recordatorios.clientes.dto;

import jakarta.validation.constraints.*;

// record = clase inmutable con constructor y getters automáticos: ideal para datos de entrada/salida
public record ClienteInput(
        @NotBlank @Size(max = 100) String nombres,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Pattern(regexp = "\\d{8}", message = "debe tener 8 dígitos") String dni,
        @Email String email,                 // opcional, pero si viene debe ser un email válido
        @Size(max = 20) String telefono,
        @Size(max = 200) String direccion) {
}