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
