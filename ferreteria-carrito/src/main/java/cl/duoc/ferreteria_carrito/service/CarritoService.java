package cl.duoc.ferreteria_carrito.service;

import cl.duoc.ferreteria_carrito.client.CatalogoClient;
import cl.duoc.ferreteria_carrito.dto.CarritoItemRequest;
import cl.duoc.ferreteria_carrito.exception.RecursoNoEncontradoException;
import cl.duoc.ferreteria_carrito.exception.ReglaNegocioException;
import cl.duoc.ferreteria_carrito.model.CarritoItem;
import cl.duoc.ferreteria_carrito.repository.CarritoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CarritoService {

    private final CarritoRepository repository;
    private final CatalogoClient catalogo;

    public CarritoService(CarritoRepository repository, CatalogoClient catalogo) {
        this.repository = repository;
        this.catalogo = catalogo;
    }

    public List<CarritoItem> obtenerCarrito(String correo) {
        return repository.findByUsuarioCorreoIgnoreCase(correo);
    }

    public CarritoItem agregarOActualizar(String correo, CarritoItemRequest req) {
        CarritoItem item = repository.findByUsuarioCorreoIgnoreCaseAndProductoId(correo, req.getProductoId())
                .orElseGet(() -> new CarritoItem(null, correo.toLowerCase(Locale.ROOT), req.getProductoId(),
                        null, null, 0, "", null));
        return guardarCantidad(item, (long) item.getCantidad() + req.getCantidad());
    }

    public CarritoItem actualizarCantidad(String correo, Long productoId, Integer cantidad) {
        if (cantidad == null || cantidad <= 0) throw new ReglaNegocioException("La cantidad mínima es 1");
        return guardarCantidad(buscarItem(correo, productoId), cantidad);
    }

    private CarritoItem guardarCantidad(CarritoItem item, long cantidad) {
        if (cantidad <= 0 || cantidad > Integer.MAX_VALUE) {
            throw new ReglaNegocioException("La cantidad está fuera del rango permitido");
        }
        var producto = catalogo.obtenerProducto(item.getProductoId());
        int saldo = catalogo.obtenerSaldo(item.getProductoId());
        if (cantidad > saldo) throw new ReglaNegocioException("Stock insuficiente. Disponible: " + saldo);
        item.setProductoNombre(producto.nombre());
        item.setPrecioUnitario(producto.precio());
        item.setCantidad((int) cantidad);
        return repository.save(item);
    }

    public void eliminarItem(String correo, Long productoId) {
        repository.delete(buscarItem(correo, productoId));
    }

    private CarritoItem buscarItem(String correo, Long productoId) {
        return repository.findByUsuarioCorreoIgnoreCaseAndProductoId(correo, productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no está en el carrito"));
    }

    @Transactional
    public void vaciarCarrito(String correo) {
        repository.deleteByUsuarioCorreoIgnoreCase(correo);
    }

    @Transactional
    public void limpiarCompra(String correo, List<LineaComprada> lineas) {
        for (var linea : lineas) {
            repository.eliminarSiCoincide(correo, linea.id(), linea.version());
        }
    }

    public record LineaComprada(Long id, Long version) {}
}
