package mx.com.rocketnegocios.util;

import com.itextpdf.text.pdf.BarcodeQRCode;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Lee lo que regresa el PAC al timbrar (R3, R8 y R17 del plan de nómina): el timbre se busca por
 * espacio de nombres, no por el prefijo {@code tfd:}, y solo cuenta si trae un UUID válido. Si el
 * PAC no manda el QR, se arma con los datos del CFDI como pide el Anexo 20.
 */
public final class RespuestaPac {

    static final String NS_TFD = "http://www.sat.gob.mx/TimbreFiscalDigital";
    static final String NS_CFDI = "http://www.sat.gob.mx/cfd/4";
    static final String URL_VERIFICACION = "https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx";

    private RespuestaPac() {
    }

    /** Datos del TimbreFiscalDigital y del comprobante que hacen falta para guardar y para el QR. */
    public static final class Timbre {

        private String uuid;
        private String selloSat;
        private String noCertificadoSat;
        private String fechaTimbrado;
        private String selloCfd;
        private String rfcProvCertif;
        private String rfcEmisor;
        private String rfcReceptor;
        private String total;
        private String sello;
        private String version;
        private String leyenda;
        private String noCertificado;

        public String getUuid() {
            return uuid;
        }

        public String getSelloSat() {
            return selloSat;
        }

        public String getNoCertificadoSat() {
            return noCertificadoSat;
        }

        public String getFechaTimbrado() {
            return fechaTimbrado;
        }

        public String getSelloCfd() {
            return selloCfd;
        }

        public String getRfcProvCertif() {
            return rfcProvCertif;
        }

        public String getRfcEmisor() {
            return rfcEmisor;
        }

        public String getRfcReceptor() {
            return rfcReceptor;
        }

        public String getTotal() {
            return total;
        }

        public String getSello() {
            return sello;
        }

        /** Número de serie del CSD del emisor. */
        public String getNoCertificado() {
            return noCertificado;
        }
    }

