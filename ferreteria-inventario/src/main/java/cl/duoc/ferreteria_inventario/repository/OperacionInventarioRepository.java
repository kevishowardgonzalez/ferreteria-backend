package cl.duoc.ferreteria_inventario.repository;

import cl.duoc.ferreteria_inventario.model.OperacionInventario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
import java.util.UUID;

public interface OperacionInventarioRepository extends JpaRepository<OperacionInventario, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OperacionInventario o where o.id = :id")
    Optional<OperacionInventario> bloquear(UUID id);

}
