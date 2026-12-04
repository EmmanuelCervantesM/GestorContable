package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.entities.RnGcTipoListaNegraTbl;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import org.testng.annotations.Test;

/**
 * Artículo 69 (créditos firmes): en manual solo avisa y deja timbrar, también si es el RFC de la
 * cuenta; en automático bloquea. El 69-B sigue igual: la cuenta en Presunto o Definitivo bloquea siempre.
 */
public class BloqueoArticulo69Test {

    private static final String CUENTA = "AFC060520V16";

    private static CoincidenciaListaNegra coincidencia(String lista, String rfc, String situacion) {
        RnGcTipoListaNegraTbl tipo = new RnGcTipoListaNegraTbl();
        tipo.setTipoLista(lista);
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setSituacionContribuyente(situacion);
        ln.setIdTipoLista(tipo);
        return new CoincidenciaListaNegra(ln, null, null);
    }

    private static final List<CoincidenciaListaNegra> CUENTA_EN_69 = Arrays.asList(coincidencia("69 Créditos firmes", CUENTA, "FIRMES"));
    private static final Function<String, String> NOMBRE = r -> "Trabajador " + r;
    private static final Function<String, String> RFC = r -> r;

    private static RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> revisar(
            List<CoincidenciaListaNegra> emisor, boolean automatico, Function<String, List<CoincidenciaListaNegra>> trabajador) {
        return RnGcNomSolicitudTrabajadorTblController.revisarLoteListaNegra(CUENTA, emisor, automatico,
                Arrays.asList("RTA110526V30", "PULU800101AB1"), NOMBRE, RFC, trabajador);
    }

    private static List<CoincidenciaListaNegra> ninguna(String rfc) {
        return Collections.emptyList();
    }

    @Test
    public void facturarCuentaEn69NoBloqueaEnManual() {
        assertNull(FacturarController.mensajeBloqueo(CUENTA, CUENTA_EN_69));
    }

    @Test
    public void facturarCuentaEn69BSigueBloqueando() {
        String m = FacturarController.mensajeBloqueo(CUENTA, Arrays.asList(coincidencia("69-B", CUENTA, "Definitivo")));
        assertNotNull(m);
        assertTrue(m.contains("69-B"), m);
    }

    @Test
    public void elAvisoDeLaCuentaEn69SeAvisaEnManual() {
        List<CoincidenciaListaNegra> avisar = FacturarController.avisosCuenta(CUENTA, CUENTA_EN_69);
        assertEquals(avisar.size(), 1);
        assertEquals(avisar.get(0).getTipoPersona(), "Cuenta que timbra");
        assertTrue(FacturarController.avisosCuenta(CUENTA, Arrays.asList(coincidencia("69-B", CUENTA, "Sentencia Favorable"))).isEmpty());
    }

    @Test
    public void nominaManualCuentaEn69AvisaYTimbraTodo() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(CUENTA_EN_69, false, BloqueoArticulo69Test::ninguna);
        assertFalse(r.isEmisorVigente());
        assertEquals(r.getATimbrar(), Arrays.asList("RTA110526V30", "PULU800101AB1"));
        assertEquals(r.getEnLista().size(), 1);
        assertTrue(r.getEnLista().get(0).startsWith("Cuenta que timbra (RFC " + CUENTA + "): lista 69 Créditos firmes como FIRMES"), r.getEnLista().get(0));
    }

    @Test
    public void nominaAutomaticaCuentaEn69Bloquea() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(CUENTA_EN_69, true, BloqueoArticulo69Test::ninguna);
        assertTrue(r.isEmisorVigente());
        assertTrue(r.getATimbrar().isEmpty());
    }

    @Test
    public void nominaTrabajadorEn69AvisaEnManualYSeOmiteEnAutomatico() {
        Function<String, List<CoincidenciaListaNegra>> t = rfc -> rfc.equals("PULU800101AB1")
                ? Arrays.asList(coincidencia("69 Créditos firmes", rfc, "FIRMES")) : Collections.<CoincidenciaListaNegra>emptyList();
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> manual = revisar(Collections.<CoincidenciaListaNegra>emptyList(), false, t);
        assertEquals(manual.getATimbrar(), Arrays.asList("RTA110526V30", "PULU800101AB1"));
        assertEquals(manual.getEnLista().size(), 1);
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> auto = revisar(Collections.<CoincidenciaListaNegra>emptyList(), true, t);
        assertEquals(auto.getATimbrar(), Arrays.asList("RTA110526V30"));
    }

    @Test
    public void nominaCuentaEn69BBloqueaAunEnManual() {
        RnGcNomSolicitudTrabajadorTblController.RevisionListaNegraLote<String> r = revisar(
                Arrays.asList(coincidencia("69-B", CUENTA, "Presunto")), false, BloqueoArticulo69Test::ninguna);
        assertTrue(r.isEmisorVigente());
    }

    /** Pantallas que facturan sin el diálogo previo (complemento de pago, Facturas 1.1): avisan y dejan timbrar. */
    @Test
    public void sinDialogoLaCuentaEn69SeAvisaConMensaje() {
        String aviso = FacturarController.mensajeAvisoCuenta(CUENTA, CUENTA_EN_69);
        assertNotNull(aviso);
        assertEquals(aviso, "Aviso: el RFC de la cuenta (" + CUENTA + ") está en la lista 69 Créditos firmes del SAT como FIRMES. "
                + "Se timbra de todas formas; revíselo en Listas negras > Comparación.");
        assertNull(FacturarController.mensajeAvisoCuenta(CUENTA, Collections.<CoincidenciaListaNegra>emptyList()));
        assertNull(FacturarController.mensajeAvisoCuenta(CUENTA, Arrays.asList(coincidencia("69-B", CUENTA, "Definitivo"))));
    }
}
