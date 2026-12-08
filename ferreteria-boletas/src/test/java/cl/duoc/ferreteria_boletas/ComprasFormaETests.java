package cl.duoc.ferreteria_boletas;

import cl.duoc.ferreteria_boletas.controller.CuentaCorrienteController;
import cl.duoc.ferreteria_boletas.model.Entrega;
import cl.duoc.ferreteria_boletas.model.Pedido;
import cl.duoc.ferreteria_boletas.repository.PedidoRepository;
import cl.duoc.ferreteria_boletas.service.CuentaCorrienteService;
import cl.duoc.ferreteria_boletas.service.PedidosService;
import cl.duoc.ferreteria_boletas.service.RegistroCompra;
import cl.duoc.ferreteria_boletas.service.ValidarEntrega;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ComprasFormaETests {
    @Autowired RegistroCompra registro;
    @Autowired PedidosService pedidos;
    @Autowired PedidoRepository repositorio;
    @Autowired CuentaCorrienteService cuentas;
    @Autowired CuentaCorrienteController controlador;
    @Autowired JsonMapper json;

    @Test
    void emitePedidoYCargoUnaSolaVezYRestringeAnulacionConAbonos() {
        String correo = "cuenta-prueba@example.test";
        UUID id = UUID.randomUUID();
        var lineas = List.of(new RegistroCompra.Linea(1L, 0L, 2L, 2, "Martillo", 1500));
        cuentas.habilitar(correo, true);
        registro.iniciar(id, correo, Entrega.retiro(), Pedido.Pago.CUENTA_CORRIENTE);
        registro.preparar(id, "[]", correo, Pedido.Pago.CUENTA_CORRIENTE, lineas);
        assertTrue(registro.confirmar(id, correo, lineas, Entrega.retiro(), Pedido.Pago.CUENTA_CORRIENTE));
        assertFalse(registro.confirmar(id, correo, lineas, Entrega.retiro(), Pedido.Pago.CUENTA_CORRIENTE));
        Long boleta = repositorio.findById(id).orElseThrow().getBoletaId();
        assertEquals(3000, cuentas.resumen(correo).saldo());
        assertThrows(ResponseStatusException.class, () -> pedidos.avanzar(boleta, Pedido.Estado.ENTREGADO));
        pedidos.avanzar(boleta, Pedido.Estado.EN_PREPARACION);
        assertThrows(ResponseStatusException.class, () -> pedidos.avanzar(boleta, Pedido.Estado.EN_DESPACHO));
        pedidos.avanzar(boleta, Pedido.Estado.LISTO_PARA_RETIRO);
        UUID abono = UUID.randomUUID();
        registro.abonar(boleta, 1200, abono, "admin@example.test");
        registro.abonar(boleta, 1200, abono, "admin@example.test");
        assertEquals(1800, cuentas.resumen(correo).saldo());
        assertThrows(ResponseStatusException.class, () -> registro.abonar(boleta, 2000, UUID.randomUUID(), "admin@example.test"));
        assertThrows(ResponseStatusException.class, () -> registro.solicitarAnulacion(boleta));
    }

    @Test
    void elTitularVeSusMovimientosSinDatosInternosDelResponsable() {
        String correo = "titular-privado@example.test";
        var lineas = List.of(new RegistroCompra.Linea(2L, 0L, 3L, 1, "Llave", 1500));
        UUID id = UUID.randomUUID();
        cuentas.habilitar(correo, true);
        registro.iniciar(id, correo, Entrega.retiro(), Pedido.Pago.CUENTA_CORRIENTE);
        registro.preparar(id, "[]", correo, Pedido.Pago.CUENTA_CORRIENTE, lineas);
        registro.confirmar(id, correo, lineas, Entrega.retiro(), Pedido.Pago.CUENTA_CORRIENTE);
        Long boletaId = repositorio.findById(id).orElseThrow().getBoletaId();
        registro.abonar(boletaId, 500, UUID.randomUUID(), "admin@example.test");
        var titular = json.valueToTree(controlador.propia(new TestingAuthenticationToken(correo, null)));
        assertEquals(1000, titular.get("saldo").asInt());
        var abono = titular.get("movimientos").get(1);
        assertEquals(500, abono.get("importe").asInt());
        assertFalse(abono.has("responsable"));
        assertFalse(abono.has("referencia"));
        assertFalse(abono.has("correo"));
        assertEquals("admin@example.test", controlador.consultar(correo).movimientos().get(1).getResponsable());
    }

    @Test
    void normalizaDespachoYRechazaCoberturaInvalida() {
        var validacion = new ValidarEntrega("La Serena,Coquimbo");
        var entrega = validacion.normalizar(new Entrega(Entrega.Modalidad.DESPACHO_A_DOMICILIO, " Calle QA ", "1", "La Serena"));
        assertEquals("Calle QA", entrega.calle());
        assertDoesNotThrow(() -> validacion.comprobarCobertura(entrega));
        assertThrows(ResponseStatusException.class, () -> validacion.comprobarCobertura(
            new Entrega(Entrega.Modalidad.DESPACHO_A_DOMICILIO, "Calle QA", "1", "Fuera de cobertura")));
    }
}
