package mx.com.rocketnegocios.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.util.listanegra.EpisodioAbierto;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * CTR-12.2: al facturar, la cuenta que factura o el receptor cuyo estado ya no es vigente pero
 * tiene episodios abiertos se muestran para que el usuario decida; no bloquean.
 */
public class FacturaEpisodiosAbiertosTest {

    private static CoincidenciaListaNegra coincidencia(String rfc, String situacion, boolean conAbiertos) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setSituacionContribuyente(situacion);
        CoincidenciaListaNegra c = new CoincidenciaListaNegra(ln, null, null);
        if (conAbiertos) {
            c.conAbiertos(Arrays.asList(new CoincidenciaListaNegra.Abierto(
                    new EpisodioAbierto("12346", "Presunto", "Presunción", "500-05-2021-26189 de fecha 03 de noviembre de 2021", "", "15/12/2021"), null)));
        }
        return c;
    }

    private static final List<CoincidenciaListaNegra> NADA = Collections.emptyList();

    @Test
    public void cuentaYReceptorConAbiertosSeMuestranConSuEtiqueta() {
        List<CoincidenciaListaNegra> emisor = Arrays.asList(coincidencia("AFC060520V16", "Sentencia Favorable", true));
        List<CoincidenciaListaNegra> receptor = Arrays.asList(coincidencia("RTA110526V30", "Sentencia Favorable", true));

        assertNull(FacturarController.mensajeBloqueo("AFC060520V16", emisor));
        List<CoincidenciaListaNegra> sin = FacturarController.sinResolucion("AFC060520V16", emisor, "RECURSOS TECNOLOGICOS", receptor);
        assertEquals(sin.size(), 2);
        assertEquals(sin.get(0).getTipoPersona(), "Cuenta que factura");
        assertEquals(sin.get(0).getNombrePersona(), "AFC060520V16");
        assertEquals(sin.get(1).getTipoPersona(), "Receptor");
        assertEquals(sin.get(1).getNombrePersona(), "RECURSOS TECNOLOGICOS");
    }

    @Test
    public void receptorVigenteSigueEnLaConfirmacionDeSiempre() {
        List<CoincidenciaListaNegra> receptor = Arrays.asList(coincidencia("RTA110526V30", "Definitivo", true));

        assertTrue(FacturarController.sinResolucion("AFC060520V16", NADA, "RECURSOS", receptor).isEmpty());
        assertEquals(FacturarController.vigentes(receptor).size(), 1);
    }

    @Test
    public void sinAbiertosNoHayNadaQueConfirmar() {
        assertTrue(FacturarController.sinResolucion("AFC060520V16",
                Arrays.asList(coincidencia("AFC060520V16", "Sentencia Favorable", false)), "X", NADA).isEmpty());
    }
}
