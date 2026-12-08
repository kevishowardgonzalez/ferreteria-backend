package cl.duoc.ferreteria_boletas.repository;

import cl.duoc.ferreteria_boletas.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {
    List<Pedido> findByCorreoIgnoreCaseOrderByBoletaIdDesc(String correo);
    List<Pedido> findAllByOrderByBoletaIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Pedido> findForUpdateByBoletaId(Long boletaId);
}
