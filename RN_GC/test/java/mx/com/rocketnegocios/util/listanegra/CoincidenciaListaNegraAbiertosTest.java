package mx.com.rocketnegocios.util.listanegra;

import java.util.Arrays;
import java.util.Collections;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * CTR-12.2: la coincidencia trae los episodios abiertos con su liga al DOF. Al timbrar a mano se
 * piden confirmar solo si el estado mostrado ya no es vigente y hay episodios abiertos; si es
 * vigente, sigue la revisión de siempre.
 */
public class CoincidenciaListaNegraAbiertosTest {

    private static final EpisodioAbierto DEFINITIVO = new EpisodioAbierto("12347", "Definitivo", "Definitivo",
            "500-05-2022-5921 de fecha 15 de febrero de 2022", "500-05-2022-5921 de fecha 15 de febrero de 2022", "10/03/2022");
    private static final EnlaceDof LIGA = new EnlaceDof("Definitivo", "500-05-2022-5921", "10/03/2022", "MAT",
            "https://www.dof.gob.mx/nota_detalle.php?codigo=1&fecha=10/03/2022", true);

    private static CoincidenciaListaNegra coincidencia(String situacion) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc("RTA110526V30");
        ln.setSituacionContribuyente(situacion);
        return new CoincidenciaListaNegra(ln, null, null);
    }

    @Test
    public void sentenciaConAbiertosPideConfirmar() {
        CoincidenciaListaNegra c = coincidencia("Sentencia Favorable")
                .conAbiertos(Arrays.asList(new CoincidenciaListaNegra.Abierto(DEFINITIVO, LIGA)));

        assertTrue(c.isTieneAbiertos());
        assertTrue(c.isAbiertosSinResolucion());
        assertEquals(c.getAvisoAbiertos(), "Tiene 1 episodio abierto: Definitivo (oficio 500-05-2022-5921)");
        assertEquals(c.getAbiertos().get(0).getEnlace().getUrl(), LIGA.getUrl());
        assertEquals(c.getAbiertos().get(0).getEpisodio().getNo(), "12347");
    }

    @Test
    public void vigenteConAbiertosNoCambiaLaRevisionDeSiempre() {
        CoincidenciaListaNegra c = coincidencia("Definitivo")
                .conAbiertos(Arrays.asList(new CoincidenciaListaNegra.Abierto(DEFINITIVO, null)));

        assertTrue(c.isTieneAbiertos());
        assertTrue(c.isVigente());
        assertFalse(c.isAbiertosSinResolucion());
    }

    @Test
    public void sinAbiertosNoPideNada() {
        CoincidenciaListaNegra c = coincidencia("Sentencia Favorable");

        assertFalse(c.isTieneAbiertos());
        assertFalse(c.isAbiertosSinResolucion());
        assertEquals(c.getAvisoAbiertos(), "");
        assertEquals(c.getAbiertos(), Collections.emptyList());
    }
}
