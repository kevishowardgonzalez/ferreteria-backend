package cl.duoc.ferreteria_boletas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Entity
@Table(name = "operaciones_compra", uniqueConstraints = @UniqueConstraint(
        name = "uq_compra_cliente_en_curso", columnNames = "correo_en_curso"))
@Getter
@NoArgsConstructor
public class OperacionCompra {
    @Id
    private UUID id;
    @Column(nullable = false, length = 254)
    private String correo;
    @Column(name = "correo_en_curso", length = 254)
    private String correoEnCurso;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado;
    @Lob
    private String lineas;
    @Embedded
    private Entrega entrega;
    @Enumerated(EnumType.STRING)
    private Pedido.Pago pago;
    private Long boletaId;
    private String rechazo;

    public enum Estado { INICIADA, PREPARADA, RECHAZADA, CONFIRMADA, LIMPIADA }

    public OperacionCompra(UUID id, String correo, Entrega entrega, Pedido.Pago pago) {
        this.id = id;
        this.correo = correo;
        this.entrega = entrega;
        this.pago = pago;
        this.correoEnCurso = correo;
        this.estado = Estado.INICIADA;
    }
}
