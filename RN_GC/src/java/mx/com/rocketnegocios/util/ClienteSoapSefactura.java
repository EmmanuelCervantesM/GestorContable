package mx.com.rocketnegocios.util;

import com.sefactura.pac.client.RespuestaTimbrado;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Timbra en SeFactura sin su kit y recupera acuses de cancelación, que el kit no ofrece. Timbrado: arma el SOAP de {@code timbrado(cfdi, usuario, clave)} y lo manda
 * con un POST. El kit (JAX-WS) escapa {@code <} pero deja {@code >} tal cual dentro de
 * {@code <cfdi>}, y el PAC pidió escaparlo también, como en su ejemplo. Aquí se escapan
 * {@code & < > "} y el CFDI va sin la declaración {@code <?xml ...?>}.
 *
 * <p>Responde igual que el kit: {@code timbre} → {@link RespuestaTimbrado#getXml()},
 * {@code status} → {@link RespuestaTimbrado#getResultado()} y {@code codigo} (si trae algo) →
 * {@link RespuestaTimbrado#getCadenaCodigo()}. Un SOAP Fault, un error HTTP o un tiempo agotado
 * lanzan excepción, como el kit, para que siga funcionando el reenvío del XML sellado.
 */
public final class ClienteSoapSefactura {

    /** Ruta del servicio de timbrado, la misma que usa el kit sobre la URL base del PAC. */
    static final String RUTA = "/sefacturapac/TimbradoService";
    /** Servicio que regresa el acuse de cancelación ya guardado por el PAC, sin costo. */
    static final String RUTA_ACUSE = "/sefacturapac/RecuperaAcuseCancelacion";
    /** Mismos tiempos que el kit: 60 s para conectar y 60 s para responder. */
    static final int TIEMPO_MS = 60000;
    private static final String NS_SOAP = "http://schemas.xmlsoap.org/soap/envelope/";

    private ClienteSoapSefactura() {
    }

    /** Manda el CFDI sellado al PAC y lee su respuesta. */
    public static RespuestaTimbrado timbrar(String urlBase, String usuario, String clave, String cfdi) throws Exception {
        return leerRespuesta(enviar(urlBase, RUTA, sobreTimbrado(cfdi, usuario, clave)));
    }

    /**
     * Acuse del SAT de un CFDI cancelado ({@code obtenerAcuseCancelacion}). El PAC lo entrega de lo que
     * ya guardó, sin consultar al SAT y sin costo.
     *
     * @return el XML del acuse, o {@code null} si el PAC todavía no lo tiene
     */
    public static String obtenerAcuse(String urlBase, String usuario, String clave, String rfcEmisor, String uuid) throws Exception {
        String acuse = texto(retorno(enviar(urlBase, RUTA_ACUSE, sobreAcuse(rfcEmisor, uuid, usuario, clave))), "acuseCancelacion");
        return CancelacionCfdi.limpiarAcuse(acuse);
    }

    static String sobreAcuse(String rfcEmisor, String uuid, String usuario, String clave) {
        return "<soapenv:Envelope xmlns:soapenv=\"" + NS_SOAP + "\">"
                + "<soapenv:Header/><soapenv:Body>"
                + "<sef:obtenerAcuseCancelacion xmlns:sef=\"http://sefactura.com\">"
                + "<rfcEmisor>" + escapar(rfcEmisor) + "</rfcEmisor>"
                + "<uuid>" + escapar(uuid) + "</uuid>"
                + "<usuario>" + escapar(usuario) + "</usuario>"
                + "<clave>" + escapar(clave) + "</clave>"
                + "</sef:obtenerAcuseCancelacion></soapenv:Body></soapenv:Envelope>";
    }

    /** Manda el sobre al servicio y regresa la respuesta tal cual. */
    private static String enviar(String urlBase, String ruta, String sobre) throws Exception {
        String marca = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS").format(new Date());
        guardarLog(marca + "_soapPropio_request.txt", sobre);
        HttpURLConnection con = (HttpURLConnection) new URL(quitarDiagonalFinal(urlBase) + ruta).openConnection();
        try {
            con.setConnectTimeout(TIEMPO_MS);
            con.setReadTimeout(TIEMPO_MS);
            con.setDoOutput(true);
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
            con.setRequestProperty("SOAPAction", "\"\"");
            byte[] cuerpo = sobre.getBytes(StandardCharsets.UTF_8);
            con.setFixedLengthStreamingMode(cuerpo.length);
            try (OutputStream out = con.getOutputStream()) {
                out.write(cuerpo);
            }
            int estado = con.getResponseCode();
            InputStream in = estado >= 400 ? con.getErrorStream() : con.getInputStream();
            String respuesta = in == null ? "" : leer(in);
            guardarLog(marca + "_soapPropio_response.txt", "HTTP " + estado + "\n" + respuesta);
            if (estado >= 400 && !respuesta.contains("Envelope")) {
                throw new IOException("El PAC respondió HTTP " + estado + ": " + recortar(respuesta));
            }
            return respuesta;
        } finally {
            con.disconnect();
        }
    }

    /** Sobre SOAP con la forma del ejemplo de SeFactura; el CFDI va escapado completo y sin declaración. */
    public static String sobreTimbrado(String cfdi, String usuario, String clave) {
        return "<soapenv:Envelope xmlns:soapenv=\"" + NS_SOAP + "\">"
                + "<soapenv:Header/><soapenv:Body>"
                + "<sef:timbrado xmlns:sef=\"http://sefactura.com\">"
                + "<cfdi>" + escapar(PacSimulado.sinDeclaracionXml(cfdi)) + "</cfdi>"
                + "<usuario>" + escapar(usuario) + "</usuario>"
                + "<clave>" + escapar(clave) + "</clave>"
                + "</sef:timbrado></soapenv:Body></soapenv:Envelope>";
    }

    /** Lee {@code timbradoResponse/return}; un SOAP Fault se vuelve excepción con su mensaje. */
    public static RespuestaTimbrado leerRespuesta(String soap) throws Exception {
        Element r = retorno(soap);
        RespuestaTimbrado rt = new RespuestaTimbrado();
        rt.setXml(texto(r, "timbre"));
        rt.setResultado(texto(r, "status"));
        String codigo = texto(r, "codigo");
        if (codigo != null && codigo.length() > 0) {
            rt.setCadenaCodigo(codigo);
        }
        return rt;
    }

    private static Element retorno(String soap) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(soap.getBytes(StandardCharsets.UTF_8)));
        NodeList fallas = doc.getElementsByTagNameNS(NS_SOAP, "Fault");
        if (fallas.getLength() > 0) {
            throw new IOException("SOAP Fault del PAC: " + texto((Element) fallas.item(0), "faultstring"));
        }
        NodeList retornos = doc.getElementsByTagName("return");
        if (retornos.getLength() == 0) {
            throw new IOException("Respuesta del PAC sin <return>: " + recortar(soap));
        }
        return (Element) retornos.item(0);
    }

    static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String texto(Element padre, String hijo) {
        NodeList nodos = padre.getElementsByTagName(hijo);
        return nodos.getLength() == 0 ? null : nodos.item(0).getTextContent();
    }

    /** Con la JVM option {@code rn.gc.pac.logs}, deja el request y la respuesta tal cual en esa carpeta. */
    private static void guardarLog(String nombre, String contenido) {
        String dir = ConfigPac.logs();
        if (dir == null) {
            return;
        }
        File archivo = new File(dir, nombre);
        archivo.getParentFile().mkdirs();
        try (FileOutputStream fos = new FileOutputStream(archivo)) {
            fos.write(contenido.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Logger.getLogger(ClienteSoapSefactura.class.getName()).log(Level.WARNING, "No se pudo guardar el log del PAC", e);
        }
    }

    private static String leer(InputStream in) throws IOException {
        try (InputStream entrada = in) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = entrada.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String quitarDiagonalFinal(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String recortar(String s) {
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
