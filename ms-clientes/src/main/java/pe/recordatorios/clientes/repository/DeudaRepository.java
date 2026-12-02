package pe.recordatorios.clientes.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.recordatorios.clientes.model.Deuda;
import pe.recordatorios.clientes.model.EstadoDeuda;

import java.time.LocalDate;
import java.util.List;

public interface DeudaRepository extends JpaRepository<Deuda, Long> {

    // Deudas de un cliente, la más próxima a vencer primero
    List<Deuda> findByClienteIdOrderByFechaVencimientoAsc(Long clienteId);

    // Para no borrar un cliente que aún debe
    boolean existsByClienteIdAndEstadoNot(Long clienteId, EstadoDeuda estado);

    // Para la tarea diaria que marca VENCIDA / INCUMPLIDA
    List<Deuda> findByEstadoAndFechaVencimientoBefore(EstadoDeuda estado, LocalDate fecha);

    @Query("""
        select d from Deuda d
        where (:estado is null or d.estado = :estado)
          and (:clienteId is null or d.cliente.id = :clienteId)
        """)
    Page<Deuda> buscar(EstadoDeuda estado, Long clienteId, Pageable pageable);

    // Para el dashboard: cuántas deudas y cuánto dinero hay en cada estado
    @Query("select d.estado, count(d), coalesce(sum(d.monto), 0) from Deuda d group by d.estado")
    List<Object[]> totalesPorEstado();
}