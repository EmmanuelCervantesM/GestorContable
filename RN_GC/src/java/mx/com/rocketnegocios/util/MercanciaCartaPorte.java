package mx.com.rocketnegocios.util;

/**
 * Reglas de la mercancía en el complemento Carta Porte 3.1.
 *
 * <p>MaterialPeligroso: según el catálogo c_ClaveProdServCP, si la clave no es de material
 * peligroso el atributo no debe existir; si lo es, va «Sí» con su CveMaterialPeligroso y Embalaje.
 * El producto lo marca en su campo {@code peligroso} ("1" = sí, "0" o vacío = no).</p>
 */
public final class MercanciaCartaPorte {

    private MercanciaCartaPorte() {
    }

    /** Valor del atributo MaterialPeligroso, o null si no se debe escribir. */
    public static String materialPeligroso(String peligrosoProducto) {
        return "1".equals(peligrosoProducto) ? "Sí" : null;
    }
}
