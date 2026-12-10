package com.practicas.api.util;

import java.util.Locale;

public final class RutUtil {
    private RutUtil() {
    }

    public static String normalizar(String rut) {
        return rut == null ? null : rut.replaceAll("[.\\-\\s]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean esValido(String rut) {
        return validarNormalizado(normalizar(rut));
    }

    public static String formatear(String rut) {
        String normalizado = normalizar(rut);
        if (!validarNormalizado(normalizado)) {
            throw new IllegalArgumentException("RUT inválido");
        }

        String cuerpo = normalizado.substring(0, normalizado.length() - 1);
        String cuerpoFormateado = cuerpo.replaceAll("\\B(?=(?:[0-9]{3})+(?![0-9]))", ".");
        return cuerpoFormateado + "-" + normalizado.charAt(normalizado.length() - 1);
    }

    private static boolean validarNormalizado(String rut) {
        if (rut == null || !rut.matches("[0-9]{7,8}[0-9K]")) {
            return false;
        }

        // El dígito verificador usa módulo 11, de derecha a izquierda.
        int suma = 0;
        int factor = 2;
        for (int i = rut.length() - 2; i >= 0; i--) {
            suma += (rut.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }

        int digito = 11 - suma % 11;
        char verificador = digito == 11 ? '0' : digito == 10 ? 'K' : (char) ('0' + digito);
        return rut.charAt(rut.length() - 1) == verificador;
    }
}
