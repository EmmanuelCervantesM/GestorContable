package mx.com.rocketnegocios.util;

import java.util.regex.Pattern;

/**
 * N6: validaciones del alta de trabajadores que pide el formulario VBA del {@code .xlsm} del
 * cliente (módulos {@code Validaciones} y {@code Registrar}) y que la carga masiva no revisaba.
 */
public final class AltaTrabajador {

    private static final Pattern CODIGO_POSTAL = Pattern.compile("\\d{5}");
    private static final Pattern IMPORTE = Pattern.compile("\\d+(\\.\\d{1,2})?");
    private static final Pattern CORREO = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    private AltaTrabajador() {
    }

    /** Código postal de 5 dígitos. */
    public static boolean codigoPostalValido(String codigoPostal) {
        return codigoPostal != null && CODIGO_POSTAL.matcher(codigoPostal).matches();
    }

    /**
     * Completa con ceros a la izquierda un código postal de 1 a 4 dígitos: si la celda de Excel es
     * numérica, 06600 llega como 6600. Cualquier otro valor se regresa igual.
     */
    public static String completarCodigoPostal(String codigoPostal) {
        if (codigoPostal == null || !codigoPostal.matches("\\d{1,4}")) {
            return codigoPostal;
        }
        return "00000".substring(codigoPostal.length()) + codigoPostal;
    }

    /** Salario sin separador de miles, no negativo y con 2 decimales como máximo. */
    public static boolean importeValido(String importe) {
        return importe != null && IMPORTE.matcher(importe).matches();
    }

    /** Correo con usuario, arroba y dominio con extensión. */
    public static boolean correoValido(String correo) {
        return correo != null && CORREO.matcher(correo).matches();
    }
}
