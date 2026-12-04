package mx.com.rocketnegocios.util;

import org.w3c.dom.Element;

/**
 * Serie del comprobante de nómina. El atributo {@code Serie} es opcional en el CFDI 4.0: si el
 * usuario eligió una serie, va en el XML y en el PDF; si no, no aparece en ninguno de los dos.
 */
public final class SerieComprobante {

    /** Lo que regresa {@code RnGcCfdisTbl.getSerie()} cuando la serie es null. */
    private static final String SIN_SERIE = "-";

    private SerieComprobante() {
    }

    /** La serie que se usa, o {@code null} si no hay (vacía, en blanco o el «-» de la entidad). */
    public static String efectiva(String serie) {
        if (serie == null) {
            return null;
        }
        String limpia = serie.trim();
        return limpia.isEmpty() || SIN_SERIE.equals(limpia) ? null : limpia;
    }

    /** Pone la serie en el nodo Comprobante o le quita el atributo si no hay serie. */
    public static void aplicar(Element comprobante, String serie) {
        String valor = efectiva(serie);
        if (valor == null) {
            comprobante.removeAttribute("Serie");
        } else {
            comprobante.setAttribute("Serie", valor);
        }
    }
}
