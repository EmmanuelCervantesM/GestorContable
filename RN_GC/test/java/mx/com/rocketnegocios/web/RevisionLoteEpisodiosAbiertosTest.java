package mx.com.rocketnegocios.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.util.listanegra.EpisodioAbierto;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * CTR-12.2: al timbrar la nómina a mano, la cuenta o el trabajador cuyo estado mostrado ya no
 * es vigente pero tiene episodios abiertos se piden confirmar; los vigentes siguen igual.
 */
public class RevisionLoteEpisodiosAbiertosTest {

    private static CoincidenciaListaNegra coincidencia(String rfc, String situacion, boolean conAbiertos) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setSituacionContribuyente(situacion);
        CoincidenciaListaNegra c = new CoincidenciaListaNegra(ln, null, null);
        if (conAbiertos) {
            c.conAbiertos(Arrays.asList(new CoincidenciaListaNegra.Abierto(
                    new EpisodioAbierto("12347", "Definitivo", "Definitivo", "500-05-2022-5921 de fecha 15 de febrero de 2022", "", "10/03/2022"), null)));
        }
        return c;
    }

    private static final Function<String, String> NOMBRE = r -> "Trabajador " + r;
    private static final Function<String, String> RFC = r -> r;

    private static RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> revisar(
            List<CoincidenciaListaNegra> emisor, boolean bloquear, Function<String, List<CoincidenciaListaNegra>> trabajador) {
        return RnGcNomSolicitudTrabajadorTblController.revisarLoteListaNegra("AFC060520V16", emisor, bloquear,
                Arrays.asList("RTA110526V30", "XAXX010101000"), NOMBRE, RFC, trabajador);
    }

    @Test
    public void trabajadorConSentenciaYAbiertosSePideConfirmarYSeTimbra() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(Collections.<CoincidenciaListaNegra>emptyList(), false,
                rfc -> rfc.equals("RTA110526V30") ? Arrays.asList(coincidencia(rfc, "Sentencia Favorable", true))
                        : Collections.<CoincidenciaListaNegra>emptyList());

        assertTrue(r.getEnLista().isEmpty());
        assertEquals(r.getSinResolucion().size(), 1);
        assertEquals(r.getSinResolucion().get(0).getRfc(), "RTA110526V30");
        assertEquals(r.getSinResolucion().get(0).getNombrePersona(), "Trabajador RTA110526V30");
        assertEquals(r.getATimbrar(), Arrays.asList("RTA110526V30", "XAXX010101000"));
        assertTrue(r.getAvisos().isEmpty());
    }

    @Test
    public void cuentaConSentenciaYAbiertosNoBloqueaPeroSePideConfirmar() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(
                Arrays.asList(coincidencia("AFC060520V16", "Sentencia Favorable", true)), false,
                rfc -> Collections.<CoincidenciaListaNegra>emptyList());

        assertFalse(r.isEmisorVigente());
        assertEquals(r.getSinResolucion().size(), 1);
        assertEquals(r.getSinResolucion().get(0).getTipoPersona(), "Cuenta que timbra");
        assertEquals(r.getATimbrar().size(), 2);
    }

    @Test
    public void trabajadorVigenteSigueComoAntes() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(Collections.<CoincidenciaListaNegra>emptyList(), true,
                rfc -> rfc.equals("RTA110526V30") ? Arrays.asList(coincidencia(rfc, "Definitivo", true))
                        : Collections.<CoincidenciaListaNegra>emptyList());

        assertEquals(r.getEnLista().size(), 1);
        assertTrue(r.getSinResolucion().isEmpty());
        assertEquals(r.getATimbrar(), Arrays.asList("XAXX010101000"));
        assertEquals(r.getAvisos().size(), 1);
    }

    @Test
    public void cuentaVigenteSigueBloqueando() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(
                Arrays.asList(coincidencia("AFC060520V16", "Presunto", false)), false,
                rfc -> Collections.<CoincidenciaListaNegra>emptyList());

        assertTrue(r.isEmisorVigente());
        assertTrue(r.getATimbrar().isEmpty());
        assertTrue(r.getSinResolucion().isEmpty());
    }

    @Test
    public void sentenciaSinAbiertosNoPideNada() {
        assertTrue(CoincidenciaListaNegra.sinResolucion(Arrays.asList(coincidencia("RTA110526V30", "Sentencia Favorable", false))).isEmpty());
        assertEquals(CoincidenciaListaNegra.sinResolucion(Arrays.asList(
                coincidencia("RTA110526V30", "Sentencia Favorable", true), coincidencia("CACL7806172Y1", "Definitivo", true))).size(), 1);
    }
}
