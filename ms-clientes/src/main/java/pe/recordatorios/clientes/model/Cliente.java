package pe.recordatorios.clientes.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity                      // esta clase es una tabla
@Table(name = "clientes")
@Getter @Setter              // Lombok genera getNombres(), setNombres(), etc.
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id autoincremental de PostgreSQL
    private Long id;

    @Column(nullable = false)
    private String nombres;

    @Column(nullable = false)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 8)  // la BD impide DNIs repetidos
    private String dni;

    private String email;
    private String telefono;
    private String direccion;

    @Column(unique = true)       // un chat de Telegram = un solo cliente
    private Long telegramChatId;

    @Column(unique = true, length = 8)
    private String codigoVinculacion;      // null = no hay código pendiente

    private LocalDateTime codigoExpira;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    // Un cliente tiene muchas deudas. "mappedBy" = la columna FK vive en la tabla deudas
    @OneToMany(mappedBy = "cliente")
    private List<Deuda> deudas = new ArrayList<>();
}