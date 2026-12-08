package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.model.Boleta;
import cl.duoc.ferreteria_boletas.model.DetalleBoleta;
import cl.duoc.ferreteria_boletas.model.OperacionCompra;
import cl.duoc.ferreteria_boletas.model.OperacionCompra.Estado;
import cl.duoc.ferreteria_boletas.repository.BoletaRepository;
import cl.duoc.ferreteria_boletas.repository.OperacionCompraRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import cl.duoc.ferreteria_boletas.model.Entrega;
import cl.duoc.ferreteria_boletas.model.Pedido;
import cl.duoc.ferreteria_boletas.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class RegistroCompra {
    private final OperacionCompraRepository operaciones;
    private final BoletaRepository boletas;
    private final PedidoRepository pedidos;
    private final CuentaCorrienteService cuentas;
    private final EntityManager entidades;

    public RegistroCompra(OperacionCompraRepository operaciones, BoletaRepository boletas, EntityManager entidades, PedidoRepository pedidos, CuentaCorrienteService cuentas) {
        this.operaciones = operaciones;
        this.boletas = boletas;
        this.entidades = entidades;
        this.pedidos = pedidos;
        this.cuentas = cuentas;
    }

    @Transactional
    public void iniciar(UUID id, String correo, Entrega entrega, Pedido.Pago pago) {
        entidades.persist(new OperacionCompra(id, correo, entrega, pago));
        operaciones.flush();
    }

    @Transactional
    public void preparar(UUID id, String lineas, String correo, Pedido.Pago pago, List<Linea> detalle) {
        if (pago == Pedido.Pago.CUENTA_CORRIENTE) {
            int total = detalle.stream().mapToInt(l -> CalculoBoleta.subtotal(l.precio(), l.cantidad()))
                    .reduce(0, CalculoBoleta::sumar);
            cuentas.validarCargo(correo, total);
        }
        operaciones.preparar(id, Estado.INICIADA, Estado.PREPARADA, lineas);
    }

    @Transactional
    public void rechazar(UUID id, Estado anterior, String motivo) {
        operaciones.cerrar(id, anterior, Estado.RECHAZADA, motivo);
    }

    @Transactional
    public boolean confirmar(UUID id, String correo, List<Linea> lineas, Entrega entrega, Pedido.Pago pago) {
        if (operaciones.tomarConfirmacion(id, Estado.PREPARADA, Estado.CONFIRMADA) == 0) return false;
        var boleta = new Boleta();
        boleta.setUsuarioCorreo(correo);
        boleta.setUsuarioNombre(correo);
        int total = 0;
        for (var linea : lineas) {
            int subtotal = CalculoBoleta.subtotal(linea.precio(), linea.cantidad());
            boleta.getDetalles().add(new DetalleBoleta(null, boleta, linea.productoId(), linea.nombre(),
                    linea.cantidad(), linea.precio(), subtotal));
            total = CalculoBoleta.sumar(total, subtotal);
        }
        int neto = CalculoBoleta.neto(total);
        boleta.setNeto(neto);
        boleta.setIva(total - neto);
        boleta.setTotal(total);
        Long boletaId = boletas.saveAndFlush(boleta).getId();
        if (entrega != null) entidades.persist(new Pedido(id, boletaId, correo, entrega, pago));
        if (pago == Pedido.Pago.CUENTA_CORRIENTE) cuentas.cargar(correo, boletaId, total);
        operaciones.asociarBoleta(id, boletaId);
        return true;
    }

    @Transactional
    public void finalizarLimpieza(UUID id) {
        operaciones.cerrar(id, Estado.CONFIRMADA, Estado.LIMPIADA, null);
    }

    @Transactional
    public void solicitarAnulacion(Long id) {
        pedidos.findForUpdateByBoletaId(id).ifPresent(pedido -> {
            if (pedido.getEstado() == Pedido.Estado.ENTREGADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La devolución de pedidos entregados requiere una política");
            }
        });
        cuentas.comprobarReversion(id);
        boletas.cambiarEstado(id, "EMITIDA", "ANULACION_PENDIENTE");
    }

    @Transactional
    public void finalizarAnulacion(Long id, String responsable) {
        pedidos.findForUpdateByBoletaId(id).ifPresent(pedido -> pedido.avanzar(Pedido.Estado.CANCELADO));
        cuentas.revertir(id, responsable);
        boletas.cambiarEstado(id, "ANULACION_PENDIENTE", "ANULADA");
    }

    @Transactional
    public void abonar(Long id, int importe, UUID referencia, String responsable) {
        if (pedidos.findForUpdateByBoletaId(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado");
        }
        if (!"EMITIDA".equals(boletas.findById(id).orElseThrow().getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La venta no admite abonos");
        }
        cuentas.abonar(id, importe, referencia, responsable);
    }

    public record Linea(Long id, Long version, Long productoId, Integer cantidad, String nombre, Integer precio) {}
}
