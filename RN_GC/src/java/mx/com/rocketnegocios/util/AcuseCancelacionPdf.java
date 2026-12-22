package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Representación impresa del acuse de cancelación, con los datos de los acuses que entrega el portal del SAT.
 * Fecha, folio, estatus y sello salen del XML del acuse. El XML no trae el motivo, el folio que sustituye ni
 * la serie del CSD: esos se guardan al pedir la cancelación. Un dato que no se tiene no sale.
 */
public final class AcuseCancelacionPdf {

    private AcuseCancelacionPdf() {
    }

    /** Título según el estado del CFDI: el SAT distingue el acuse de la solicitud del acuse final. */
    static String titulo(RnGcCfdisTbl cfdi) {
        return "Cancelado".equals(cfdi.getEstatus()) ? "Acuse de cancelación de CFDI"
                : "Acuse de solicitud de cancelación de CFDI";
    }

    /** Etiquetas y valores en el orden del impreso, sin los vacíos. */
    static Map<String, String> datos(RnGcAcusesCancelacionTbl acuse, RnGcCfdisTbl cfdi) throws Exception {
        Element raiz = leer(acuse.getAcuseXml());
        Map<String, String> datos = new LinkedHashMap<>();
        poner(datos, "Folio fiscal:", texto(raiz, "UUID").toUpperCase());
        poner(datos, "RFC emisor:", raiz.getAttribute("RfcEmisor"));
        poner(datos, "RFC receptor:", cfdi.getRfcReceptor());
        poner(datos, "Estado CFDI:", cfdi.getEstatus());
        poner(datos, "Estado cancelación:", cfdi.getEstatusCancelacion());
        poner(datos, "Estatus de proceso de cancelación:", estatus(texto(raiz, "EstatusUUID")));
        poner(datos, "Motivo de cancelación:", CancelacionCfdi.descripcionMotivo(acuse.getMotivo()));
        poner(datos, "CFDI que reemplaza:", acuse.getFolioSustitucion());
        poner(datos, "Número de serie de la e.firma o CSD:", acuse.getNumeroCertificado());
        poner(datos, "Fecha y hora de solicitud:", fecha(raiz.getAttribute("Fecha")));
        String sello = texto(raiz, "SignatureValue");
        poner(datos, "Sello digital SAT:", sello.isEmpty() ? texto(raiz, "Signature") : sello);
        return datos;
    }

    /** @param logo imagen del emisor, o {@code null} para dejar el espacio en blanco */
    public static byte[] generar(RnGcAcusesCancelacionTbl acuse, RnGcCfdisTbl cfdi, byte[] logo, InputStream jasper)
            throws Exception {
        if (jasper == null) {
            throw new JRException("No se encontró el reporte acuseCancelacionSat.jasper");
        }
        List<Map<String, ?>> filas = new ArrayList<>();
        for (Map.Entry<String, String> dato : datos(acuse, cfdi).entrySet()) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("etiqueta", dato.getKey());
            fila.put("valor", dato.getValue());
            filas.add(fila);
        }
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("titulo", titulo(cfdi));
        parametros.put("Logo", logo == null || logo.length == 0 ? null : new ByteArrayInputStream(logo));
        return JasperExportManager.exportReportToPdf(
                JasperFillManager.fillReport(jasper, parametros, new JRMapCollectionDataSource(filas)));
    }

    /** Significado de EstatusUUID: 201 como lo imprime el SAT; 202 como lo describe el PAC. */
    private static String estatus(String codigo) {
        switch (codigo) {
            case "201":
                return "Solicitud de cancelación recibida";
            case "202":
                return "Folio fiscal previamente cancelado";
            default:
                return codigo;
        }
    }

    /** {@code 2026-12-22T02:58:07.4825112} como {@code 22/12/2026 02:58:07}, igual que en los acuses del SAT. */
    private static String fecha(String iso) {
        return iso.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")
                ? iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4) + " " + iso.substring(11, 19) : iso;
    }

    private static void poner(Map<String, String> datos, String etiqueta, String valor) {
        if (valor != null && !valor.trim().isEmpty()) {
            datos.put(etiqueta, valor.trim());
        }
    }

    /** Texto del primer elemento con ese nombre, sin importar el espacio de nombres. */
    private static String texto(Element raiz, String nombre) {
        NodeList nodos = raiz.getElementsByTagNameNS("*", nombre);
        Node nodo = nodos.item(0);
        return nodo == null ? "" : nodo.getTextContent().trim();
    }

    private static Element leer(byte[] xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(
                new ByteArrayInputStream(new String(xml, StandardCharsets.UTF_8).trim().getBytes(StandardCharsets.UTF_8)));
        return doc.getDocumentElement();
    }
}
