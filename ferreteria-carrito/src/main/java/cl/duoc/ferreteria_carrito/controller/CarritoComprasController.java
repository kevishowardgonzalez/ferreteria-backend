package cl.duoc.ferreteria_carrito.controller;

import cl.duoc.ferreteria_carrito.service.CarritoService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.Comparator;
import java.util.List;

@Hidden
@RestController
@RequestMapping("/interno/v1/carrito/compras")
public class CarritoComprasController {
    private final CarritoService service;

    public CarritoComprasController(CarritoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Linea> consultar(@RequestParam String correo) {
        return service.obtenerCarrito(correo).stream()
                .map(item -> new Linea(item.getId(), item.getVersion(), item.getProductoId(), item.getCantidad()))
                .toList();
    }

    @PostMapping("/limpieza")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void limpiar(@Valid @RequestBody Limpieza solicitud) {
        var lineas = solicitud.lineas().stream().sorted(Comparator.comparing(Referencia::id))
                .map(linea -> new CarritoService.LineaComprada(linea.id(), linea.version())).toList();
        service.limpiarCompra(solicitud.correo(), lineas);
    }

    public record Linea(Long id, Long version, Long productoId, Integer cantidad) {}
    public record Referencia(@NotNull @Positive Long id, @NotNull @PositiveOrZero Long version) {}
    public record Limpieza(@NotBlank @Email String correo, @NotNull List<@NotNull @Valid Referencia> lineas) {}
}
