package cl.duoc.ferreteria_foro;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import cl.duoc.ferreteria_foro.dto.PublicacionRequest;
import cl.duoc.ferreteria_foro.dto.ComentarioRequest;
import cl.duoc.ferreteria_foro.service.ForoService;
import cl.duoc.ferreteria_foro.service.AutorForo;
import cl.duoc.ferreteria_foro.controller.ForoController;
import cl.duoc.ferreteria_foro.exception.GlobalExceptionHandler;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FerreteriaForoApplicationTests {

	@Test
	void contextLoads() {
	}

    @Autowired ForoService foro;
    @Autowired JsonMapper json;

    @Test
    void responde503SinGuardarCuandoAuthNoVerificaElAutor() throws Exception {
        var servicio = mock(ForoService.class);
        var autor = mock(AutorForo.class);
        when(autor.nombre("cliente@example.test", "Bearer prueba"))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Identidad no disponible"));
        standaloneSetup(new ForoController(servicio, autor))
                .setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(post("/api/v1/foro")
                        .principal(new TestingAuthenticationToken("cliente@example.test", null, "ROLE_CLIENTE"))
                        .header("Authorization", "Bearer prueba")
                        .contentType("application/json")
                        .content("""
                                {"titulo":"Consulta QA","contenido":"No debe guardarse"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Identidad no disponible"));
        verifyNoInteractions(servicio);
    }

    @Test
    void lasLecturasIncluyenComentariosSinExponerCorreos() {
        var datos = new PublicacionRequest();
        datos.setTitulo("Consulta QA");
        datos.setContenido("Contenido");
        datos.setAutorNombre("Autora");
        var publicacion = foro.crearPublicacion("autora@example.test", "Nombre oficial", datos);
        var comentario = new ComentarioRequest();
        comentario.setContenido("Respuesta QA");
        comentario.setAutorNombre("Comentarista");
        foro.agregarComentario(publicacion.getId(), "comentario@example.test", "Otro nombre oficial", comentario);
        var detalle = json.writeValueAsString(foro.buscar(publicacion.getId()));
        var listado = json.writeValueAsString(foro.listar());
        for (String cuerpo : new String[] {detalle, listado}) {
            assertTrue(cuerpo.contains("Respuesta QA"));
            assertTrue(cuerpo.contains("Nombre oficial"));
            assertFalse(cuerpo.contains("Comentarista"));
            assertFalse(cuerpo.contains("autorCorreo"));
            assertFalse(cuerpo.contains("@example.test"));
        }
    }
}
