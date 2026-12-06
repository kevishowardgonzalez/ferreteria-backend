package cl.duoc.ferreteria_boletas.repository;

import cl.duoc.ferreteria_boletas.model.Boleta;
import org.springframework.data.jpa.repository.*;

import java.util.List;
import java.util.Optional;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {
    @Override
    @EntityGraph(attributePaths = "detalles")
    List<Boleta> findAll();

    @Override
    @EntityGraph(attributePaths = "detalles")
    Optional<Boleta> findById(Long id);

    @EntityGraph(attributePaths = "detalles")
    List<Boleta> findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(String usuarioCorreo);

    @Modifying
    @Query("update Boleta b set b.estado = :siguiente where b.id = :id and b.estado = :actual")
    void cambiarEstado(Long id, String actual, String siguiente);
}
