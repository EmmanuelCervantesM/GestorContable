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

    /**
     * Opción de la lista de lugares de expedición: «06060 - descripción». Las pantallas
     * toman el valor con {@code substring(0,5)}, así que el CP siempre va con 5 dígitos.
     */
    public static String opcion(int codigoPostal, Object descripcion) {
        return formatear(codigoPostal) + " - " + descripcion;
    }

    /**
     * Opción del código postal de la cuenta, que es su domicilio fiscal: «36257 - Sucursal (domicilio
     * fiscal)», o «64000 - Domicilio fiscal» si la cuenta no tiene tipo. Así se distingue de las
     * direcciones de sucursal de la misma lista aunque la cuenta también esté marcada como «Sucursal».
     */
    public static String opcionDomicilioFiscal(int codigoPostal, String tipo) {
        if (tipo == null || tipo.trim().isEmpty()) {
            return opcion(codigoPostal, "Domicilio fiscal");
        }
        return opcion(codigoPostal, tipo.trim() + " (domicilio fiscal)");
    }

    /** {@code true} si cabe en 5 dígitos y está en el rango del catálogo (01000 a 99999). */
    public static boolean esValido(int codigoPostal) {
        return codigoPostal >= MINIMO && codigoPostal <= MAXIMO;
    }
}
