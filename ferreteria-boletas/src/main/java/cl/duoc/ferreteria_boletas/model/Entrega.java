package cl.duoc.ferreteria_boletas.model;

import jakarta.persistence.*;

@Embeddable
public record Entrega(@Enumerated(EnumType.STRING) Modalidad modalidad, String calle, String numero, String comuna) {
    public enum Modalidad { RETIRO_EN_TIENDA, DESPACHO_A_DOMICILIO }

    public static Entrega retiro() {
        return new Entrega(Modalidad.RETIRO_EN_TIENDA, null, null, null);
    }
}
