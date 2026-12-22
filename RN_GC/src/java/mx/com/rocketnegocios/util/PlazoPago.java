package mx.com.rocketnegocios.util;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * Plazo del CFDI de pago: a más tardar el quinto día natural del mes siguiente al cobro (guía de llenado del
 * complemento para recepción de pagos).
 */
public final class PlazoPago {

    private static final int DIA_LIMITE = 5;

    private PlazoPago() {
    }

    static LocalDate limite(LocalDate cobro) {
        return YearMonth.from(cobro).plusMonths(1).atDay(DIA_LIMITE);
    }

    /** Aviso si el cobro es de un mes anterior; null si es de este mes. No impide timbrar. */
    public static String aviso(LocalDate cobro, LocalDate hoy) {
        if (cobro == null || !YearMonth.from(cobro).isBefore(YearMonth.from(hoy))) {
            return null;
        }
        LocalDate limite = limite(cobro);
        String fecha = limite.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return "El cobro es de un mes anterior. El CFDI de pago se emite a más tardar el día " + DIA_LIMITE
                + " del mes siguiente al cobro: el límite " + (hoy.isAfter(limite) ? "fue" : "es") + " el " + fecha + ".";
    }
}
