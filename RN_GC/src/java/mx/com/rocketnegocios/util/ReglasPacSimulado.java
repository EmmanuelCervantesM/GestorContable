package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Rechazos que SeFactura dio en su ambiente de pruebas y que el PAC simulado repite, para verlos en
 * local sin gastar timbres. Cada regla viene de un rechazo real:
 * <ul>
 * <li>CFDI40145 (18/12/2026): el nombre del receptor debe ser el que el SAT tiene para su RFC. Solo
 * se revisa con los RFC de prueba cuyo nombre ya aceptó el PAC.</li>
 * <li>CRP20999 (18/12/2026): en el complemento de pago, los impuestos de cada documento deben ser
 * proporcionales a lo pagado y los del pago deben sumar los de los documentos, tasa por tasa.</li>
 * </ul>
 */
public final class ReglasPacSimulado {

    static final String NS_CFDI = "http://www.sat.gob.mx/cfd/4";
    static final String NS_PAGO20 = "http://www.sat.gob.mx/Pagos20";
    static final String CFDI40145 = "CFDI40145 - El campo Nombre del receptor, debe pertenecer al nombre asociado al RFC registrado en el campo Rfc del Receptor.";
    static final String CRP20999 = "CRP20999 - Error no clasificado.";

    /** RFC de prueba del SAT con el nombre que el PAC aceptó en un timbre real. */
    private static final Map<String, String> NOMBRES_SAT;

    static {
        Map<String, String> m = new HashMap<>();
        m.put("MASO451221PM4", "MARIA OLIVIA MARTINEZ SAGAZ");
        m.put("CACX7605101P8", "XOCHILT CASAS CHAVEZ");
        NOMBRES_SAT = Collections.unmodifiableMap(m);
    }

    private static final BigDecimal TOLERANCIA = new BigDecimal("0.01");

    private ReglasPacSimulado() {
    }

    /** Respuesta de rechazo como la daría SeFactura, o {@code null} si el XML pasa estas reglas. */
    public static String rechazo(String xml) {
        Document doc;
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            return null; // el XSD ya se revisa antes de llegar aquí
        }
        NodeList receptores = doc.getElementsByTagNameNS(NS_CFDI, "Receptor");
        if (receptores.getLength() > 0) {
            Element r = (Element) receptores.item(0);
            String esperado = NOMBRES_SAT.get(r.getAttribute("Rfc"));
            if (esperado != null && !esperado.equals(r.getAttribute("Nombre"))) {
                return CFDI40145;
            }
        }
        NodeList pagos = doc.getElementsByTagNameNS(NS_PAGO20, "Pago");
        for (int i = 0; i < pagos.getLength(); i++) {
            String motivo = revisarPago((Element) pagos.item(i));
            if (motivo != null) {
                return CRP20999 + " (SIMULADO: " + motivo + ")";
            }
        }
        return null;
    }

    private static String revisarPago(Element pago) {
        Map<String, BigDecimal[]> deDocumentos = new HashMap<>();
        NodeList doctos = pago.getElementsByTagNameNS(NS_PAGO20, "DoctoRelacionado");
        for (int i = 0; i < doctos.getLength(); i++) {
            Element d = (Element) doctos.item(i);
            BigDecimal equivalencia = numero(d.getAttribute("EquivalenciaDR"), BigDecimal.ONE);
            BigDecimal cubierto = BigDecimal.ZERO;
            NodeList traslados = d.getElementsByTagNameNS(NS_PAGO20, "TrasladoDR");
            for (int j = 0; j < traslados.getLength(); j++) {
                Element t = (Element) traslados.item(j);
                BigDecimal base = numero(t.getAttribute("BaseDR"), BigDecimal.ZERO);
                BigDecimal importe = numero(t.getAttribute("ImporteDR"), BigDecimal.ZERO);
                cubierto = cubierto.add(base).add(importe);
                String clave = clave(t.getAttribute("ImpuestoDR"), t.getAttribute("TipoFactorDR"), t.getAttribute("TasaOCuotaDR"));
                BigDecimal[] suma = deDocumentos.get(clave);
                if (suma == null) {
                    suma = new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
                    deDocumentos.put(clave, suma);
                }
                suma[0] = suma[0].add(base.divide(equivalencia, 10, RoundingMode.HALF_UP));
                suma[1] = suma[1].add(importe.divide(equivalencia, 10, RoundingMode.HALF_UP));
                suma[2] = suma[2].add(BigDecimal.ONE);
            }
            BigDecimal pagado = numero(d.getAttribute("ImpPagado"), BigDecimal.ZERO);
            BigDecimal margen = TOLERANCIA.multiply(BigDecimal.valueOf(traslados.getLength() + 1L));
            if (cubierto.subtract(pagado).compareTo(margen) > 0) {
                return "los impuestos del documento " + d.getAttribute("IdDocumento") + " suman " + cubierto.toPlainString()
                        + " y solo se pagaron " + pagado.toPlainString() + ": deben ser proporcionales a lo pagado";
            }
        }
        Map<String, BigDecimal[]> delPago = new HashMap<>();
        NodeList trasladosP = pago.getElementsByTagNameNS(NS_PAGO20, "TrasladoP");
        for (int i = 0; i < trasladosP.getLength(); i++) {
            Element t = (Element) trasladosP.item(i);
            delPago.put(clave(t.getAttribute("ImpuestoP"), t.getAttribute("TipoFactorP"), t.getAttribute("TasaOCuotaP")),
                    new BigDecimal[]{numero(t.getAttribute("BaseP"), BigDecimal.ZERO), numero(t.getAttribute("ImporteP"), BigDecimal.ZERO)});
        }
        if (!delPago.keySet().equals(deDocumentos.keySet())) {
            return "los TrasladoP " + delPago.keySet() + " no corresponden a los TrasladoDR " + deDocumentos.keySet();
        }
        for (Map.Entry<String, BigDecimal[]> e : deDocumentos.entrySet()) {
            BigDecimal[] p = delPago.get(e.getKey());
            BigDecimal margen = TOLERANCIA.multiply(e.getValue()[2].add(BigDecimal.ONE));
            if (p[0].subtract(e.getValue()[0]).abs().compareTo(margen) > 0
                    || p[1].subtract(e.getValue()[1]).abs().compareTo(margen) > 0) {
                return "el TrasladoP " + e.getKey() + " no suma lo de sus documentos";
            }
        }
        return null;
    }

    private static String clave(String impuesto, String factor, String tasa) {
        String t = tasa == null || tasa.isEmpty() ? "" : new BigDecimal(tasa).stripTrailingZeros().toPlainString();
        return impuesto + "|" + factor + "|" + t;
    }

    private static BigDecimal numero(String valor, BigDecimal siVacio) {
        if (valor == null || valor.trim().isEmpty()) {
            return siVacio;
        }
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException ex) {
            return siVacio;
        }
    }
}
