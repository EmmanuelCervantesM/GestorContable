package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.testng.annotations.Test;

/** R3, R8 y R17: qué cuenta como timbrado y de dónde sale el QR. */
public class RespuestaPacTest {

    private static final String UUID = "6F1E3C2A-1B2C-4D5E-8F90-A1B2C3D4E5F6";

    private static String xml(String prefijoTfd, String uuid) {
        String tfd = prefijoTfd == null ? "" : "<cfdi:Complemento><" + prefijoTfd + ":TimbreFiscalDigital xmlns:" + prefijoTfd
                + "=\"http://www.sat.gob.mx/TimbreFiscalDigital\" Version=\"1.1\" UUID=\"" + uuid
                + "\" FechaTimbrado=\"2026-11-29T10:00:00\" RfcProvCertif=\"SFE0807172W7\" SelloCFD=\"abc\""
                + " NoCertificadoSAT=\"30001000000500003456\" SelloSAT=\"xyz\"/></cfdi:Complemento>";
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<cfdi:Comprobante xmlns:cfdi=\"http://www.sat.gob.mx/cfd/4\" Total=\"1500.00\" Sello=\"AAAAqwertyUI\">"
                + "<cfdi:Emisor Rfc=\"EWE1709045U0\"/><cfdi:Receptor Rfc=\"A&amp;B010101AB1\"/>" + tfd
                + "</cfdi:Comprobante>";
    }

    @Test
    public void leeElTimbreAunqueElPrefijoNoSeaTfd() {
        RespuestaPac.Timbre t = RespuestaPac.leer(xml("t", UUID));
        assertNotNull(t);
        assertEquals(t.getUuid(), UUID);
        assertEquals(t.getSelloSat(), "xyz");
        assertEquals(t.getNoCertificadoSat(), "30001000000500003456");
        assertEquals(t.getFechaTimbrado(), "2026-11-29T10:00:00");
        assertEquals(t.getSelloCfd(), "abc");
        assertEquals(t.getRfcProvCertif(), "SFE0807172W7");
        assertEquals(t.getRfcEmisor(), "EWE1709045U0");
        assertEquals(t.getTotal(), "1500.00");
    }

    @Test
    public void sinTimbreOUuidInvalidoNoEstaTimbrado() {
        assertNull(RespuestaPac.leer(xml(null, null)));
        assertNull(RespuestaPac.leer(xml("tfd", " ")));
        assertNull(RespuestaPac.leer(xml("tfd", "no-es-uuid")));
        assertNull(RespuestaPac.leer(null));
        assertNull(RespuestaPac.leer(""));
        assertNull(RespuestaPac.leer("esto no es XML"));
    }

    /** Una respuesta que no es XML no deja «[Fatal Error] :1:1» suelto en el log del servidor. */
    @Test
    public void respuestaQueNoEsXmlNoEscribeEnLaSalidaDeErrores() {
        java.io.PrintStream original = System.err;
        ByteArrayOutputStream capturado = new ByteArrayOutputStream();
        System.setErr(new java.io.PrintStream(capturado, true));
        try {
            assertNull(RespuestaPac.leer("esto no es XML"));
        } finally {
            System.setErr(original);
        }
        assertEquals(capturado.toString(), "");
    }

    @Test
    public void ligaDeVerificacionConLosDatosDelCfdi() {
        String url = RespuestaPac.urlVerificacion(RespuestaPac.leer(xml("tfd", UUID)));
        assertEquals(url, "https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx?id=" + UUID
                + "&re=EWE1709045U0&rr=A%26B010101AB1&tt=1500.00&fe=qwertyUI");
    }

    @Test
    public void usaElQrDelPacSiEsUnaImagen() throws Exception {
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        byte[] qr = RespuestaPac.qr(Base64.getEncoder().encodeToString(png.toByteArray()), RespuestaPac.leer(xml("tfd", UUID)));
        assertEquals(qr, png.toByteArray());
    }

    @Test
    public void sinQrDelPacSeArmaUnoConLosDatosDelCfdi() throws Exception {
        RespuestaPac.Timbre t = RespuestaPac.leer(xml("tfd", UUID));
        for (String delPac : new String[]{null, "", "%%%no-base64%%%", Base64.getEncoder().encodeToString("texto".getBytes("UTF-8"))}) {
            byte[] qr = RespuestaPac.qr(delPac, t);
            assertNotNull(qr, String.valueOf(delPac));
            assertNotNull(ImageIO.read(new ByteArrayInputStream(qr)), String.valueOf(delPac));
        }
        assertNull(RespuestaPac.qr(null, null));
    }

    @Test
    public void reconoceElReenvioPreviamenteTimbrado() {
        assertTrue(RespuestaPac.esPreviamenteTimbrado("CFDI previamente timbrado"));
        assertTrue(RespuestaPac.esPreviamenteTimbrado("307 - CFDI PREVIAMENTE TIMBRADO"));
        assertFalse(RespuestaPac.esPreviamenteTimbrado(null));
        assertFalse(RespuestaPac.esPreviamenteTimbrado("301 - XML mal formado"));
    }
}
