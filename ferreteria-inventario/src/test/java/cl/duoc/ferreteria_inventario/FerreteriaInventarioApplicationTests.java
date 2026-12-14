package cl.duoc.ferreteria_inventario;

import cl.duoc.ferreteria_inventario.model.InventarioItem;
import cl.duoc.ferreteria_inventario.repository.InventarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FerreteriaInventarioApplicationTests {

	@Autowired
	InventarioRepository inventarioRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void inventarioInicialNoReservaElIdDelPrimerProductoNuevo() {
		assertThat(inventarioRepository.findAll())
				.extracting(InventarioItem::getProductoId)
				.containsExactlyInAnyOrder(1L, 2L, 3L);
	}

}
