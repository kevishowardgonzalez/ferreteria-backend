package cl.duoc.ferreteria_carrito;

import cl.duoc.ferreteria_carrito.client.CatalogoClient;
import cl.duoc.ferreteria_carrito.client.CatalogoClient.ProductoOficial;
import cl.duoc.ferreteria_carrito.model.CarritoItem;
import cl.duoc.ferreteria_carrito.repository.CarritoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CarritoHttpTests {
    private static final String BASE = "/api/v1/carrito";
    @Autowired MockMvc mvc;
    @Autowired CarritoRepository repository;
    @MockitoBean CatalogoClient catalogo;

    @Test
    void requiereAutenticacion() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(delete(BASE)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "carrito.qa@example.test", roles = "CLIENTE")
    void conservaPrecioOficialYCarritosSeparados() throws Exception {
        when(catalogo.obtenerProducto(701L)).thenReturn(new ProductoOficial("Nombre oficial", 1450));
        when(catalogo.obtenerSaldo(701L)).thenReturn(3);
        String datos = """
                {"productoId":701,"cantidad":1,"productoNombre":"Falso","precioUnitario":1}
                """;
        mvc.perform(post(BASE).contentType("application/json").content(datos))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.precioUnitario").value(1450))
                .andExpect(jsonPath("$.productoNombre").value("Nombre oficial"));
        mvc.perform(post(BASE).contentType("application/json").content(datos))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.cantidad").value(2));
        mvc.perform(put(BASE + "/701").param("cantidad", "4")).andExpect(status().isBadRequest());
        mvc.perform(put(BASE + "/701").param("cantidad", "0")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE).with(user("otra.qa@example.test").roles("CLIENTE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(delete(BASE + "/701").with(user("otra.qa@example.test").roles("CLIENTE")))
                .andExpect(status().isNotFound());
        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$[0].cantidad").value(2));
        mvc.perform(put(BASE + "/701").param("cantidad", "3"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cantidad").value(3));
        mvc.perform(delete(BASE)).andExpect(status().isNoContent());
        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void detectaUnaEscrituraConVersionAnterior() {
        var fila = repository.save(new CarritoItem(null, "version.qa@example.test", 702L,
                "Producto", 1450, 1, "", null));
        var primeraCopia = repository.findById(fila.getId()).orElseThrow();
        var copiaAnterior = repository.findById(fila.getId()).orElseThrow();
        primeraCopia.setCantidad(2);
        repository.saveAndFlush(primeraCopia);
        copiaAnterior.setCantidad(3);
        assertThrows(OptimisticLockingFailureException.class, () -> repository.saveAndFlush(copiaAnterior));
        assertEquals(2, repository.findById(fila.getId()).orElseThrow().getCantidad());
        repository.deleteById(fila.getId());
    }
}
