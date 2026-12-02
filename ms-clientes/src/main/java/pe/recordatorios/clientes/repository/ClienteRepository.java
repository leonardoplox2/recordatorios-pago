package pe.recordatorios.clientes.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.recordatorios.clientes.model.Cliente;

import java.util.Optional;

// JpaRepository ya trae: save, findById, findAll, deleteById, count...
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByDni(String dni);   // Spring arma el SQL a partir del nombre del método

    Optional<Cliente> findByCodigoVinculacion(String codigo);

    // Filtros opcionales: si un parámetro es null, ese filtro se ignora.
    // cast(:q as string): si q es null, PostgreSQL no sabe su tipo y falla con "lower(bytea)"
    @Query("""
        select c from Cliente c
        where (:dni is null or c.dni = :dni)
          and (:telegramChatId is null or c.telegramChatId = :telegramChatId)
          and (:q is null or lower(concat(c.nombres, ' ', c.apellidos, ' ', c.dni))
                              like lower(concat('%', cast(:q as string), '%')))
        """)
    Page<Cliente> buscar(String q, String dni, Long telegramChatId, Pageable pageable);
}