package mx.com.rocketnegocios.web.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/**
 * PrimeFaces 6.2 no cierra la última fila de un p:panelGrid cuando las celdas no la llenan. Con el
 * escritor de Mojarra 2.3.9 eso corre todas las etiquetas de cierre siguientes y la respuesta AJAX
 * sale como XML mal formado. El renderer cierra esa fila.
 */
public class PanelGridFilasCerradasTest {

    @Test
    public void cierraLaUltimaFilaSiQuedaIncompleta() {
        assertTrue(PanelGridFilasCerradasRenderer.filaIncompleta(35, 4));
        assertTrue(PanelGridFilasCerradasRenderer.filaIncompleta(1, 2));
    }

    @Test
    public void noAgregaNadaSiLasFilasSeLlenan() {
        assertFalse(PanelGridFilasCerradasRenderer.filaIncompleta(36, 4));
        assertFalse(PanelGridFilasCerradasRenderer.filaIncompleta(0, 4));
        assertFalse(PanelGridFilasCerradasRenderer.filaIncompleta(3, 0));
    }
}