    /**
     * Lee el timbre del XML que regresó el PAC. Regresa {@code null} si no hay XML, no se puede leer,
     * no trae {@code TimbreFiscalDigital} o su UUID no es válido: en esos casos no está timbrado.
     */
    public static Timbre leer(String xmlTimbrado) {
        if (xmlTimbrado == null || xmlTimbrado.trim().isEmpty()) {
            return null;
        }
        Document doc;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            // Sin esto, el parser escribe «[Fatal Error] :1:1: …» en la salida de errores antes de
            // lanzar la excepción. DefaultHandler solo la lanza; aquí se atrapa y se regresa null.
            builder.setErrorHandler(new DefaultHandler());
            doc = builder.parse(new ByteArrayInputStream(xmlTimbrado.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
        NodeList timbres = doc.getElementsByTagNameNS(NS_TFD, "TimbreFiscalDigital");
        if (timbres.getLength() == 0) {
            return null;
        }
        Element tfd = (Element) timbres.item(0);
        Timbre t = new Timbre();
        t.uuid = tfd.getAttribute("UUID");
        if (!TimbradoUtil.esUuid(t.uuid)) {
            return null;
        }
        t.selloSat = tfd.getAttribute("SelloSAT");
        t.noCertificadoSat = tfd.getAttribute("NoCertificadoSAT");
        t.fechaTimbrado = tfd.getAttribute("FechaTimbrado");
        t.selloCfd = tfd.getAttribute("SelloCFD");
        t.rfcProvCertif = tfd.getAttribute("RfcProvCertif");
        t.version = tfd.getAttribute("Version");
        t.leyenda = tfd.getAttribute("Leyenda");
        Element comprobante = doc.getDocumentElement();
        t.noCertificado = comprobante.getAttribute("NoCertificado");
        t.total = comprobante.getAttribute("Total");
        t.sello = comprobante.getAttribute("Sello");
        t.rfcEmisor = atributoDeHijo(comprobante, "Emisor", "Rfc");
        t.rfcReceptor = atributoDeHijo(comprobante, "Receptor", "Rfc");
        return t;
    }

    /**
     * Cadena original del complemento de certificación digital del SAT, que la regla 2.7.1.7, fracción
     * V, de la RMF pide en el impreso. Lleva los datos del timbre en el orden de
     * {@code cadenaoriginal_TFD_1_1.xslt}: la leyenda es opcional y los espacios se normalizan.
     */
    public static String cadenaOriginal(Timbre timbre) {
        if (timbre == null) {
            return null;
        }
        StringBuilder cadena = new StringBuilder("|");
        for (String dato : new String[]{timbre.version, timbre.uuid, timbre.fechaTimbrado, timbre.rfcProvCertif}) {
            cadena.append('|').append(normalizar(dato));
        }
        if (!normalizar(timbre.leyenda).isEmpty()) {
            cadena.append('|').append(normalizar(timbre.leyenda));
        }
        return cadena.append('|').append(normalizar(timbre.selloCfd))
                .append('|').append(normalizar(timbre.noCertificadoSat)).append("||").toString();
    }

    private static String normalizar(String dato) {
        return dato == null ? "" : dato.trim().replaceAll("\\s+", " ");
    }

    /** Pone en el reporte los datos de la certificación que se leen del XML timbrado. */
    public static void ponerEnReporte(Map<String, Object> parametros, String xmlTimbrado) {
        Timbre timbre = leer(xmlTimbrado);
        parametros.put("cadenaOriginal", cadenaOriginal(timbre));
        parametros.put("noCertificadoEmisor", timbre == null ? null : timbre.noCertificado);
    }

    private static String atributoDeHijo(Element comprobante, String hijo, String atributo) {
        NodeList nodos = comprobante.getElementsByTagNameNS(NS_CFDI, hijo);
        return nodos.getLength() == 0 ? "" : ((Element) nodos.item(0)).getAttribute(atributo);
    }

    /**
     * QR del recibo (R3): el que manda el PAC si llega y es una imagen; si no, uno armado con los
     * datos del CFDI. Regresa {@code null} solo si tampoco se pudo armar.
     */
    public static byte[] qr(String qrDelPac, Timbre timbre) {
        if (qrDelPac != null && !qrDelPac.trim().isEmpty()) {
            try {
                byte[] imagen = Base64.getMimeDecoder().decode(qrDelPac.trim());
                if (ImageIO.read(new ByteArrayInputStream(imagen)) != null) {
                    return imagen;
                }
            } catch (IllegalArgumentException | IOException e) {
                // Se arma abajo con los datos del CFDI.
            }
        }
        return timbre == null ? null : generarQr(urlVerificacion(timbre));
    }

    /**
     * Liga de verificación del SAT (Anexo 20, CFDI 4.0): id = UUID, re = RFC del emisor, rr = RFC
     * del receptor, tt = total y fe = los últimos 8 caracteres del sello del comprobante.
     */
    public static String urlVerificacion(Timbre timbre) {
        String sello = timbre.sello == null ? "" : timbre.sello;
        return URL_VERIFICACION
                + "?id=" + timbre.uuid
                + "&re=" + codificar(timbre.rfcEmisor)
                + "&rr=" + codificar(timbre.rfcReceptor)
                + "&tt=" + timbre.total
                + "&fe=" + codificar(sello.length() > 8 ? sello.substring(sello.length() - 8) : sello);
    }

    private static String codificar(String texto) {
        try {
            return URLEncoder.encode(texto == null ? "" : texto, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] generarQr(String contenido) {
        try {
            Image awt = new BarcodeQRCode(contenido, 300, 300, null).createAwtImage(Color.BLACK, Color.WHITE);
            BufferedImage imagen = new BufferedImage(awt.getWidth(null), awt.getHeight(null), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = imagen.createGraphics();
            g.drawImage(awt, 0, 0, null);
            g.dispose();
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(imagen, "png", png);
            return png.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
}
