package cl.duoc.ferreteria_productos.controller;

import cl.duoc.ferreteria_productos.dto.ProductoRequest;
import cl.duoc.ferreteria_productos.dto.ProductoResponse;
import cl.duoc.ferreteria_productos.exception.Mensaje;
import cl.duoc.ferreteria_productos.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Catálogo de productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @Operation(summary = "Listar productos", description = "Filtro opcional por nombre o categoría.")
    @SecurityRequirements
    @GetMapping
    public ResponseEntity<List<ProductoResponse>> listar(@RequestParam(required = false) String filtro,
            @RequestParam(required = false) Long categoriaId, @RequestParam(defaultValue = "false") boolean gestion,
            Authentication identidad) {
        validarGestion(gestion, identidad);
        return ResponseEntity.ok(service.listar(filtro, categoriaId, gestion));
    }

    @Operation(summary = "Consultar un producto por ID")
    @SecurityRequirements
    @GetMapping("/{id}")
    public ResponseEntity<ProductoResponse> buscarPorId(@PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean gestion, Authentication identidad) {
        validarGestion(gestion, identidad);
        return ResponseEntity.ok(service.consultar(id, gestion));
    }

    @Operation(summary = "Crear producto (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest req) {
        ProductoResponse nuevoProducto = service.crear(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevoProducto);
    }

    @Operation(summary = "Actualizar producto (ADMIN)")
    @PutMapping("/{id}")
    public ResponseEntity<ProductoResponse> actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
        return ResponseEntity.ok(service.actualizar(id, req));
    }

    @Operation(summary = "Retirar producto del catálogo (ADMIN)",
        description = "Baja lógica. Se conserva el ID de producto y su historial de inventario.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build(); // Devuelve 204 No Content
    }

    private void validarGestion(boolean gestion, Authentication identidad) {
        if (!gestion) return;
        if (identidad == null) throw new Mensaje(HttpStatus.UNAUTHORIZED, "Inicia sesión para gestionar productos");
        if (identidad.getAuthorities().stream().noneMatch(rol -> "ROLE_ADMIN".equals(rol.getAuthority()))) {
            throw new Mensaje(HttpStatus.FORBIDDEN, "La gestión de productos requiere el perfil ADMIN");
        }
    }
}
