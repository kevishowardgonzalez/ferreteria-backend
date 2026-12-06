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
import java.util.UUID;

@Service
public class RegistroCompra {
    private final OperacionCompraRepository operaciones;
    private final BoletaRepository boletas;
    private final EntityManager entidades;

    public RegistroCompra(OperacionCompraRepository operaciones, BoletaRepository boletas, EntityManager entidades) {
        this.operaciones = operaciones;
        this.boletas = boletas;
        this.entidades = entidades;
    }

    @Transactional
    public void iniciar(UUID id, String correo) {
        entidades.persist(new OperacionCompra(id, correo));
        operaciones.flush();
    }

    @Transactional
    public void preparar(UUID id, String lineas) {
        operaciones.preparar(id, Estado.INICIADA, Estado.PREPARADA, lineas);
    }

    @Transactional
    public void rechazar(UUID id, Estado anterior, String motivo) {
        operaciones.cerrar(id, anterior, Estado.RECHAZADA, motivo);
    }

    @Transactional
    public boolean confirmar(UUID id, String correo, List<Linea> lineas) {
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
        operaciones.asociarBoleta(id, boletas.saveAndFlush(boleta).getId());
        return true;
    }

    @Transactional
    public void finalizarLimpieza(UUID id) {
        operaciones.cerrar(id, Estado.CONFIRMADA, Estado.LIMPIADA, null);
    }

    @Transactional
    public void solicitarAnulacion(Long id) {
        boletas.cambiarEstado(id, "EMITIDA", "ANULACION_PENDIENTE");
    }

    @Transactional
    public void finalizarAnulacion(Long id) {
        boletas.cambiarEstado(id, "ANULACION_PENDIENTE", "ANULADA");
    }

    public record Linea(Long id, Long version, Long productoId, Integer cantidad, String nombre, Integer precio) {}
}
