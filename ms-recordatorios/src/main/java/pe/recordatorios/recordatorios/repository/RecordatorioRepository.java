package pe.recordatorios.recordatorios.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.recordatorios.recordatorios.model.EstadoRecordatorio;
import pe.recordatorios.recordatorios.model.Recordatorio;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RecordatorioRepository extends JpaRepository<Recordatorio, Long> {

    // Avisos cuya hora ya llegó (los toma la tarea de cada 60 s)
    List<Recordatorio> findByEstadoAndFechaProgramadaLessThanEqual(EstadoRecordatorio estado, LocalDateTime hasta);

    // Pendientes de una deuda (para cancelarlos o reprogramarlos)
    List<Recordatorio> findByDeudaIdAndEstadoIn(Long deudaId, Collection<EstadoRecordatorio> estados);

    // Borra los automáticos pendientes antes de reprogramar (los manuales, diaRelativo null, se respetan)
    @Modifying
    @Query("delete from Recordatorio r where r.deudaId = :deudaId and r.diaRelativo is not null and r.estado in :estados")
    void borrarAutomaticos(Long deudaId, Collection<EstadoRecordatorio> estados);

    // Filtros opcionales del listado: si el parámetro es null, no filtra
    @Query("""
            select r from Recordatorio r
            where (:estado is null or r.estado = :estado)
              and (:clienteId is null or r.clienteId = :clienteId)
              and (:deudaId is null or r.deudaId = :deudaId)""")
    Page<Recordatorio> buscar(EstadoRecordatorio estado, Long clienteId, Long deudaId, Pageable pageable);
}