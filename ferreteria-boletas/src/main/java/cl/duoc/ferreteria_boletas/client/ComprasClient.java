package cl.duoc.ferreteria_boletas.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class ComprasClient {
    private final RestClient carrito;
    private final RestClient productos;
    private final RestClient inventario;
    private final boolean secretosConfigurados;

    public ComprasClient(@Value("${CARRITO_API_URL:http://localhost:8088}") String carritoUrl,
                         @Value("${PRODUCTOS_API_URL:http://localhost:8085}") String productosUrl,
                         @Value("${INVENTARIO_API_URL:http://localhost:8086}") String inventarioUrl,
                         @Value("${LECTURA_PRODUCTOS_SECRET:}") String lecturaProductos,
                         @Value("${COMPRAS_CARRITO_SECRET:}") String secretoCarrito,
                         @Value("${COMPRAS_INVENTARIO_SECRET:}") String secretoInventario) {
        carrito = cliente(carritoUrl, "X-Compra-Servicio", secretoCarrito);
        productos = cliente(productosUrl, "X-Lectura-Servicio", lecturaProductos);
        inventario = cliente(inventarioUrl, "X-Compra-Servicio", secretoInventario);
        secretosConfigurados = secretoCarrito.getBytes(java.nio.charset.StandardCharsets.UTF_8).length >= 32
                && secretoInventario.getBytes(java.nio.charset.StandardCharsets.UTF_8).length >= 32
                && !secretoCarrito.equals(secretoInventario);
    }

    private RestClient cliente(String url, String encabezado, String secreto) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        var builder = RestClient.builder().baseUrl(url).requestFactory(factory);
        if (!secreto.isEmpty()) builder.defaultHeader(encabezado, secreto);
        return builder.build();
    }

    public void verificarConfiguracion() {
        if (!secretosConfigurados) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Comunicación comercial sin configurar");
        }
    }

    public List<CarritoLinea> carrito(String correo) {
        var lineas = carrito.get().uri("/interno/v1/carrito/compras?correo={correo}", correo)
                .retrieve().body(CarritoLinea[].class);
        if (lineas == null) throw new RestClientException("Respuesta de Carrito incompleta");
        return Arrays.asList(lineas);
    }

    public Optional<Producto> producto(Long id) {
        try {
            var producto = productos.get().uri("/api/v1/productos/{id}", id).retrieve().body(Producto.class);
            if (producto == null || !id.equals(producto.id()) || producto.nombre() == null
                    || producto.nombre().isBlank() || producto.precio() == null) {
                throw new RestClientException("Respuesta de Productos incompleta");
            }
            return Boolean.TRUE.equals(producto.retirado()) ? Optional.empty() : Optional.of(producto);
        } catch (HttpClientErrorException.NotFound error) {
            return Optional.empty();
        }
    }

    public Optional<EstadoInventario> consultar(UUID id) {
        try {
            return Optional.of(estado(inventario.get().uri("/interno/v1/inventario/compras/{id}", id).retrieve()));
        } catch (HttpClientErrorException.NotFound error) {
            return Optional.empty();
        }
    }

    public EstadoInventario descontar(UUID id, Lote lote) {
        return estado(inventario.put().uri("/interno/v1/inventario/compras/{id}", id).body(lote).retrieve());
    }

    public EstadoInventario devolver(UUID id, Lote lote) {
        return estado(inventario.put().uri("/interno/v1/inventario/compras/{id}/devolucion", id)
                .body(lote).retrieve());
    }

    private EstadoInventario estado(RestClient.ResponseSpec respuesta) {
        var estado = respuesta.body(EstadoInventario.class);
        if (estado == null) throw new RestClientException("Respuesta de Inventario incompleta");
        return estado;
    }

    public void limpiar(String correo, List<Referencia> lineas) {
        carrito.post().uri("/interno/v1/carrito/compras/limpieza").body(new Limpieza(correo, lineas))
                .retrieve().toBodilessEntity();
    }

    public enum EstadoInventario { DESCONTADA, RECHAZADA, DEVUELTA }
    public record CarritoLinea(Long id, Long version, Long productoId, Integer cantidad) {}
    public record Producto(Long id, String nombre, BigDecimal precio, Boolean retirado) {}
    public record Cantidad(Long productoId, Integer cantidad) {}
    public record Lote(String correo, List<Cantidad> lineas) {}
    public record Referencia(Long id, Long version) {}
    private record Limpieza(String correo, List<Referencia> lineas) {}
}
