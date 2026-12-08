package mx.com.rocketnegocios.util;

import com.sefactura.pac.client.RespuestaTimbrado;
import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * PAC simulado para probar el timbrado de nómina sin SeFactura (mientras el ambiente de pruebas
 * rechaza el CSD con CFDI40106). Recibe el XML sellado que arma el sistema, ya revisado con el XSD y
 * las reglas de nómina, y le agrega un {@code TimbreFiscalDigital} falso con un UUID nuevo: así corre
 * todo lo que sigue (QR, PDF, guardado, folio, timbres y correo).
 *
 * <p>Se activa solo con la propiedad del sistema {@code rn.gc.pac.simulado} (opción de la JVM en
 * GlassFish) con uno de estos escenarios: {@code exito}, {@code previo} (F1, «CFDI previamente
 * timbrado»), {@code sinTimbre} (R8), {@code sinRespuesta} (R5, tiempo agotado) o {@code error}
 * (rechazo del PAC). Sin la propiedad se usa el PAC real. Los timbres simulados no tienen validez:
 * el sello del SAT dice «SIMULADO» y el respuestaTimbrado del CFDI lo marca.
 */
public final class PacSimulado {

    public static final String PROPIEDAD = "rn.gc.pac.simulado";
    static final String NS_TFD = "http://www.sat.gob.mx/TimbreFiscalDigital";
    static final String NS_CFDI = "http://www.sat.gob.mx/cfd/4";

    private PacSimulado() {
    }

    /** Escenario configurado, o {@code null} si se usa el PAC real. */
    public static String escenario() {
        String v = System.getProperty(PROPIEDAD);
        return v == null || v.trim().isEmpty() ? null : v.trim();
    }

    public static boolean activo() {
        return escenario() != null;
    }

    /** Responde como el kit de SeFactura según el escenario. */
    public static RespuestaTimbrado timbrar(String xmlSellado) throws Exception {
        String escenario = escenario() == null ? "exito" : escenario();
        RespuestaTimbrado rt = new RespuestaTimbrado();
        switch (escenario) {
            case "sinRespuesta":
                throw new SocketTimeoutException("SIMULADO: el PAC no respondió en 60 s");
            case "sinTimbre":
                rt.setXml(xmlSellado);
                rt.setResultado("");
                return rt;
            case "error":
                rt.setResultado("301 - SIMULADO: el PAC rechazó el comprobante");
                return rt;
            case "previo":
                rt.setXml(conTimbre(xmlSellado));
                rt.setResultado("CFDI previamente timbrado (SIMULADO)");
                return rt;
            default:
                rt.setXml(conTimbre(xmlSellado));
                rt.setResultado("");
                return rt;
        }
    }

    /**
     * Responde como {@code cancelacion40} del kit de SeFactura según el escenario: con éxito, el acuse
     * del SAT con {@code EstatusUUID} 201; con {@code previo}, 202 (ya estaba cancelado); con
     * {@code error}, un código de rechazo; con {@code sinRespuesta}, tiempo agotado. El acuse lleva
     * el sello «SIMULADO» porque no tiene validez.
     */
    public static String cancelar(String uuid, String motivo, String folioSustitucion, String rfcEmisor) throws Exception {
        String escenario = escenario() == null ? "exito" : escenario();
        switch (escenario) {
            case "sinRespuesta":
                throw new SocketTimeoutException("SIMULADO: el PAC no respondió en 60 s");
            case "error":
                return "305 - SIMULADO: el PAC rechazó la cancelación";
            case "previo":
                return acuse(uuid, motivo, folioSustitucion, rfcEmisor, "202");
            default:
                return acuse(uuid, motivo, folioSustitucion, rfcEmisor, "201");
        }
    }

    private static String acuse(String uuid, String motivo, String folioSustitucion, String rfcEmisor, String estatus) {
        String folio = folioSustitucion == null || folioSustitucion.isEmpty()
                ? "" : " FolioSustitucion=\"" + escapar(folioSustitucion) + "\"";
        return "ACUSE: <?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Acuse xmlns=\"http://cancelacfd.sat.gob.mx\" Fecha=\""
                + new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date())
                + "\" RfcEmisor=\"" + escapar(rfcEmisor) + "\">"
                + "<Folios><UUID>" + escapar(uuid) + "</UUID><EstatusUUID>" + estatus + "</EstatusUUID>"
                + "<Motivo>" + escapar(motivo) + "</Motivo></Folios>"
                + "<Signature" + folio + ">SIMULADO</Signature></Acuse>";
    }

    private static String escapar(String valor) {
        return valor == null ? "" : valor.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
    }

    private static String conTimbre(String xmlSellado) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xmlSellado.getBytes(StandardCharsets.UTF_8)));
        Element comprobante = doc.getDocumentElement();
        NodeList complementos = comprobante.getElementsByTagNameNS(NS_CFDI, "Complemento");
        Element complemento;
        if (complementos.getLength() > 0) {
            complemento = (Element) complementos.item(0);
        } else {
            complemento = doc.createElementNS(NS_CFDI, "cfdi:Complemento");
            comprobante.appendChild(complemento);
        }
        Element tfd = doc.createElementNS(NS_TFD, "tfd:TimbreFiscalDigital");
        tfd.setAttribute("Version", "1.1");
        tfd.setAttribute("UUID", UUID.randomUUID().toString().toUpperCase());
        tfd.setAttribute("FechaTimbrado", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        tfd.setAttribute("RfcProvCertif", "AAA010101AAA");
        tfd.setAttribute("SelloCFD", comprobante.getAttribute("Sello"));
        tfd.setAttribute("NoCertificadoSAT", "00000000000000000000");
        tfd.setAttribute("SelloSAT", "SIMULADO");
        complemento.appendChild(tfd);
        javax.xml.transform.Transformer t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        StringWriter salida = new StringWriter();
        t.transform(new DOMSource(doc), new StreamResult(salida));
        return salida.toString();
    }
}
