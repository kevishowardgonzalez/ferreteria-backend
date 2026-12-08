package cl.duoc.ferreteria_boletas.controller;

import cl.duoc.ferreteria_boletas.dto.CompraRequest;
import cl.duoc.ferreteria_boletas.dto.CompraResponse;
import cl.duoc.ferreteria_boletas.model.Boleta;
import cl.duoc.ferreteria_boletas.service.BoletaService;
import cl.duoc.ferreteria_boletas.service.CompraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas", description = "Emisión y consulta de comprobantes de venta")
public class BoletaController {

    private final BoletaService service;
    private final CompraService compras;

    public BoletaController(BoletaService service, CompraService compras) {
        this.service = service;
        this.compras = compras;
    }

    @Operation(summary = "Listar todas las boletas (ADMIN o VENDEDOR)")
    @GetMapping
    public List<Boleta> listarTodas() {
        return service.listarTodas();
    }

    @Operation(summary = "Historial de boletas del usuario autenticado")
    @GetMapping("/mis-boletas")
    public List<Boleta> misBoletas(Authentication auth) {
        return service.listarPorUsuario(auth.getName());
    }

    @Operation(summary = "Obtener boleta por ID")
    @GetMapping("/{id}")
    public Boleta buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @Operation(summary = "Confirmar compra o recuperar un intento",
            description = "Reutilice operacionId al reintentar. 201: emitida, 200: recuperada, "
                    + "202: recuperación pendiente, 409: rechazada, 503: dependencia no disponible.")
    @PostMapping
    public ResponseEntity<CompraResponse> emitir(@Valid @RequestBody CompraRequest request, Authentication auth) {
        return compras.comprar(request.operacionId(), auth.getName(), request.entrega(), request.pago());
    }

    @Operation(summary = "Anular boleta (ADMIN o VENDEDOR)")
    @PutMapping("/{id}/anular")
    public ResponseEntity<?> anular(@PathVariable Long id, Authentication auth) {
        return compras.anular(id, auth.getName());
    }
}
