package mx.com.rocketnegocios.util;

import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Recibo de nómina que sustituye a otro con errores. La guía de llenado pide timbrar primero el recibo
 * correcto con {@code CfdiRelacionados}, TipoRelacion 04 y el UUID del anterior; después se cancela el
 * anterior con motivo 01 y el UUID del nuevo.
 */
public final class SustitucionNomina {

    private static final String TIPO_RELACION = "04";
    private static final String NS_CFDI = "http://www.sat.gob.mx/cfd/4";

    private SustitucionNomina() {
    }

    /**
     * Revisa el recibo anterior antes de guardarlo.
     *
     * @param uuid UUID que escribió el usuario; vacío si el recibo no sustituye a otro
     * @param anterior CFDI con ese UUID, o {@code null} si no existe
     * @param cuentaId cuenta que emite
     * @param rfcTrabajador RFC del trabajador del recibo nuevo
     * @return el mensaje para el usuario, o {@code null} si está bien
     */
    public static String revisar(String uuid, RnGcCfdisTbl anterior, int cuentaId, String rfcTrabajador) {
        if (uuid == null || uuid.trim().isEmpty()) {
            return null;
        }
        if (!CancelacionCfdi.esUuid(uuid)) {
            return "El UUID del recibo que sustituye no tiene el formato correcto.";
        }
        if (anterior == null || anterior.getCreadoPor() != cuentaId || !"N".equals(anterior.getTipoComprobante())) {
            return "No hay un recibo de nómina timbrado en la cuenta con el UUID " + uuid.trim() + ".";
        }
        if (anterior.getRfcReceptor() != null && rfcTrabajador != null
                && !anterior.getRfcReceptor().trim().equalsIgnoreCase(rfcTrabajador.trim())) {
            return "El recibo que sustituye es de otro trabajador.";
        }
        return null;
    }

    /** Agrega el nodo antes del Emisor. Sin UUID no agrega nada. */
    public static void agregar(Document doc, Element comprobante, String uuid) {
        if (uuid == null || uuid.trim().isEmpty()) {
            return;
        }
        Element relacionados = doc.createElementNS(NS_CFDI, "cfdi:CfdiRelacionados");
        relacionados.setAttribute("TipoRelacion", TIPO_RELACION);
        Element relacionado = doc.createElementNS(NS_CFDI, "cfdi:CfdiRelacionado");
        relacionado.setAttribute("UUID", uuid.trim());
        relacionados.appendChild(relacionado);
        comprobante.appendChild(relacionados);
    }
}
