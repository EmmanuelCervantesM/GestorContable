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
    private static final String UUID_CANCELA = "BFB9F0FC-DD58-4B94-8318-677990F426B0";

    // Cancelación simulada: responde como cancelacion40 con un acuse 201 y el UUID que se cancela.
    @Test
    public void cancelarConExitoRegresaUnAcuse201() throws Exception {
        System.setProperty(PacSimulado.PROPIEDAD, "exito");
        String respuesta = PacSimulado.cancelar(UUID_CANCELA, "02", "", "AFC060520V16");
        CancelacionCfdi.Resultado r = CancelacionCfdi.interpretar(respuesta);
        assertTrue(r.isCancelado(), respuesta);
        assertTrue(r.isDescontarTimbre());
        assertEquals(r.getCodigo(), "201");
        assertNotNull(r.getAcuseXml());
        assertTrue(r.getAcuseXml().contains("<UUID>" + UUID_CANCELA + "</UUID>"), r.getAcuseXml());
        assertTrue(r.getAcuseXml().contains("RfcEmisor=\"AFC060520V16\""), r.getAcuseXml());
        assertTrue(r.getAcuseXml().contains("SIMULADO"), "el acuse dice que no es real");
    }

    @Test
    public void cancelarConLosEscenariosDeFalla() throws Exception {
        System.setProperty(PacSimulado.PROPIEDAD, "sinRespuesta");
        expectThrows(SocketTimeoutException.class, () -> PacSimulado.cancelar(UUID_CANCELA, "02", "", "AFC060520V16"));

        System.setProperty(PacSimulado.PROPIEDAD, "error");
        CancelacionCfdi.Resultado error = CancelacionCfdi.interpretar(PacSimulado.cancelar(UUID_CANCELA, "02", "", "AFC060520V16"));
        assertFalse(error.isCancelado());
        assertTrue(error.getMensaje().contains("SIMULADO"), error.getMensaje());

        System.setProperty(PacSimulado.PROPIEDAD, "previo");
        CancelacionCfdi.Resultado previo = CancelacionCfdi.interpretar(PacSimulado.cancelar(UUID_CANCELA, "02", "", "AFC060520V16"));
        assertTrue(previo.isCancelado());
        assertFalse(previo.isDescontarTimbre(), "202: ya estaba cancelado, no se descuenta");
        assertEquals(previo.getCodigo(), "202");
    }
}

