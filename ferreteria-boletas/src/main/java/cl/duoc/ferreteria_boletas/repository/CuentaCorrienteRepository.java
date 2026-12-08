package cl.duoc.ferreteria_boletas.repository;

import cl.duoc.ferreteria_boletas.model.CuentaCorriente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface CuentaCorrienteRepository extends JpaRepository<CuentaCorriente, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CuentaCorriente> findForUpdateByCorreo(String correo);
}
