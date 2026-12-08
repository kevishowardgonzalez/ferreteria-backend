package cl.duoc.ferreteria_inventario.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SeguridadLectura {
    private static final Pattern RUTA = Pattern.compile("/api/v1/inventario/producto/[0-9]+");
    private static final String CABECERA = "X-Lectura-Servicio";

    @Bean
    @Order(2)
    SecurityFilterChain cadenaLectura(HttpSecurity http,
            @Value("${LECTURA_INVENTARIO_SECRET:}") String secreto) throws Exception {
        byte[] esperado = secreto.getBytes(StandardCharsets.UTF_8);
        Filter validar = (peticion, respuesta, cadena) -> {
            var req = (HttpServletRequest) peticion;
            String ruta = req.getRequestURI().substring(req.getContextPath().length());
            if (!"GET".equals(req.getMethod()) || !RUTA.matcher(ruta).matches()
                    || esperado.length < 32 || !MessageDigest.isEqual(esperado,
                        req.getHeader(CABECERA).getBytes(StandardCharsets.UTF_8))) {
                ((HttpServletResponse) respuesta).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            cadena.doFilter(peticion, respuesta);
        };
        return http.securityMatcher(req -> req.getHeader(CABECERA) != null)
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .addFilterBefore(validar, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
