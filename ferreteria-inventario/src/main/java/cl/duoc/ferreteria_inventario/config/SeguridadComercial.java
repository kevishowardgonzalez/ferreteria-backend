package cl.duoc.ferreteria_inventario.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SeguridadComercial {

    @Bean
    @Order(1)
    SecurityFilterChain cadenaComercial(
            HttpSecurity http, @Value("${COMPRAS_INVENTARIO_SECRET:}") String secreto) throws Exception {
        byte[] esperado = secreto.getBytes(StandardCharsets.UTF_8);
        Filter verificar = (request, response, chain) -> {
            String presentado = ((HttpServletRequest) request).getHeader("X-Compra-Servicio");
            if (esperado.length < 32 || presentado == null || !MessageDigest.isEqual(
                    esperado, presentado.getBytes(StandardCharsets.UTF_8))) {
                ((HttpServletResponse) response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            chain.doFilter(request, response);
        };
        return http.securityMatcher("/interno/v1/inventario/compras/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .addFilterBefore(verificar, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
