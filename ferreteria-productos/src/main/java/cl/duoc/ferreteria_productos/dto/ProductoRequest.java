package cl.duoc.ferreteria_productos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
public class ProductoRequest {
    
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    private String nombre;

    @Size(max = 80)
    private String categoria;

    @Positive(message = "El identificador de categoría debe ser positivo")
    private Long categoriaId;

    @NotNull(message = "El precio es obligatorio")
    @Min(value = 0, message = "El precio no puede ser negativo")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal precio;

    @Min(value = 0, message = "El stock no puede ser negativo")
    @io.swagger.v3.oas.annotations.media.Schema(description = "Campo legado. Inventario administra las existencias.")
    private Integer stock;

    @Size(max = 1000)
    private String descripcion;
}
