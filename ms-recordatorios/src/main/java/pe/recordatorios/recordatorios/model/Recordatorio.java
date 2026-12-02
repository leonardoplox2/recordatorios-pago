package pe.recordatorios.recordatorios.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
@Table(indexes = @Index(columnList = "estado, fechaProgramada"))   // la tarea busca por estado y hora
public class Recordatorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long deudaId;        // solo el id: la deuda vive en otra BD (ms-clientes)

    @Column(nullable = false)
    private Long clienteId;

    @Column(nullable = false)
    private LocalDateTime fechaProgramada;

    private Integer diaRelativo; // -3 = 3 días antes; null = aviso manual

    @Column(length = 10)
    private String nivelRiesgo;  // BAJO | MEDIO | ALTO (texto: este servicio no necesita el enum de ms-ia)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoRecordatorio estado;

    @Column(length = 300)
    private String error;

    private LocalDateTime enviadoEn;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();
}