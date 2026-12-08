package cl.duoc.ferreteria_foro.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;

@Component
public class AutorForo {
    private final RestClient auth;

    public AutorForo(@Value("${AUTH_BASE_URL:http://localhost:8081}") String base) {
        var solicitudes = new SimpleClientHttpRequestFactory();
        solicitudes.setConnectTimeout(Duration.ofSeconds(2));
        solicitudes.setReadTimeout(Duration.ofSeconds(3));
        auth = RestClient.builder().baseUrl(base).requestFactory(solicitudes).build();
    }

    public String nombre(String correo, String autorizacion) {
        try {
            var cuenta = auth.get().uri("/internal/v1/cuentas/me")
                    .header("Authorization", autorizacion).retrieve().body(Perfil.class);
            if (cuenta == null || !correo.equalsIgnoreCase(cuenta.correo()) || !Boolean.TRUE.equals(cuenta.activo())
                    || cuenta.nombre() == null || cuenta.apellido() == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible");
            }
            String nombre = (cuenta.nombre() + " " + cuenta.apellido()).strip();
            return nombre.length() <= 255 ? nombre : nombre.substring(0, 255);
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 401 || error.getStatusCode().value() == 403) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no disponible");
            }
            throw noDisponible();
        } catch (RestClientException error) {
            throw noDisponible();
        }
    }

    private ResponseStatusException noDisponible() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Auth no disponible para verificar la autoría");
    }

    private record Perfil(String nombre, String apellido, String correo, Boolean activo) {}
}
