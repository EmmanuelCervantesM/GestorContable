package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import mx.com.rocketnegocios.entities.RnGcTimbresTbl;
import org.testng.annotations.Test;

/** R15: el lote de nómina solo descuenta un timbre cuando el PAC sí timbró. */
public class TimbradoUtilTest {

    private static RnGcTimbresTbl timbres(int total, int restantes, int usados) {
        RnGcTimbresTbl t = new RnGcTimbresTbl();
        t.setTimbresTotal(total);
        t.setTimbresRestantes(restantes);
        t.setTimbresUsados(usados);
        return t;
    }

    @Test
    public void siTimbroRestaUnRestanteYSumaUnUsado() {
        RnGcTimbresTbl t = timbres(100, 40, 60);
        assertTrue(TimbradoUtil.descontarSiTimbro(t, true));
        assertEquals(t.getTimbresTotal(), 100);
        assertEquals(t.getTimbresRestantes(), 39);
        assertEquals(t.getTimbresUsados(), 61);
    }

    @Test
    public void siNoTimbroNoCambiaNada() {
        RnGcTimbresTbl t = timbres(100, 40, 60);
        assertFalse(TimbradoUtil.descontarSiTimbro(t, false));
        assertEquals(t.getTimbresTotal(), 100);
        assertEquals(t.getTimbresRestantes(), 40);
        assertEquals(t.getTimbresUsados(), 60);
    }

    @Test
    public void variosTimbradosSeguidosBajanUnoCadaVez() {
        RnGcTimbresTbl t = timbres(10, 10, 0);
        TimbradoUtil.descontarSiTimbro(t, true);
        TimbradoUtil.descontarSiTimbro(t, false);
        TimbradoUtil.descontarSiTimbro(t, true);
        assertEquals(t.getTimbresRestantes(), 8);
        assertEquals(t.getTimbresUsados(), 2);
    }

    @Test
    public void sinRegistroDeTimbresNoFalla() {
        assertFalse(TimbradoUtil.descontarSiTimbro(null, true));
    }

    @Test
    public void esUuidSigueReconociendoUuidYRechazaElEspacio() {
        assertTrue(TimbradoUtil.esUuid("491E523A-A0C4-4354-864A-7D5ABB47B196"));
        assertFalse(TimbradoUtil.esUuid(" "));
        assertFalse(TimbradoUtil.esUuid(null));
    }
}
