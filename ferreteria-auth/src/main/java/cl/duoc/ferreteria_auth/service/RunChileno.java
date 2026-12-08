package cl.duoc.ferreteria_auth.service;

import cl.duoc.ferreteria_auth.exception.ReglaNegocioException;
import java.util.Locale;

final class RunChileno {
    private RunChileno() {}

    static String normalizar(String original) {
        String valor = original.strip().toUpperCase(Locale.ROOT);
        if (!valor.matches("(?:[1-9][0-9]{0,7}|[1-9][0-9]?\\.[0-9]{3}\\.[0-9]{3}|[1-9][0-9]{0,2}\\.[0-9]{3})-?[0-9K]")) {
            throw new ReglaNegocioException("Ingresa un RUN válido");
        }
        String limpio = valor.replace(".", "").replace("-", "");
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        int suma = 0;
        for (int i = cuerpo.length() - 1, factor = 2; i >= 0; i--, factor = factor == 7 ? 2 : factor + 1) {
            suma += (cuerpo.charAt(i) - '0') * factor;
        }
        int resto = 11 - suma % 11;
        char verificador = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
        if (verificador != limpio.charAt(limpio.length() - 1)) {
            throw new ReglaNegocioException("El dígito verificador del RUN no coincide");
        }
        return cuerpo + "-" + verificador;
    }
}
