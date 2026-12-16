package cl.duoc.ferreteria_carrito.client;

import cl.duoc.ferreteria_carrito.exception.RecursoNoEncontradoException;
import cl.duoc.ferreteria_carrito.exception.ReglaNegocioException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CatalogoClient {
    private final RestClient productos;
    private final RestClient inventario;

    public CatalogoClient(@Value("${app.productos.api-url}") String productosUrl,
                          @Value("${app.inventario.api-url}") String inventarioUrl,
                          @Value("${LECTURA_PRODUCTOS_SECRET:}") String lecturaProductos,
                          @Value("${LECTURA_INVENTARIO_SECRET:}") String lecturaInventario) {
        var solicitudes = new SimpleClientHttpRequestFactory();
        solicitudes.setConnectTimeout(Duration.ofSeconds(2));
        solicitudes.setReadTimeout(Duration.ofSeconds(3));
        productos = RestClient.builder().baseUrl(productosUrl).defaultHeader("X-Lectura-Servicio", lecturaProductos).requestFactory(solicitudes).build();
        inventario = RestClient.builder().baseUrl(inventarioUrl).defaultHeader("X-Lectura-Servicio", lecturaInventario).requestFactory(solicitudes).build();
    }

    public ProductoOficial obtenerProducto(Long id) {
        ProductoCatalogo producto = consultar(productos, "/api/v1/productos/{id}", id,
                ProductoCatalogo.class, "Productos");
        if (!id.equals(producto.id()) || producto.nombre() == null || producto.nombre().isBlank()
                || producto.precio() == null || producto.precio().signum() < 0) {
            throw respuestaInvalida("Productos");
        }
        if (Boolean.TRUE.equals(producto.retirado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El producto está retirado del catálogo");
        }
        try {
            return new ProductoOficial(producto.nombre(), producto.precio().intValueExact());
        } catch (ArithmeticException e) {
            throw new ReglaNegocioException("El precio oficial no se puede representar en pesos enteros");
        }
    }

    public int obtenerSaldo(Long id) {
        Ficha ficha = consultar(inventario, "/api/v1/inventario/producto/{id}", id, Ficha.class, "Inventario");
        if (!id.equals(ficha.productoId()) || ficha.stockActual() == null || ficha.stockActual() < 0) {
            throw respuestaInvalida("Inventario");
        }
        return ficha.stockActual();
    }

    private <T> T consultar(RestClient cliente, String ruta, Long id, Class<T> tipo, String servicio) {
        T respuesta;
        try {
            respuesta = cliente.get().uri(ruta, id).retrieve().body(tipo);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                throw new RecursoNoEncontradoException("Inventario".equals(servicio)
                        ? "El producto no tiene ficha de inventario" : "Producto inexistente o no disponible en el catálogo");
            }
            if (e.getStatusCode().is5xxServerError()) throw noDisponible(servicio);
            throw respuestaInvalida(servicio);
        } catch (ResourceAccessException e) {
            throw noDisponible(servicio);
        } catch (RestClientException e) {
            throw respuestaInvalida(servicio);
        }
        if (respuesta == null) throw respuestaInvalida(servicio);
        return respuesta;
    }

    private ResponseStatusException noDisponible(String servicio) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, servicio + " no está disponible");
    }

    private ResponseStatusException respuestaInvalida(String servicio) {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, servicio + " devolvió una respuesta inválida");
    }

    public record ProductoOficial(String nombre, int precio) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProductoCatalogo(Long id, String nombre, BigDecimal precio, Boolean retirado) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Ficha(Long productoId, Integer stockActual) {}
}
