package pe.recordatorios.seguimiento.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.recordatorios.seguimiento.model.Categoria;
import pe.recordatorios.seguimiento.model.Evento;

import java.time.LocalDateTime;
import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    // Historial con filtros opcionales; el rango de fechas siempre llega (el servicio pone los valores por defecto)
    @Query("""
            select e from Evento e
            where (:categoria is null or e.categoria = :categoria)
              and (cast(:tipo as string) is null or e.tipo = cast(:tipo as string))
              and (:clienteId is null or e.clienteId = :clienteId)
              and (:deudaId is null or e.deudaId = :deudaId)
              and e.fecha >= :desde and e.fecha < :hasta""")
    Page<Evento> buscar(Categoria categoria, String tipo, Long clienteId, Long deudaId,
                        LocalDateTime desde, LocalDateTime hasta, Pageable pageable);

    // Para el resumen del dashboard
    List<Evento> findByFechaGreaterThanEqualAndFechaLessThan(LocalDateTime desde, LocalDateTime hasta);
}