package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

import com.sefactura.pac.client.RespuestaTimbrado;
import java.net.SocketTimeoutException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

/** PAC simulado: timbra el XML que arma el sistema sin llamar a SeFactura. */
public class PacSimuladoTest {

    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
            + "<cfdi:Comprobante xmlns:cfdi=\"http://www.sat.gob.mx/cfd/4\" Total=\"1500.00\" Sello=\"AAAAqwertyUI\">"
            + "<cfdi:Emisor Rfc=\"EWE1709045U0\"/><cfdi:Receptor Rfc=\"XAXX010101000\"/>"
            + "<cfdi:Complemento><nomina12:Nomina xmlns:nomina12=\"http://www.sat.gob.mx/nomina12\" Version=\"1.2\"/></cfdi:Complemento>"
            + "</cfdi:Comprobante>";

    @AfterMethod
    public void apagar() {
        System.clearProperty(PacSimulado.PROPIEDAD);
    }

    @Test
    public void apagadoPorDefecto() {
        assertFalse(PacSimulado.activo());
        System.setProperty(PacSimulado.PROPIEDAD, "exito");
        assertTrue(PacSimulado.activo());
    }

    @Test
    public void exitoAgregaUnTimbreConUuidNuevoAlMismoXml() throws Exception {
        System.setProperty(PacSimulado.PROPIEDAD, "exito");
        RespuestaTimbrado rt = PacSimulado.timbrar(XML);
        assertTrue(rt.getResultado() == null || rt.getResultado().isEmpty());
        assertNull(rt.getCadenaCodigo(), "sin QR: el sistema lo arma (R3)");
        RespuestaPac.Timbre t = RespuestaPac.leer(rt.getXml());
        assertNotNull(t);
        assertEquals(t.getSelloCfd(), "AAAAqwertyUI");
        assertEquals(t.getRfcEmisor(), "EWE1709045U0");
        assertTrue(rt.getXml().contains("nomina12:Nomina"));
        assertNotEquals(RespuestaPac.leer(PacSimulado.timbrar(XML).getXml()).getUuid(), t.getUuid());
    }

    @Test
    public void escenariosDeFalla() throws Exception {
        System.setProperty(PacSimulado.PROPIEDAD, "sinRespuesta");
        expectThrows(SocketTimeoutException.class, () -> PacSimulado.timbrar(XML));

        System.setProperty(PacSimulado.PROPIEDAD, "sinTimbre");
        RespuestaTimbrado sinTimbre = PacSimulado.timbrar(XML);
        assertNull(RespuestaPac.leer(sinTimbre.getXml()));
        assertTrue(sinTimbre.getResultado() == null || sinTimbre.getResultado().isEmpty());

        System.setProperty(PacSimulado.PROPIEDAD, "error");
        RespuestaTimbrado error = PacSimulado.timbrar(XML);
        assertNull(RespuestaPac.leer(error.getXml()));
        assertTrue(error.getResultado().contains("SIMULADO"), error.getResultado());

        System.setProperty(PacSimulado.PROPIEDAD, "previo");
        RespuestaTimbrado previo = PacSimulado.timbrar(XML);
        assertNotNull(RespuestaPac.leer(previo.getXml()));
        assertTrue(RespuestaPac.esPreviamenteTimbrado(previo.getResultado()));
    }
}
