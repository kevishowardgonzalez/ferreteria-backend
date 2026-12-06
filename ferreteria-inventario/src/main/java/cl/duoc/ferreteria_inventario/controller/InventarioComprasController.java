package cl.duoc.ferreteria_inventario.controller;

import cl.duoc.ferreteria_inventario.model.OperacionInventario.Estado;
import cl.duoc.ferreteria_inventario.service.InventarioComprasService;
import cl.duoc.ferreteria_inventario.service.InventarioComprasService.Lote;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Hidden
@RestController
@RequestMapping("/interno/v1/inventario/compras")
public class InventarioComprasController {
    private final InventarioComprasService service;

    public InventarioComprasController(InventarioComprasService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public Estado consultar(@PathVariable UUID id) {
        return service.consultar(id);
    }

    @PutMapping("/{id}")
    public Estado descontar(@PathVariable UUID id, @Valid @RequestBody Lote lote) {
        try {
            return service.descontar(id, lote);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Consultar el estado de la operación antes de reintentar");
        }
    }

    @PutMapping("/{id}/devolucion")
    public Estado devolver(@PathVariable UUID id, @Valid @RequestBody Lote lote) {
        return service.devolver(id, lote);
    }
}
