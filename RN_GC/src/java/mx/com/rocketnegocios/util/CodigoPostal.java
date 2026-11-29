package mx.com.rocketnegocios.util;

/**
 * Código postal guardado como número entero. El catálogo c_CodigoPostal del SAT
 * usa 5 dígitos con ceros a la izquierda (por ejemplo, 06060 en la CDMX), así
 * que al escribirlo en el CFDI o validarlo no se puede usar el entero tal cual.
 */
public final class CodigoPostal {

    /** Menor código postal del catálogo del SAT (01000). */
    private static final int MINIMO = 1000;
    private static final int MAXIMO = 99999;

    private CodigoPostal() {
    }

    /** El código postal con 5 dígitos, como lo pide el CFDI. */
    public static String formatear(int codigoPostal) {
        return String.format("%05d", codigoPostal);
    }

    /** {@code true} si cabe en 5 dígitos y está en el rango del catálogo (01000 a 99999). */
    public static boolean esValido(int codigoPostal) {
        return codigoPostal >= MINIMO && codigoPostal <= MAXIMO;
    }
}
