package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.NodeList;

/**
 * Datos del complemento de pago que la plantilla no tiene en su propio campo. La regla 2.7.1.7,
 * fracción VIII, de la RMF pide que el impreso lleve la totalidad de los datos del complemento.
 */
public final class PagoPdf {

    static final String NS_PAGO = "http://www.sat.gob.mx/Pagos20";

    private PagoPdf() {
    }

    /**
     * Residencia fiscal del receptor extranjero, CFDI relacionados, totales, número de operación e impuestos de cada documento, un renglón por
     * dato, leídos del XML timbrado. Regresa {@code null} si no hay XML o no trae el complemento.
     */
    public static String detalle(String xml) {
        if (xml == null || xml.trim().isEmpty()) {
            return null;
        }
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
        NodeList totales = doc.getElementsByTagNameNS(NS_PAGO, "Totales");
        if (totales.getLength() == 0) {
            return null;
        }
        StringBuilder texto = new StringBuilder();
        Element receptor = (Element) doc.getElementsByTagNameNS(RespuestaPac.NS_CFDI, "Receptor").item(0);
        if (receptor != null && !receptor.getAttribute("ResidenciaFiscal").isEmpty()) {
            String registro = receptor.getAttribute("NumRegIdTrib");
            renglon(texto, "Residencia fiscal: " + receptor.getAttribute("ResidenciaFiscal")
                    + (registro.isEmpty() ? "" : ", registro fiscal: " + registro));
        }
        NodeList relacionados = doc.getElementsByTagNameNS(RespuestaPac.NS_CFDI, "CfdiRelacionado");
        for (int i = 0; i < relacionados.getLength(); i++) {
            Element relacionado = (Element) relacionados.item(i);
            renglon(texto, relacionado(relacionado));
        }
        siHay(texto, "Moneda del comprobante: ", doc.getDocumentElement().getAttribute("Moneda"));
        NamedNodeMap atributos = totales.item(0).getAttributes();
        for (int i = 0; i < atributos.getLength(); i++) {
            String nombre = atributos.item(i).getNodeName();
            if (!nombre.startsWith("xmlns")) {
                renglon(texto, etiquetaTotal(nombre) + ": " + importe(atributos.item(i).getNodeValue()));
            }
        }
        NodeList pagos = doc.getElementsByTagNameNS(NS_PAGO, "Pago");
        for (int i = 0; i < pagos.getLength(); i++) {
            Element pago = (Element) pagos.item(i);
            siHay(texto, "Número de operación: ", pago.getAttribute("NumOperacion"));
            siHay(texto, "Tipo de cadena de pago: ", pago.getAttribute("TipoCadPago"));
            siHay(texto, "Certificado de pago: ", pago.getAttribute("CertPago"));
            siHay(texto, "Cadena de pago: ", pago.getAttribute("CadPago"));
            siHay(texto, "Sello de pago: ", pago.getAttribute("SelloPago"));
        }
        NodeList documentos = doc.getElementsByTagNameNS(NS_PAGO, "DoctoRelacionado");
        for (int i = 0; i < documentos.getLength(); i++) {
            Element documento = (Element) documentos.item(i);
            renglon(texto, "Documento " + documento.getAttribute("IdDocumento") + " - Equivalencia: " + documento.getAttribute("EquivalenciaDR"));
            impuestos(texto, documento, "TrasladoDR", "Traslado");
            impuestos(texto, documento, "RetencionDR", "Retención");
        }
        return texto.toString();
    }

    /** Cuentas del pago tal como van en el XML timbrado; lo que se capturó y no se timbró no se imprime. */
    public static void ponerCuentas(Map<String, Object> parametros, String xml) {
        Document doc = ReglasNomina.leer(xml);
        Element pago = doc == null ? null : (Element) doc.getElementsByTagNameNS(NS_PAGO, "Pago").item(0);
        if (pago == null) {
            return;
        }
        parametros.put("RFCEmisorCuentaOrdenante", pago.getAttribute("RfcEmisorCtaOrd"));
        parametros.put("NombreBancoCuentaOrdenante", pago.getAttribute("NomBancoOrdExt"));
        parametros.put("NumeroCuentaOrdenante", pago.getAttribute("CtaOrdenante"));
        parametros.put("RFCEmisorCuentaBeneficiario", pago.getAttribute("RfcEmisorCtaBen"));
        parametros.put("NumeroCuentaBeneficiario", pago.getAttribute("CtaBeneficiario"));
    }

    private static void impuestos(StringBuilder texto, Element documento, String nodo, String etiqueta) {
        NodeList impuestos = documento.getElementsByTagNameNS(NS_PAGO, nodo);
        for (int i = 0; i < impuestos.getLength(); i++) {
            Element impuesto = (Element) impuestos.item(i);
            String renglon = "    " + etiqueta + " " + ImpuestosPago20.nombreImpuesto(impuesto.getAttribute("ImpuestoDR"))
                    + " - Base: " + importe(impuesto.getAttribute("BaseDR")) + " - " + impuesto.getAttribute("TipoFactorDR");
            // El exento no lleva tasa ni importe
            if (!impuesto.getAttribute("TasaOCuotaDR").isEmpty()) {
                renglon += " " + impuesto.getAttribute("TasaOCuotaDR") + " - Importe: " + importe(impuesto.getAttribute("ImporteDR"));
            }
            renglon(texto, renglon);
        }
    }

    /** «TotalTrasladosBaseIVA16» se imprime «Total Traslados Base IVA 16». */
    private static String etiquetaTotal(String atributo) {
        return atributo.replaceAll("(?<=[a-z])(?=[A-Z])", " ").replaceAll("(?<=IVA)(?=[0-9E])", " ");
    }

    static String relacionado(Element relacionado) {
        return "CFDI relacionado (" + ((Element) relacionado.getParentNode()).getAttribute("TipoRelacion") + "): "
                + relacionado.getAttribute("UUID");
    }

    private static void siHay(StringBuilder texto, String etiqueta, String valor) {
        if (!valor.isEmpty()) {
            renglon(texto, etiqueta + valor);
        }
    }

    static String importe(String valor) {
        return "$ " + new DecimalFormat("#,##0.00####", DecimalFormatSymbols.getInstance(Locale.US)).format(new BigDecimal(valor));
    }

    static void renglon(StringBuilder texto, String renglon) {
        texto.append(texto.length() == 0 ? "" : "\n").append(renglon);
    }
}
