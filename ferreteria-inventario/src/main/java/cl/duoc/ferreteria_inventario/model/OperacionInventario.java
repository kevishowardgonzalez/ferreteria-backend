package cl.duoc.ferreteria_inventario.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Entity
@Table(name = "operaciones_inventario")
@Getter
@NoArgsConstructor
public class OperacionInventario {
    @Id
    private UUID id;
    @Column(nullable = false, length = 254)
    private String correo;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenido;
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado;

    public enum Estado { DESCONTADA, RECHAZADA, DEVUELTA }

    public OperacionInventario(UUID id, String correo, String contenido) {
        this.id = id;
        this.correo = correo;
        this.contenido = contenido;
        this.estado = Estado.DESCONTADA;
    }
}
