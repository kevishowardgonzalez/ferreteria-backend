package cl.duoc.ferreteria_productos;

import cl.duoc.ferreteria_productos.client.CategoriasClient;
import cl.duoc.ferreteria_productos.client.CategoriasClient.CategoriaActiva;
import cl.duoc.ferreteria_productos.exception.Mensaje;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
class ProductosHttpTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoBean CategoriasClient categorias;

    @BeforeEach
    void prepararCategorias() {
        when(categorias.listarActivas()).thenReturn(List.of(new CategoriaActiva(10L, "Manual QA")));
    }

    @Test
    void visitanteNoPuedeLeerNiEscribir() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/productos").param("gestion", "true")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/productos").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void vendedorPuedeConsultarPeroNoEscribir() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/productos").param("gestion", "true")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/productos").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/productos/1").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/productos/1")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clientePuedeConsultarPeroNoEscribir() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/productos").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void persisteYValidaLasOperacionesDelServicio() throws Exception {
        String base = "/api/v1/productos";
        String producto = """
                {"nombre":"Martillo QA","categoria":"Manual QA","precio":8990.50,"stock":7,"descripcion":"Prueba"}
                """;
        var creado = mvc.perform(post(base).contentType("application/json").content(producto))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.stock").value(0)).andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get(base).param("filtro", "manual qa")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(base).param("filtro", "MARTILLO QA")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get(base + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.precio").value(8990.50));
        mvc.perform(put(base + "/" + id).contentType("application/json").content(producto.replace("8990.50", "10000.25")))
                .andExpect(status().isOk());
        mvc.perform(get(base + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.precio").value(10000.25))
                .andExpect(jsonPath("$.stock").value(0));
        mvc.perform(post(base).contentType("application/json").content(producto.replace("8990.50", "1.001")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.precio").exists());
        mvc.perform(post(base).contentType("application/json").content(producto.replace("\"stock\":7", "\"stock\":-1")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.stock").exists());
        mvc.perform(delete(base + "/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(base + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.retirado").value(true));
        mvc.perform(get(base).param("filtro", "MARTILLO QA")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(put(base + "/" + id).contentType("application/json").content(producto)).andExpect(status().isConflict());
        mvc.perform(delete(base + "/" + id)).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void validaLaAsignacionYConservaElVinculoEnRenombresYBajas() throws Exception {
        String base = "/api/v1/productos";
        String solicitud = """
                {"nombre":"Prueba categoriaId","categoriaId":10,"precio":1000}
                """;
        mvc.perform(post(base).contentType("application/json").content(solicitud.replace(":10,", ":99,")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(base).contentType("application/json")
                .content(solicitud.replace("\"precio\"", "\"categoria\":\"Otra\",\"precio\"")))
                .andExpect(status().isBadRequest());
        var creado = mvc.perform(post(base).contentType("application/json").content(solicitud))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.categoria").value("Manual QA"))
                .andExpect(jsonPath("$.categoriaId").value(10)).andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        when(categorias.listarActivas()).thenReturn(List.of(new CategoriaActiva(10L, "Renombrada QA")));
        mvc.perform(get(base + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").value("Renombrada QA"));
        mvc.perform(get(base).param("categoriaId", "10").param("filtro", "Prueba categoriaId"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        when(categorias.listarActivas()).thenReturn(List.of());
        mvc.perform(get(base + "/" + id)).andExpect(status().isNotFound());
        mvc.perform(get(base + "/" + id).param("gestion", "true")).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaId").value(10));
        mvc.perform(post(base).contentType("application/json").content(solicitud)).andExpect(status().isBadRequest());
        when(categorias.listarActivas()).thenThrow(new Mensaje(HttpStatus.SERVICE_UNAVAILABLE, "Categorías no disponible"));
        mvc.perform(post(base).contentType("application/json").content(solicitud)).andExpect(status().isServiceUnavailable());
        mvc.perform(delete(base + "/" + id)).andExpect(status().isNoContent());
    }
}
