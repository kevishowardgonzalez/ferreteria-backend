package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculoBoletaTests {
    @Test
    void calculaElNetoAlPesoYConservaElTotal() {
        int total = CalculoBoleta.sumar(CalculoBoleta.subtotal(595, 2), 119);
        int neto = CalculoBoleta.neto(total);
        assertEquals(1309, total);
        assertEquals(1100, neto);
        assertEquals(209, total - neto);

        int maximo = Integer.MAX_VALUE;
        int netoEsperado = BigDecimal.valueOf(maximo)
                .divide(new BigDecimal("1.19"), 0, RoundingMode.HALF_UP).intValueExact();
        assertEquals(netoEsperado, CalculoBoleta.neto(maximo));
    }

    @Test
    void rechazaDesbordeDelSubtotalODelTotal() {
        assertThrows(ReglaNegocioException.class, () -> CalculoBoleta.subtotal(Integer.MAX_VALUE, 2));
        assertThrows(ReglaNegocioException.class, () -> CalculoBoleta.sumar(Integer.MAX_VALUE, 1));
    }
}
