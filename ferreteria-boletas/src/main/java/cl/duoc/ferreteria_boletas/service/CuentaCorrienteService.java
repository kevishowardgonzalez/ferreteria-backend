package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.model.CuentaCorriente;
import cl.duoc.ferreteria_boletas.model.MovimientoCuenta;
import cl.duoc.ferreteria_boletas.model.MovimientoCuenta.Tipo;
import cl.duoc.ferreteria_boletas.repository.CuentaCorrienteRepository;
import cl.duoc.ferreteria_boletas.repository.MovimientoCuentaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;

@Service
public class CuentaCorrienteService {
    private final CuentaCorrienteRepository cuentas;
    private final MovimientoCuentaRepository movimientos;

    public CuentaCorrienteService(CuentaCorrienteRepository cuentas, MovimientoCuentaRepository movimientos) {
        this.cuentas = cuentas;
        this.movimientos = movimientos;
    }

    @Transactional
    public Resumen habilitar(String correo, boolean habilitada) {
        String titular = normalizar(correo);
        var cuenta = cuentas.findForUpdateByCorreo(titular).orElseGet(() -> new CuentaCorriente(titular));
        cuenta.habilitar(habilitada);
        cuentas.saveAndFlush(cuenta);
        return resumen(titular);
    }

    @Transactional(readOnly = true)
    public Resumen resumen(String correo) {
        String titular = normalizar(correo);
        var historial = movimientos.findByCorreoOrderByIdAsc(titular);
        return new Resumen(cuentas.findById(titular).map(CuentaCorriente::isHabilitada).orElse(false),
                Math.toIntExact(saldo(historial)), historial);
    }

    public void validarCargo(String correo, int importe) {
        var cuenta = bloquear(correo);
        if (!cuenta.isHabilitada()) throw conflicto("Cuenta corriente no habilitada");
        if (importe <= 0 || saldo(movimientos.findByCorreoOrderByIdAsc(correo)) + importe > Integer.MAX_VALUE) {
            throw conflicto("El cargo supera el saldo representable");
        }
    }

    public void cargar(String correo, Long boletaId, int importe) {
        bloquear(correo);
        if (saldo(movimientos.findByCorreoOrderByIdAsc(correo)) + importe > Integer.MAX_VALUE) {
            throw conflicto("El cargo supera el saldo representable");
        }
        movimientos.save(new MovimientoCuenta(correo, boletaId, Tipo.CARGO, importe, correo));
    }

    public void abonar(Long boletaId, int importe, java.util.UUID referencia, String responsable) {
        var cargo = movimientos.findByReferencia("CARGO:" + boletaId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cargo no encontrado"));
        bloquear(cargo.getCorreo());
        var repetido = movimientos.findByReferencia("ABONO:" + referencia);
        if (repetido.isPresent()) {
            var previo = repetido.get();
            if (previo.getBoletaId().equals(boletaId) && previo.getImporte() == importe) return;
            throw conflicto("Referencia de abono ya utilizada");
        }
        if (importe <= 0 || saldo(movimientos.findByBoletaId(boletaId)) < importe) {
            throw conflicto("El abono debe ser positivo y no superar el saldo de la venta");
        }
        var abono = new MovimientoCuenta(cargo.getCorreo(), boletaId, Tipo.ABONO, importe, responsable);
        abono.identificarAbono(referencia);
        movimientos.save(abono);
    }

    public void comprobarReversion(Long boletaId) {
        movimientos.findByReferencia("CARGO:" + boletaId).ifPresent(cargo -> {
            bloquear(cargo.getCorreo());
            if (movimientos.findByBoletaId(boletaId).stream().anyMatch(m -> m.getTipo() == Tipo.ABONO)) {
                throw conflicto("La venta tiene abonos y requiere una política de devolución");
            }
        });
    }

    public void revertir(Long boletaId, String responsable) {
        movimientos.findByReferencia("CARGO:" + boletaId).ifPresent(cargo -> {
            bloquear(cargo.getCorreo());
            if (movimientos.findByReferencia("REVERSA:" + boletaId).isEmpty()) {
                movimientos.save(new MovimientoCuenta(cargo.getCorreo(), boletaId, Tipo.REVERSA, cargo.getImporte(), responsable));
            }
        });
    }

    private CuentaCorriente bloquear(String correo) {
        return cuentas.findForUpdateByCorreo(correo).orElseThrow(() -> conflicto("Cuenta corriente no habilitada"));
    }

    private long saldo(List<MovimientoCuenta> historial) {
        return historial.stream().mapToLong(m -> m.getTipo() == Tipo.CARGO ? m.getImporte() : -m.getImporte()).sum();
    }

    private String normalizar(String correo) {
        return correo.strip().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    public record Resumen(boolean habilitada, int saldo, List<MovimientoCuenta> movimientos) {}
}
