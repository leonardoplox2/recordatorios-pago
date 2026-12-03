package pe.recordatorios.seguimiento.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

// Una fila por cada cosa que pasó. Solo se inserta, nunca se modifica (auditoría)
@Entity
@Getter @Setter
@Table(indexes = {@Index(columnList = "fecha"), @Index(columnList = "clienteId")})
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Categoria categoria;

    @Column(nullable = false, length = 15)
    private String tipo;            // ENVIADO, FALLIDO, YA_PAGUE, PRORROGA, CONSULTA, TEXTO, VINCULACION

    private Long clienteId;
    private Long deudaId;
    private Long recordatorioId;    // solo en notificaciones
    private Long chatId;

    @Column(length = 500)
    private String detalle;         // error del envío o texto del cliente

    @Column(nullable = false)
    private LocalDateTime fecha;    // cuándo ocurrió

    @Column(nullable = false, updatable = false)
    private LocalDateTime registradoEn = LocalDateTime.now();   // cuándo llegó aquí
}