package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Nodo {@code nomina12:EntidadSNCF} del recibo de nómina. Según la guía de llenado de nómina 1.2,
 * solo aplica a entidades federativas, municipios, organismos autónomos y paraestatales adheridos
 * al Sistema Nacional de Coordinación Fiscal (el PAC lo revisa contra la marca del RFC emisor:
 * NOM45 y NOM46). Con origen IM (ingresos mixtos) lleva MontoRecursoPropio (NOM48); con otro origen,
 * no (NOM49).
 */
public final class EntidadSncfNomina {

    public static final String MIXTOS = "IM";

    private EntidadSncfNomina() {
    }

    /**
     * Mensaje si el recibo de una cuenta de gobierno no se puede armar; {@code null} si está bien o si
     * la cuenta no es de gobierno. El tope de NOM50 lo revisa {@link ReglasNomina} sobre el XML.
     */
    public static String error(boolean gobierno, String claveOrigen, BigDecimal montoRecursoPropio) {
        if (!gobierno) {
            return null;
        }
        if (claveOrigen == null || claveOrigen.trim().isEmpty()) {
            return "La cuenta es de gobierno (adherida al SNCF): la nómina debe tener el origen del recurso.";
        }
        if (MIXTOS.equals(claveOrigen.trim())
                && (montoRecursoPropio == null || montoRecursoPropio.signum() <= 0)) {
            return "NOM48: con origen del recurso IM (ingresos mixtos) el recibo debe llevar el monto del recurso propio.";
        }
        return null;
    }

    /** Agrega EntidadSNCF como primer hijo del Emisor de nómina; si la cuenta no es de gobierno, nada. */
    public static void escribir(Document doc, Element emisorNomina, boolean gobierno, String claveOrigen,
            BigDecimal montoRecursoPropio) {
        if (!gobierno || claveOrigen == null || claveOrigen.trim().isEmpty()) {
            return;
        }
        Element entidad = doc.createElement("nomina12:EntidadSNCF");
        entidad.setAttribute("OrigenRecurso", claveOrigen.trim());
        if (MIXTOS.equals(claveOrigen.trim()) && montoRecursoPropio != null) {
            entidad.setAttribute("MontoRecursoPropio", montoRecursoPropio.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
        emisorNomina.insertBefore(entidad, emisorNomina.getFirstChild());
    }
}
