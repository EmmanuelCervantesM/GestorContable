package mx.com.rocketnegocios.util;

/**
 * Número de pedimento de InformacionAduanera (Anexo 20, NumeroPedimento): año de validación, aduana, patente y número,
 * separados por dos espacios. Ejemplo de la guía de llenado: 10  47  3807  8003832.
 */
public final class Pedimento {

    private Pedimento() {
    }

    public static boolean estaVacio(String capturado) {
        return capturado == null || capturado.trim().isEmpty();
    }

    /** Con los dos espacios que pide el SAT, aunque se capture junto, con un espacio o con guiones; null si no son 15 dígitos. */
    public static String normalizar(String capturado) {
        if (estaVacio(capturado) || !capturado.matches("[0-9\\s-]+")) {
            return null;
        }
        String digitos = capturado.replaceAll("[^0-9]", "");
        return digitos.length() != 15 ? null : digitos.substring(0, 2) + "  " + digitos.substring(2, 4) + "  "
                + digitos.substring(4, 8) + "  " + digitos.substring(8);
    }

    /** Mensaje si el pedimento capturado no sirve; null si está vacío o es correcto. */
    public static String error(String capturado) {
        if (estaVacio(capturado) || normalizar(capturado) != null) {
            return null;
        }
        return "el número de pedimento «" + capturado.trim() + "» debe tener 15 dígitos: año (2), aduana (2), "
                + "patente (4) y número (7), por ejemplo 10 47 3807 8003832";
    }
}
