package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.model.Entrega;
import cl.duoc.ferreteria_boletas.model.Entrega.Modalidad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ValidarEntrega {
    private final Set<String> cobertura;

    public ValidarEntrega(@Value("${DESPACHO_COMUNAS:}") String comunas) {
        cobertura = Arrays.stream(comunas.split(",")).map(ValidarEntrega::clave)
                .filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    public Set<String> comunas() { return cobertura; }

    public Entrega normalizar(Entrega entrega) {
        if (entrega == null) return Entrega.retiro();
        if (entrega.modalidad() == Modalidad.RETIRO_EN_TIENDA) return Entrega.retiro();
        if (entrega.modalidad() == null) throw invalido("Selecciona la modalidad de entrega");
        return new Entrega(entrega.modalidad(), campo(entrega.calle(), 160),
                campo(entrega.numero(), 24), campo(entrega.comuna(), 100));
    }

    public void comprobarCobertura(Entrega entrega) {
        if (entrega.modalidad() != Modalidad.DESPACHO_A_DOMICILIO) return;
        if (cobertura.isEmpty()) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                "Despacho pendiente de configurar");
        if (!cobertura.contains(clave(entrega.comuna()))) throw invalido("Comuna fuera de cobertura de despacho");
    }

    private String campo(String dato, int maximo) {
        if (dato == null || dato.isBlank() || dato.strip().length() > maximo) {
            throw invalido("Completa la dirección de despacho con campos válidos");
        }
        return dato.strip();
    }

    private static String clave(String valor) {
        return valor.strip().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException invalido(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
