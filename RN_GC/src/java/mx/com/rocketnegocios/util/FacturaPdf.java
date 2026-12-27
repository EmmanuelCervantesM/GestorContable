package mx.com.rocketnegocios.util;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Datos del XML timbrado de una factura o traslado que la plantilla no tiene en su propio campo. */
public final class FacturaPdf {

    private static final String NS_LOCALES = "http://www.sat.gob.mx/implocal";

    private FacturaPdf() {
    }

    /**
     * Condiciones de pago, CFDI relacionados (si es más de uno: el primero ya va en el encabezado) e impuestos
     * locales, un renglón por dato; {@code null} si no hay ninguno.
     */
    public static String detalle(String xml) {
        Document doc = ReglasNomina.leer(xml);
        if (doc == null) {
            return null;
        }
        StringBuilder texto = new StringBuilder();
        String condiciones = doc.getDocumentElement().getAttribute("CondicionesDePago");
        if (!condiciones.isEmpty()) {
            PagoPdf.renglon(texto, "Condiciones de pago: " + condiciones);
        }
        NodeList relacionados = doc.getElementsByTagNameNS(RespuestaPac.NS_CFDI, "CfdiRelacionado");
        if (relacionados.getLength() > 1) {
            for (int i = 0; i < relacionados.getLength(); i++) {
                PagoPdf.renglon(texto, PagoPdf.relacionado((Element) relacionados.item(i)));
            }
        }
        locales(texto, doc, "RetencionesLocales", "Retención local", "ImpLocRetenido", "TasadeRetencion");
        locales(texto, doc, "TrasladosLocales", "Traslado local", "ImpLocTrasladado", "TasadeTraslado");
        return texto.length() == 0 ? null : texto.toString();
    }

    private static void locales(StringBuilder texto, Document doc, String nodo, String etiqueta, String nombre, String tasa) {
        NodeList impuestos = doc.getElementsByTagNameNS(NS_LOCALES, nodo);
        for (int i = 0; i < impuestos.getLength(); i++) {
            Element impuesto = (Element) impuestos.item(i);
            PagoPdf.renglon(texto, etiqueta + " " + impuesto.getAttribute(nombre) + " - Tasa: " + impuesto.getAttribute(tasa)
                    + " % - Importe: " + PagoPdf.importe(impuesto.getAttribute("Importe")));
        }
    }
}
