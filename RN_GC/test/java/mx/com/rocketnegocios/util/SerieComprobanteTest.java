package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;

import javax.xml.parsers.DocumentBuilderFactory;
import org.testng.annotations.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Serie del recibo de nómina: si se llena, va en el XML y en el PDF; si no, no aparece. */
public class SerieComprobanteTest {

    private static Element comprobante() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement("cfdi:Comprobante");
        doc.appendChild(raiz);
        return raiz;
    }

    @Test
    public void sinSerieNoHayValor() {
        assertNull(SerieComprobante.efectiva(null));
        assertNull(SerieComprobante.efectiva(""));
        assertNull(SerieComprobante.efectiva("   "));
    }

    @Test
    public void elGuionDeLaEntidadCuentaComoSinSerie() {
        // RnGcCfdisTbl.getSerie() regresa "-" cuando la serie es null.
        assertNull(SerieComprobante.efectiva("-"));
    }

    @Test
    public void conSerieSeUsaTalCual() {
        assertEquals(SerieComprobante.efectiva("NOM"), "NOM");
        assertEquals(SerieComprobante.efectiva(" ASIM "), "ASIM");
    }

    @Test
    public void sinSerieElComprobanteNoLlevaElAtributo() throws Exception {
        Element raiz = comprobante();
        raiz.setAttribute("Serie", "NOM");
        SerieComprobante.aplicar(raiz, "-");
        assertFalse(raiz.hasAttribute("Serie"));
    }

    @Test
    public void conSerieElComprobanteLlevaLaSerieElegida() throws Exception {
        Element raiz = comprobante();
        SerieComprobante.aplicar(raiz, "ASIM");
        assertEquals(raiz.getAttribute("Serie"), "ASIM");
    }
}
