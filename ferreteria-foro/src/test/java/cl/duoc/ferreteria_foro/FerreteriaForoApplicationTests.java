package cl.duoc.ferreteria_foro;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import cl.duoc.ferreteria_foro.dto.PublicacionRequest;
import cl.duoc.ferreteria_foro.dto.ComentarioRequest;
import cl.duoc.ferreteria_foro.service.ForoService;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FerreteriaForoApplicationTests {

	@Test
	void contextLoads() {
	}

    @Autowired ForoService foro;
    @Autowired JsonMapper json;

    @Test
    void lasLecturasIncluyenComentariosSinExponerCorreos() {
        var datos = new PublicacionRequest();
        datos.setTitulo("Consulta QA");
        datos.setContenido("Contenido");
        datos.setAutorNombre("Autora");
        var publicacion = foro.crearPublicacion("autora@example.test", datos);
        var comentario = new ComentarioRequest();
        comentario.setContenido("Respuesta QA");
        comentario.setAutorNombre("Comentarista");
        foro.agregarComentario(publicacion.getId(), "comentario@example.test", comentario);
        var detalle = json.writeValueAsString(foro.buscar(publicacion.getId()));
        var listado = json.writeValueAsString(foro.listar());
        for (String cuerpo : new String[] {detalle, listado}) {
            assertTrue(cuerpo.contains("Respuesta QA"));
            assertFalse(cuerpo.contains("autorCorreo"));
            assertFalse(cuerpo.contains("@example.test"));
        }
    }
}
