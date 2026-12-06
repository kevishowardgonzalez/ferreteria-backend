package cl.duoc.ferreteria_boletas.service;

import cl.duoc.ferreteria_boletas.exception.ReglaNegocioException;

final class CalculoBoleta {
    private CalculoBoleta() {}

    static int subtotal(int precio, int cantidad) {
        return importeEntero((long) precio * cantidad);
    }

    static int sumar(int total, int subtotal) {
        return importeEntero((long) total + subtotal);
    }

    static int neto(int total) {
        // El total incluye IVA de 19 %. Redondeo al peso más cercano.
        return (int) ((total * 100L + 59) / 119);
    }

    private static int importeEntero(long importe) {
        if (importe < 0 || importe > Integer.MAX_VALUE) {
            throw new ReglaNegocioException("El importe supera el rango permitido en pesos enteros");
        }
        return (int) importe;
    }
}
