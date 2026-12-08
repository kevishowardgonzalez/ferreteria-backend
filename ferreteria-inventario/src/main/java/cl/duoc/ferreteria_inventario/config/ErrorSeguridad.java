package cl.duoc.ferreteria_inventario.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;

final class ErrorSeguridad {
    private ErrorSeguridad() {}

    static void noAutenticado(HttpServletResponse respuesta) throws IOException {
        escribir(respuesta, HttpServletResponse.SC_UNAUTHORIZED,
                "{\"mensaje\":\"Se requiere una autenticación válida.\"}");
    }

    static void sinPermiso(HttpServletResponse respuesta) throws IOException {
        escribir(respuesta, HttpServletResponse.SC_FORBIDDEN,
                "{\"mensaje\":\"No tienes permiso para esta operación.\"}");
    }

    private static void escribir(HttpServletResponse respuesta, int estado, String cuerpo) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write(cuerpo);
    }
}
