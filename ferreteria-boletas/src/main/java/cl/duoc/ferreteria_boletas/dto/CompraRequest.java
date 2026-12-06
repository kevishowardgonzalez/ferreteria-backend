package cl.duoc.ferreteria_boletas.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CompraRequest(@NotNull @JsonProperty("operacionId") UUID operacionId) {
    @JsonAnySetter
    public void rechazarCampo(String campo, Object valor) {
        throw new IllegalArgumentException("La solicitud solo admite operacionId");
    }
}
