package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipoincapacidadTbl;
import org.testng.annotations.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** CTR-15.8: las incapacidades de la plantilla (columnas U a X) se escriben en nomina12:Incapacidades. */
public class IncapacidadesNominaTest {

    private static final String NS = "http://www.sat.gob.mx/nomina12";

    private static RnGcNomSolicitudesLineasTbl linea(String clave, Integer dias, String importe) {
        RnGcNomTipoincapacidadTbl tipo = new RnGcNomTipoincapacidadTbl();
        tipo.setCveTipoIncapacidad(clave);
        RnGcNomSolicitudesLineasTbl l = new RnGcNomSolicitudesLineasTbl();
        l.setTipoRegistro("INCAPACIDAD");
        l.setTipoIncapacidadId(clave == null ? null : tipo);
        l.setDiasIncapacidad(dias);
        l.setTotalGravado(importe == null ? null : new BigDecimal(importe));
        return l;
    }

    private static Document recibo(String percepcion) throws Exception {
        String xml;
        try (InputStream in = IncapacidadesNominaTest.class.getResourceAsStream("/xml/nomina-valida.xml")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) >= 0) {
                out.write(buffer, 0, leidos);
            }
            xml = new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
        if (percepcion != null) {
            xml = xml.replace("</nomina12:Percepciones>", percepcion + "</nomina12:Percepciones>");
        }
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private static Element nomina(Document doc) {
        return (Element) doc.getElementsByTagNameNS(NS, "Nomina").item(0);
    }

    private static String texto(Document doc) throws Exception {
        StringWriter w = new StringWriter();
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(doc), new StreamResult(w));
        return w.toString();
    }

    @Test
    public void escribeUnaIncapacidadPorLineaConDiasTipoEImporte() throws Exception {
        Document doc = recibo(null);
        assertTrue(IncapacidadesNomina.agregar(doc, nomina(doc), Arrays.asList(linea("01", 3, "150.5"), linea("02", 1, null))));
        NodeList nodos = doc.getElementsByTagNameNS(NS, "Incapacidad");
        assertEquals(nodos.getLength(), 2);
        Element primera = (Element) nodos.item(0);
        assertEquals(primera.getAttribute("DiasIncapacidad"), "3");
        assertEquals(primera.getAttribute("TipoIncapacidad"), "01");
        assertEquals(primera.getAttribute("ImporteMonetario"), "150.50");
        Element segunda = (Element) nodos.item(1);
        assertEquals(segunda.getAttribute("TipoIncapacidad"), "02");
        assertFalse(segunda.hasAttribute("ImporteMonetario"));
    }

    @Test
    public void vaAlFinalDelComplementoYNoCambiaLoDemas() throws Exception {
        Document doc = recibo(null);
        String antes = texto(doc);
        IncapacidadesNomina.agregar(doc, nomina(doc), Arrays.asList(linea("03", 2, "10.00")));
        Element ultimo = (Element) nomina(doc).getLastChild();
        assertEquals(ultimo.getLocalName(), "Incapacidades");
        assertEquals(ultimo.getNamespaceURI(), NS);
        nomina(doc).removeChild(ultimo);
        assertEquals(texto(doc), antes);
    }

    @Test
    public void sinIncapacidadesNoAgregaElNodo() throws Exception {
        Document doc = recibo(null);
        String antes = texto(doc);
        assertFalse(IncapacidadesNomina.agregar(doc, nomina(doc), new ArrayList<RnGcNomSolicitudesLineasTbl>()));
        assertFalse(IncapacidadesNomina.agregar(doc, nomina(doc), null));
        assertFalse(IncapacidadesNomina.agregar(doc, nomina(doc), Arrays.asList(linea(null, 2, "10.00"))));
        assertNull(doc.getElementsByTagNameNS(NS, "Incapacidades").item(0));
        assertEquals(texto(doc), antes);
    }

    @Test
    public void reciboConPercepcion014CumpleXsdYReglas() throws Exception {
        Document doc = recibo("<nomina12:Percepcion TipoPercepcion=\"014\" Clave=\"014\" Concepto=\"Incapacidad\" ImporteGravado=\"0.00\" ImporteExento=\"100.00\"/>");
        String sinNodo = texto(doc);
        assertTrue(ReglasNomina.revisar(sinNodo).get(0).startsWith("NOM86:"), ReglasNomina.revisar(sinNodo).toString());
        IncapacidadesNomina.agregar(doc, nomina(doc), Arrays.asList(linea("02", 2, "100.00")));
        String conNodo = texto(doc);
        assertTrue(ReglasNomina.revisar(conNodo).isEmpty(), ReglasNomina.revisar(conNodo).toString());
        List<String> xsd = ValidadorXsd.revisar(conNodo);
        assertTrue(xsd.isEmpty(), xsd.toString());
    }
}
