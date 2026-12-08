package cl.duoc.ferreteria_boletas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Entity
@Table(name = "pedidos")
@Getter
@NoArgsConstructor
public class Pedido {
    @Id
    private UUID operacionId;
    @Column(nullable = false, unique = true)
    private Long boletaId;
    @Column(nullable = false, length = 254)
    private String correo;
    @Embedded
    private Entrega entrega;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado;

    @Enumerated(EnumType.STRING)
    private Pago pago;

    public enum Pago { SIMULADO, CUENTA_CORRIENTE }
    public enum Estado { CONFIRMADO, EN_PREPARACION, LISTO_PARA_RETIRO, EN_DESPACHO, ENTREGADO, CANCELADO }

    public Pedido(UUID operacionId, Long boletaId, String correo, Entrega entrega, Pago pago) {
        this.operacionId = operacionId;
        this.boletaId = boletaId;
        this.correo = correo;
        this.entrega = entrega;
        this.pago = pago;
        this.estado = Estado.CONFIRMADO;
    }

    public void avanzar(Estado siguiente) {
        estado = siguiente;
    }
}
