package cl.duoc.ferreteria_carrito.repository;

import cl.duoc.ferreteria_carrito.model.CarritoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CarritoRepository extends JpaRepository<CarritoItem, Long> {
    List<CarritoItem> findByUsuarioCorreoIgnoreCase(String usuarioCorreo);

    Optional<CarritoItem> findByUsuarioCorreoIgnoreCaseAndProductoId(String usuarioCorreo, Long productoId);

    void deleteByUsuarioCorreoIgnoreCase(String usuarioCorreo);

    @Modifying
    @Query("delete from CarritoItem c where lower(c.usuarioCorreo) = lower(:correo) and c.id = :id and c.version = :version")
    void eliminarSiCoincide(String correo, Long id, Long version);
}
