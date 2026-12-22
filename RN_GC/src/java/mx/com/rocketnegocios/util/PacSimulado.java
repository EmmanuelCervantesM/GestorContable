package mx.com.rocketnegocios.util;

import com.sefactura.pac.client.RespuestaTimbrado;
import com.sefactura.pac.client.Sefactura;
import java.io.ByteArrayInputStream;
import java.io.StringWriter;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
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

    /**
     * Cliente del PAC para timbrar, o {@code null} con el simulado activo: el constructor de
     * {@link Sefactura} ya se conecta al WSDL del PAC, y con el simulado no hace falta.
     */
    public static Sefactura clienteParaTimbrar() {
        return activo() || ConfigPac.soapPropio() ? null : ConfigPac.cliente();
    }

    /** Si el fallo fue antes de conectar con el PAC: el XML no salió y se puede reintentar. */
    public static boolean sinConexion(Throwable fallo) {
        for (Throwable t = fallo; t != null; t = t.getCause()) {
            if (t instanceof java.net.ConnectException || t instanceof java.net.UnknownHostException) {
                return true;
            }
        }
        return false;
    }

    /**
     * Manda el XML sellado al PAC, o al PAC simulado si está activa la propiedad {@value #PROPIEDAD}.
     * Todas las pantallas que timbran pasan por aquí, para que el simulado las cubra a todas.
     */
    public static RespuestaTimbrado pedirTimbre(Sefactura sf, String xmlSellado) throws Exception {
        if (activo()) {
            Logger.getLogger(PacSimulado.class.getName()).log(Level.WARNING,
                    "PAC SIMULADO ({0}): el timbre no es real", escenario());
            return timbrar(xmlSellado);
        }
        if (ConfigPac.soapPropio()) {
            return ClienteSoapSefactura.timbrar(ConfigPac.url(), ConfigPac.usuario(), ConfigPac.clave(), xmlSellado);
        }
        return sf.timbrado(sinDeclaracionXml(xmlSellado));
    }

    /** El XML llegó o pudo llegar al PAC, pero no regresó la respuesta: no se sabe si timbró. */
    public static final class SinRespuestaException extends Exception {

        SinRespuestaException(Exception causa) {
            super("el PAC no respondió (" + causa.getMessage() + ")", causa);
        }
    }

    /**
     * R5: pide el timbre y, si el PAC no responde, reenvía una vez el mismo XML sellado. Si ya lo había
     * timbrado, regresa el mismo timbre y no lo cobra (F1).
     *
     * @throws SinRespuestaException si tampoco respondió y el XML pudo haber llegado
     * @throws Exception la falla de conexión, si es seguro que el XML nunca salió
     */
    public static RespuestaTimbrado pedirTimbreConReenvio(Sefactura sf, String xmlSellado) throws Exception {
        try {
            return pedirTimbre(sf, xmlSellado);
        } catch (Exception primera) {
            Logger.getLogger(PacSimulado.class.getName()).log(Level.WARNING,
                    "El PAC no respondió; se reenvía el mismo XML sellado", primera);
            try {
                return pedirTimbre(sf, xmlSellado);
            } catch (Exception segunda) {
                if (sinConexion(primera) && sinConexion(segunda)) {
                    throw segunda;
                }
                throw new SinRespuestaException(segunda);
            }
        }
    }

    /**
     * Quita la declaración {@code <?xml ...?>} (y un BOM previo) del XML sellado: SeFactura pide que
     * el CFDI dentro del SOAP empiece directo en {@code <cfdi:Comprobante>}. La declaración no forma
     * parte de la cadena original, así que el sello no cambia.
     */
    public static String sinDeclaracionXml(String xml) {
        if (xml == null) {
            return null;
        }
        String limpio = xml.startsWith("﻿") ? xml.substring(1) : xml;
        if (limpio.startsWith("<?xml")) {
            int fin = limpio.indexOf("?>");
            if (fin >= 0) {
                limpio = limpio.substring(fin + 2);
            }
        }
        return limpio.trim();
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
                rt.setResultado("307 - El CFDI contiene un timbre previo (SIMULADO)");
                return rt;
            default:
                // Rechazos que SeFactura ya dio en pruebas: el simulado responde igual en vez de timbrar
                String rechazo = ReglasPacSimulado.rechazo(xmlSellado);
                if (rechazo != null) {
                    rt.setResultado(rechazo);
                    return rt;
                }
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

    /** Responde como {@code obtenerAcuseCancelacion}: el acuse, o {@code null} si el escenario es {@code error}. */
    public static String obtenerAcuse(String rfcEmisor, String uuid) throws Exception {
        if ("sinRespuesta".equals(escenario())) {
            throw new SocketTimeoutException("SIMULADO: el PAC no respondió en 60 s");
        }
        return "error".equals(escenario()) ? null : CancelacionCfdi.limpiarAcuse(acuse(uuid, "", "", rfcEmisor, "201"));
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
