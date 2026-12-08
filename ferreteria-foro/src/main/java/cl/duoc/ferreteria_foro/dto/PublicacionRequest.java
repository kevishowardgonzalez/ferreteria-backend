package cl.duoc.ferreteria_foro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PublicacionRequest {
    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150)
    private String titulo;

    @NotBlank(message = "El contenido es obligatorio")
    @Size(max = 2000)
    private String contenido;

    @NotBlank(message = "El nombre del autor es obligatorio")
    @Size(max = 255)
    private String autorNombre;
}