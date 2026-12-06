package cl.duoc.ferreteria_boletas.repository;

import cl.duoc.ferreteria_boletas.model.OperacionCompra;
import cl.duoc.ferreteria_boletas.model.OperacionCompra.Estado;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
import java.util.UUID;

public interface OperacionCompraRepository extends JpaRepository<OperacionCompra, UUID> {
    Optional<OperacionCompra> findByBoletaId(Long boletaId);

    @Modifying
    @Query("update OperacionCompra o set o.estado = :siguiente, o.lineas = :lineas where o.id = :id and o.estado = :actual")
    int preparar(UUID id, Estado actual, Estado siguiente, String lineas);

    @Modifying
    @Query("""
        update OperacionCompra o set o.estado = :siguiente, o.correoEnCurso = null, o.rechazo = :motivo
        where o.id = :id and o.estado = :actual
        """)
    int cerrar(UUID id, Estado actual, Estado siguiente, String motivo);

    @Modifying
    @Query("update OperacionCompra o set o.estado = :siguiente where o.id = :id and o.estado = :actual")
    int tomarConfirmacion(UUID id, Estado actual, Estado siguiente);

    @Modifying
    @Query("update OperacionCompra o set o.boletaId = :boletaId where o.id = :id")
    void asociarBoleta(UUID id, Long boletaId);
}
