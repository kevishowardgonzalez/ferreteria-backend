package cl.duoc.ferreteria_boletas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos_cuenta")
@Getter
@NoArgsConstructor
public class MovimientoCuenta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 254)
    private String correo;
    @Column(nullable = false)
    private Long boletaId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;
    @Column(nullable = false)
    private int importe;
    @Column(nullable = false, length = 254)
    private String responsable;
    @Column(nullable = false)
    private LocalDateTime fecha;
    @Column(unique = true, length = 60)
    private String referencia;

    public void identificarAbono(java.util.UUID id) { referencia = "ABONO:" + id; }

    public enum Tipo { CARGO, ABONO, REVERSA }

    public MovimientoCuenta(String correo, Long boletaId, Tipo tipo, int importe, String responsable) {
        this.correo = correo;
        this.boletaId = boletaId;
        this.tipo = tipo;
        this.importe = importe;
        this.responsable = responsable;
        this.fecha = LocalDateTime.now();
        this.referencia = tipo == Tipo.ABONO ? null : tipo.name() + ":" + boletaId;
    }
}
