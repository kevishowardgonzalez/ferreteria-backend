package cl.duoc.ferreteria_productos.dto;

import cl.duoc.ferreteria_productos.model.Producto;
import java.math.BigDecimal;

public record ProductoResponse(Long id, String nombre, String categoria, Long categoriaId,
                               BigDecimal precio, Integer stock, Boolean retirado, String descripcion) {
    public ProductoResponse(Producto producto, String categoria) {
        this(producto.getId(), producto.getNombre(), categoria, producto.getCategoriaId(),
                producto.getPrecio(), producto.getStock(), producto.getRetirado(), producto.getDescripcion());
    }
}
