package cl.duoc.ferreteria_productos.client;

import cl.duoc.ferreteria_productos.exception.Mensaje;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CategoriasClient {
    private final RestClient cliente;

    public CategoriasClient(@Value("${app.categorias.api-url}") String url, @Value("${LECTURA_CATEGORIAS_SECRET:}") String secreto) {
        var solicitudes = new SimpleClientHttpRequestFactory();
        solicitudes.setConnectTimeout(Duration.ofSeconds(2));
        solicitudes.setReadTimeout(Duration.ofSeconds(3));
        this.cliente = RestClient.builder().baseUrl(url).defaultHeader("X-Lectura-Servicio", secreto).requestFactory(solicitudes).build();
    }

    public List<CategoriaActiva> listarActivas() {
        List<CategoriaActiva> categorias;
        try {
            categorias = cliente.get().uri("/api/v1/categorias/activas").retrieve()
                    .body(new ParameterizedTypeReference<List<CategoriaActiva>>() {});
        } catch (RestClientException e) {
            throw new Mensaje(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo consultar Categorías");
        }
        if (categorias == null || categorias.stream().anyMatch(categoria -> categoria == null
                || categoria.id() == null || categoria.id() <= 0 || categoria.nombre() == null
                || categoria.nombre().isBlank() || categoria.nombre().length() > 80)) {
            throw new Mensaje(HttpStatus.BAD_GATEWAY, "Categorías devolvió una respuesta inválida");
        }
        return categorias;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CategoriaActiva(Long id, String nombre) {}
}
