package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.model.Pedido;
import cl.duoc.ferreteria_boletas.model.Pedido.Estado;
import cl.duoc.ferreteria_boletas.model.Entrega.Modalidad;
import cl.duoc.ferreteria_boletas.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PedidosService {
    private final PedidoRepository pedidos;
    private final BoletaService boletas;

    public PedidosService(PedidoRepository pedidos, BoletaService boletas) {
        this.pedidos = pedidos;
        this.boletas = boletas;
    }

    @Transactional
    public Pedido avanzar(Long boletaId, Estado siguiente) {
        var pedido = pedidos.findForUpdateByBoletaId(boletaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
        if (!"EMITIDA".equals(boletas.buscar(boletaId).getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La venta está anulada o pendiente de anulación");
        }
        if (pedido.getEstado() == siguiente) return pedido;
        if (siguiente == null || siguiente != siguientePermitido(pedido)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transición logística no permitida");
        }
        pedido.avanzar(siguiente);
        return pedido;
    }

    static Estado siguientePermitido(Pedido pedido) {
        return switch (pedido.getEstado()) {
            case CONFIRMADO -> Estado.EN_PREPARACION;
            case EN_PREPARACION -> pedido.getEntrega().modalidad() == Modalidad.RETIRO_EN_TIENDA
                    ? Estado.LISTO_PARA_RETIRO : Estado.EN_DESPACHO;
            case LISTO_PARA_RETIRO, EN_DESPACHO -> Estado.ENTREGADO;
            case ENTREGADO, CANCELADO -> null;
        };
    }
}
