package cl.duoc.ferreteria_carrito.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "carrito_items", uniqueConstraints = @UniqueConstraint(
        name = "uq_carrito_usuario_producto", columnNames = {"usuario_correo", "producto_id"}))
public class CarritoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_correo", nullable = false)
    private String usuarioCorreo;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(name = "producto_nombre", nullable = false)
    private String productoNombre;

    @Column(name = "precio_unitario", nullable = false)
    private Integer precioUnitario;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Version
    @JsonIgnore
    @Column(nullable = false)
    private Long version;
}
