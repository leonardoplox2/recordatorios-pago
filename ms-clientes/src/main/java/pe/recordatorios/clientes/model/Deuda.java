package pe.recordatorios.clientes.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "deudas")
@Getter @Setter
public class Deuda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Muchas deudas pertenecen a un cliente → columna cliente_id (FK)
    // LAZY = no carga el cliente hasta que lo uses (más rápido)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(nullable = false)
    private String concepto;

    // BigDecimal para dinero: double tiene errores de redondeo (0.1 + 0.2 ≠ 0.3)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Enumerated(EnumType.STRING)   // guarda "PENDIENTE" y no 0 → legible y seguro si reordenas el enum
    @Column(nullable = false, length = 20)
    private EstadoDeuda estado = EstadoDeuda.PENDIENTE;

    private LocalDate fechaPago;

    // Voucher que el cliente envió por Telegram: solo el file_id (la imagen queda en Telegram)
    @Column(length = 200)
    private String comprobanteId;

    private LocalDateTime comprobanteEn;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();
}