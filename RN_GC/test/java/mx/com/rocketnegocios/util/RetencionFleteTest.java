package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.util.List;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import org.testng.annotations.Test;

/**
 * Retención sugerida en fletes (art. 1-A, fr. II, inc. c) LIVA y art. 113-J LISR): solo la persona moral
 * que paga retiene; se sugiere y el usuario la puede quitar o poner en 0.
 */
public class RetencionFleteTest {

    @Test
    public void personaMoralQuePagaRecibeIvaDel4() {
        List<RetencionFlete.Sugerencia> s = RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "612", "02");
        assertEquals(s.size(), 1);
        assertEquals(s.get(0).getImpuesto(), "002");
        assertEquals(s.get(0).getTasa(), 0.04);
    }

    @Test
    public void emisorResicoPersonaFisicaAgregaIsrDel125() {
        List<RetencionFlete.Sugerencia> s = RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "626", "02");
        assertEquals(s.size(), 2);
        assertEquals(s.get(1).getImpuesto(), "001");
        assertEquals(s.get(1).getTasa(), 0.0125);
    }

    @Test
    public void entrePersonasFisicasNoHayRetencion() {
        assertTrue(RetencionFlete.sugerir(true, "Fisica", "AAAA010101AA1", "626", "02").isEmpty());
        // Sin tipo de persona, un RFC de 13 caracteres es persona física.
        assertTrue(RetencionFlete.sugerir(true, null, "AAAA010101AA1", "612", "02").isEmpty());
    }

    @Test
    public void sinTipoDePersonaUnRfcDe12EsMoral() {
        assertEquals(RetencionFlete.sugerir(true, null, "ABC010101AB1", "612", "02").size(), 1);
    }

    @Test
    public void productoQueNoEsFleteNoSugiereNada() {
        assertTrue(RetencionFlete.sugerir(false, "Moral", "ABC010101AB1", "626", "02").isEmpty());
    }

    @Test
    public void conObjetoImpDistintoDe02SoloVaLaDeIsr() {
        // CFDI 4.0: con ObjetoImp 06, 07 u 08 el concepto solo declara la retención de ISR.
        List<RetencionFlete.Sugerencia> s = RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "626", "06");
        assertEquals(s.size(), 1);
        assertEquals(s.get(0).getImpuesto(), "001");
        assertTrue(RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "626", "01").isEmpty());
        // Sin objeto de impuesto se toma como 02.
        assertEquals(RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "612", null).size(), 1);
    }

    @Test
    public void llenaLosSlotsLibresSinTocarLosOcupados() {
        RnGcCfdisLineasTbl l = new RnGcCfdisLineasTbl();
        l.setTipoImpuesto("Traslado");
        l.setImpuesto("002");
        l.setTipoImpuesto2("Traslado");
        l.setImpuesto2("003");

        int sinLugar = RetencionFlete.aplicar(l, RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "626", "02"));

        assertEquals(sinLugar, 0);
        assertEquals(l.getImpuesto2(), "003");
        assertEquals(l.getTipoImpuesto3(), RetencionFlete.RETENCION);
        assertEquals(l.getImpuesto3(), "002");
        assertEquals(l.getTipoFactor3(), "Tasa");
        assertEquals(l.getTipoTasa3(), Double.valueOf(0.04));
        assertEquals(l.getImpuesto4(), "001");
        assertEquals(l.getTipoTasa4(), Double.valueOf(0.0125));
    }

    @Test
    public void noDuplicaLaRetencionQueYaTraeElProductoYAvisaSiNoCabe() {
        RnGcCfdisLineasTbl l = new RnGcCfdisLineasTbl();
        l.setTipoImpuesto("Traslado");
        l.setImpuesto("002");
        l.setTipoImpuesto2(RetencionFlete.RETENCION);
        l.setImpuesto2("002");
        l.setTipoImpuesto3("Traslado");
        l.setImpuesto3("003");

        int sinLugar = RetencionFlete.aplicar(l, RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "626", "02"));

        assertEquals(l.getImpuesto4(), "001", "la de ISR va en el único slot libre");
        assertEquals(sinLugar, 0);

        RnGcCfdisLineasTbl lleno = new RnGcCfdisLineasTbl();
        lleno.setTipoImpuesto("Traslado");
        lleno.setTipoImpuesto2("Traslado");
        lleno.setTipoImpuesto3("Traslado");
        lleno.setTipoImpuesto4("Traslado");
        assertEquals(RetencionFlete.aplicar(lleno, RetencionFlete.sugerir(true, "Moral", "ABC010101AB1", "612", "02")), 1);
        assertNull(lleno.getImpuesto4());
    }
}
