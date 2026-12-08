package mx.com.rocketnegocios.util;

/**
 * Atributo Concepto de Percepcion, Deduccion y OtroPago del XML de nómina. nomina12.xsd lo pide con
 * el patrón {@code [^|]{1,100}}. Las filas que se agregan en el diálogo de edición del recibo no
 * traen concepto: en ese caso va la descripción del catálogo SAT de la clave.
 */
public final class ConceptoNomina {

    private static final int MAXIMO = 100;

    private ConceptoNomina() {
    }

    /** El concepto capturado o, si no hay, la descripción del catálogo; sin «|» y de hasta 100 caracteres. */
    public static String concepto(String capturado, String descripcionCatalogo) {
        String texto = capturado == null || capturado.trim().isEmpty() ? descripcionCatalogo : capturado;
        texto = texto == null ? "" : texto.replace('|', ' ').trim();
        return texto.length() > MAXIMO ? texto.substring(0, MAXIMO) : texto;
    }
}
