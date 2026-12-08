package cl.duoc.ferreteria_boletas.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import cl.duoc.ferreteria_boletas.model.Entrega;
import cl.duoc.ferreteria_boletas.model.Pedido.Pago;

public record CompraRequest(@NotNull @JsonProperty("operacionId") UUID operacionId, Entrega entrega, Pago pago) {
    @JsonAnySetter
    public void rechazarCampo(String campo, Object valor) {
        throw new IllegalArgumentException("La solicitud solo admite operacionId, entrega y pago");
    }
}
