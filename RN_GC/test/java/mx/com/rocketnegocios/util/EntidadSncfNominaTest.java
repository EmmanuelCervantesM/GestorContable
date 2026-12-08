package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.testng.annotations.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Nómina de gobierno (guía de llenado de nómina 1.2, nodo EntidadSNCF): solo la cuenta adherida al
 * SNCF lleva {@code nomina12:Emisor/EntidadSNCF} con OrigenRecurso; con IM (ingresos mixtos) va
 * MontoRecursoPropio, menor que TotalPercepciones + TotalOtrosPagos (NOM48, NOM49 y NOM50).
 */
public class EntidadSncfNominaTest {

    private static final String EMISOR = "<nomina12:Emisor RegistroPatronal=\"Y5634567105\"/>";

    private static String valida() throws IOException {
        try (InputStream in = EntidadSncfNominaTest.class.getResourceAsStream("/xml/nomina-valida.xml")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) >= 0) {
                out.write(buffer, 0, leidos);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String conEntidad(String atributos) throws IOException {
        return valida().replace(EMISOR, "<nomina12:Emisor RegistroPatronal=\"Y5634567105\"><nomina12:EntidadSNCF "
                + atributos + "/></nomina12:Emisor>");
    }

    private static boolean tiene(List<String> errores, String regla) {
        for (String e : errores) {
            if (e.startsWith(regla)) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void nom48MixtosSinMonto() throws IOException {
        assertTrue(tiene(ReglasNomina.revisar(conEntidad("OrigenRecurso=\"IM\"")), "NOM48"));
    }

    @Test
    public void nom49MontoSinMixtos() throws IOException {
        assertTrue(tiene(ReglasNomina.revisar(conEntidad("OrigenRecurso=\"IP\" MontoRecursoPropio=\"100.00\"")), "NOM49"));
    }

    @Test
    public void nom50MontoNoMenorAlTotal() throws IOException {
        List<String> errores = ReglasNomina.revisar(conEntidad("OrigenRecurso=\"IM\" MontoRecursoPropio=\"1000.00\""));
        assertTrue(tiene(errores, "NOM50"), errores.toString());
    }

    @Test
    public void mixtosConMontoMenorNoTieneErrores() throws IOException {
        List<String> errores = ReglasNomina.revisar(conEntidad("OrigenRecurso=\"IM\" MontoRecursoPropio=\"400.00\""));
        assertFalse(tiene(errores, "NOM48") || tiene(errores, "NOM49") || tiene(errores, "NOM50"), errores.toString());
        assertFalse(tiene(ReglasNomina.revisar(conEntidad("OrigenRecurso=\"IF\"")), "NOM4"), "IF sin monto está bien");
    }

    @Test
    public void cuentaPrivadaNoPideNiEscribeNada() throws Exception {
        assertNull(EntidadSncfNomina.error(false, null, null));
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element emisor = doc.createElement("nomina12:Emisor");
        EntidadSncfNomina.escribir(doc, emisor, false, "IF", null);
        assertFalse(emisor.hasChildNodes());
    }

    @Test
    public void gobiernoSinOrigenSeFrena() {
        assertTrue(EntidadSncfNomina.error(true, null, null).contains("origen del recurso"));
        assertTrue(EntidadSncfNomina.error(true, "IM", null).contains("NOM48"));
        assertTrue(EntidadSncfNomina.error(true, "IM", BigDecimal.ZERO).contains("NOM48"));
        assertNull(EntidadSncfNomina.error(true, "IP", null));
        assertNull(EntidadSncfNomina.error(true, "IM", new BigDecimal("10")));
    }

    @Test
    public void gobiernoEscribeElNodoPrimeroEnElEmisor() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element emisor = doc.createElement("nomina12:Emisor");
        EntidadSncfNomina.escribir(doc, emisor, true, "IM", new BigDecimal("250.5"));
        Element entidad = (Element) emisor.getFirstChild();
        assertEquals(entidad.getTagName(), "nomina12:EntidadSNCF");
        assertEquals(entidad.getAttribute("OrigenRecurso"), "IM");
        assertEquals(entidad.getAttribute("MontoRecursoPropio"), "250.50");

        Element otro = doc.createElement("nomina12:Emisor");
        EntidadSncfNomina.escribir(doc, otro, true, "IF", new BigDecimal("250.5"));
        assertFalse(((Element) otro.getFirstChild()).hasAttribute("MontoRecursoPropio"), "sin IM no va el monto (NOM49)");
    }
}
