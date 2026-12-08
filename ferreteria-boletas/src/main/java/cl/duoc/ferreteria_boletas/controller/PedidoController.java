package cl.duoc.ferreteria_boletas.controller;

import cl.duoc.ferreteria_boletas.model.Pedido;
import cl.duoc.ferreteria_boletas.repository.PedidoRepository;
import cl.duoc.ferreteria_boletas.service.PedidosService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {
    private final PedidoRepository pedidos;
    private final PedidosService servicio;
    private final cl.duoc.ferreteria_boletas.service.ValidarEntrega cobertura;

    public PedidoController(PedidoRepository pedidos, PedidosService servicio, cl.duoc.ferreteria_boletas.service.ValidarEntrega cobertura) {
        this.pedidos = pedidos;
        this.servicio = servicio;
        this.cobertura = cobertura;
    }

    @GetMapping("/cobertura")
    public java.util.Set<String> cobertura() {
        return cobertura.comunas();
    }

    @GetMapping("/mis-pedidos")
    public List<Pedido> propios(Authentication autenticacion) {
        return pedidos.findByCorreoIgnoreCaseOrderByBoletaIdDesc(autenticacion.getName());
    }

    @GetMapping
    public List<Pedido> listar() {
        return pedidos.findAllByOrderByBoletaIdDesc();
    }

    @PutMapping("/{boletaId}/estado")
    public Pedido avanzar(@PathVariable Long boletaId, @Valid @RequestBody CambioEstado cambio) {
        return servicio.avanzar(boletaId, cambio.estado());
    }

    public record CambioEstado(@NotNull Pedido.Estado estado) {}
}
