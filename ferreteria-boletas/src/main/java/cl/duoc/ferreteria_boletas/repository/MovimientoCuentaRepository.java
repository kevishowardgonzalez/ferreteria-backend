package cl.duoc.ferreteria_boletas.repository;

import cl.duoc.ferreteria_boletas.model.MovimientoCuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MovimientoCuentaRepository extends JpaRepository<MovimientoCuenta, Long> {
    List<MovimientoCuenta> findByCorreoOrderByIdAsc(String correo);
    List<MovimientoCuenta> findByBoletaId(Long boletaId);
    Optional<MovimientoCuenta> findByReferencia(String referencia);
}
