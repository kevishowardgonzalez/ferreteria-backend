package cl.duoc.ferreteria_inventario.service;

import cl.duoc.ferreteria_inventario.model.*;
import cl.duoc.ferreteria_inventario.repository.*;
import cl.duoc.ferreteria_inventario.model.OperacionInventario.Estado;
import jakarta.validation.Valid;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class InventarioComprasService {
    private final OperacionInventarioRepository operaciones;
    private final InventarioRepository inventario;
    private final MovimientoInventarioRepository movimientos;
    private final EntityManager entidades;

    public InventarioComprasService(OperacionInventarioRepository operaciones, InventarioRepository inventario,
                                    MovimientoInventarioRepository movimientos, EntityManager entidades) {
        this.operaciones = operaciones;
        this.inventario = inventario;
        this.movimientos = movimientos;
        this.entidades = entidades;
    }

    @Transactional(readOnly = true)
    public Estado consultar(UUID id) {
        return operaciones.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Operación de inventario desconocida")).getEstado();
    }

    @Transactional
    public Estado descontar(UUID id, Lote lote) {
        var lineas = ordenar(lote);
        var contenido = contenido(lineas);
        var existente = operaciones.findById(id);
        if (existente.isPresent()) {
            validar(existente.get(), lote, contenido);
            return existente.get().getEstado();
        }
        // La clave primaria reserva el identificador antes de tocar cualquier ficha.
        var operacion = new OperacionInventario(id, lote.correo(), contenido);
        entidades.persist(operacion);
        operaciones.flush();
        var fichas = bloquear(lineas);
        for (int i = 0; i < lineas.size(); i++) {
            var ficha = fichas.get(i);
            if (ficha == null || ficha.getStockActual() < lineas.get(i).cantidad()) {
                operacion.setEstado(Estado.RECHAZADA);
                return Estado.RECHAZADA;
            }
        }
        aplicar(id, lineas, fichas, false);
        return Estado.DESCONTADA;
    }

    @Transactional
    public Estado devolver(UUID id, Lote lote) {
        var lineas = ordenar(lote);
        var operacion = operaciones.bloquear(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Operación de inventario desconocida"));
        validar(operacion, lote, contenido(lineas));
        if (operacion.getEstado() == Estado.DEVUELTA) return Estado.DEVUELTA;
        if (operacion.getEstado() != Estado.DESCONTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No existe un descuento confirmado");
        }
        var fichas = bloquear(lineas);
        for (int i = 0; i < lineas.size(); i++) {
            var ficha = fichas.get(i);
            if (ficha == null || (long) ficha.getStockActual() + lineas.get(i).cantidad() > Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede devolver el lote");
            }
        }
        aplicar(id, lineas, fichas, true);
        operacion.setEstado(Estado.DEVUELTA);
        return Estado.DEVUELTA;
    }

    private List<InventarioItem> bloquear(List<Linea> lineas) {
        return lineas.stream().map(l -> inventario.findForUpdateByProductoId(l.productoId()).orElse(null)).toList();
    }

    private void aplicar(UUID id, List<Linea> lineas, List<InventarioItem> fichas, boolean devolver) {
        var fecha = LocalDateTime.now();
        for (int i = 0; i < lineas.size(); i++) {
            var linea = lineas.get(i);
            var ficha = fichas.get(i);
            int cantidad = linea.cantidad();
            ficha.setStockActual(ficha.getStockActual() + (devolver ? cantidad : -cantidad));
            ficha.setUltimaActualizacion(fecha);
            var movimiento = new MovimientoInventario(null, linea.productoId(), devolver ? "ENTRADA" : "SALIDA",
                    cantidad, devolver ? "Anulación de compra" : "Compra", fecha);
            movimiento.setOperacionCompraId(id);
            movimiento.setResponsable("servicio:boletas");
            movimientos.save(movimiento);
        }
    }

    private List<Linea> ordenar(Lote lote) {
        var lineas = lote.lineas().stream().sorted(Comparator.comparing(Linea::productoId)).toList();
        if (lineas.stream().map(Linea::productoId).distinct().count() != lineas.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El lote contiene productos repetidos");
        }
        return lineas;
    }

    private String contenido(List<Linea> lineas) {
        return lineas.stream().map(l -> l.productoId() + ":" + l.cantidad()).collect(Collectors.joining(","));
    }

    private void validar(OperacionInventario operacion, Lote lote, String contenido) {
        if (!operacion.getCorreo().equals(lote.correo()) || !operacion.getContenido().equals(contenido)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El identificador pertenece a otro lote");
        }
    }

    public record Lote(@NotBlank @Email @Size(max = 254) String correo,
                       @NotEmpty @Size(max = 500) List<@NotNull @Valid Linea> lineas) {}
    public record Linea(@NotNull @Positive Long productoId, @NotNull @Positive Integer cantidad) {}
}
