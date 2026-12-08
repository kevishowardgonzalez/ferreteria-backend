package cl.duoc.ferreteria_inventario.controller;

import cl.duoc.ferreteria_inventario.dto.InventarioRequest;
import cl.duoc.ferreteria_inventario.dto.MovimientoRequest;
import cl.duoc.ferreteria_inventario.model.InventarioItem;
import cl.duoc.ferreteria_inventario.model.MovimientoInventario;
import cl.duoc.ferreteria_inventario.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/inventario")
@Tag(name = "Inventario", description = "Control de stock y movimientos de bodega")
public class InventarioController {

    private final InventarioService service;

    public InventarioController(InventarioService service) {
        this.service = service;
    }

    @Operation(summary = "Listar inventario completo (ADMIN o VENDEDOR)")
    @GetMapping
    public List<InventarioItem> listar() {
        return service.listar();
    }

    @Operation(summary = "Consultar stock de un producto (JWT o lectura interna)",
            description = "Devuelve la ficha, incluso con saldo cero. Devuelve 404 si el producto no tiene ficha.")
    @GetMapping("/producto/{productoId}")
    public InventarioItem buscarPorProducto(@PathVariable Long productoId) {
        return service.buscarPorProducto(productoId);
    }

    @Operation(summary = "Historial de movimientos de un producto (ADMIN)")
    @GetMapping("/producto/{productoId}/movimientos")
    public List<MovimientoInventario> listarMovimientos(@PathVariable Long productoId) {
        return service.listarMovimientos(productoId);
    }

    @Operation(summary = "Registrar ficha de inventario (ADMIN)",
            description = "201 con la ficha. 400 por datos inválidos o duplicados. 404 si el producto no existe, "
                    + "409 si está retirado, 502 por respuesta inválida de Productos y 503 si Productos no está disponible.")
    @PostMapping
    public ResponseEntity<InventarioItem> registrarProducto(@Valid @RequestBody InventarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarProducto(request));
    }

    @Operation(summary = "Registrar entrada o salida (ADMIN o VENDEDOR) y ajuste (ADMIN)",
            description = "ENTRADA y SALIDA requieren cantidad positiva. AJUSTE fija el saldo y admite cero. "
                    + "200 con la ficha actualizada, 400 por datos inválidos o saldo insuficiente, 404 si falta la ficha.")
    @PostMapping("/movimientos")
    public InventarioItem registrarMovimiento(@Valid @RequestBody MovimientoRequest request, Authentication auth) {
        if ("AJUSTE".equalsIgnoreCase(request.getTipo().trim())
                && auth.getAuthorities().stream().noneMatch(rol -> "ROLE_ADMIN".equals(rol.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo ADMIN puede ajustar el saldo");
        }
        return service.registrarMovimiento(request, auth.getName());
    }
}
