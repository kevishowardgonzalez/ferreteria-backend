package cl.duoc.ferreteria_foro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ComentarioRequest {
    @NotBlank(message = "El comentario es obligatorio")
    @Size(max = 1000)
    private String contenido;

    @NotBlank(message = "El nombre del autor es obligatorio")
    @Size(max = 255)
    private String autorNombre;
}