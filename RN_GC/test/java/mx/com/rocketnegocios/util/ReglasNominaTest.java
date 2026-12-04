package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/** Reglas de la matriz de errores de nómina 1.2 (rev. E) que se revisan antes de timbrar. */
public class ReglasNominaTest {

    @Test
    public void contratosDel01Al08LlevanRegistroPatronal() {
        for (String clave : new String[]{"01", "02", "03", "04", "05", "06", "07", "08"}) {
            assertTrue(ReglasNomina.llevaRegistroPatronal(clave), clave);
        }
    }

    @Test
    public void contratos09_10Y99NoLlevanRegistroPatronal() {
        for (String clave : new String[]{"09", "10", "99"}) {
            assertFalse(ReglasNomina.llevaRegistroPatronal(clave), clave);
        }
    }

    @Test
    public void sinContratoNoLlevaRegistroPatronal() {
        assertFalse(ReglasNomina.llevaRegistroPatronal(null));
        assertFalse(ReglasNomina.llevaRegistroPatronal(" "));
    }

    @Test
    public void claveConEspaciosSeRecorta() {
        assertTrue(ReglasNomina.llevaRegistroPatronal(" 01 "));
    }

    @Test
    public void unRfcNoEsRegistroPatronal() {
        assertTrue(ReglasNomina.pareceRfc("AFC060520V16"));
        assertTrue(ReglasNomina.pareceRfc("LIXE9603116K4"));
        assertTrue(ReglasNomina.pareceRfc(" afc060520v16 "));
    }

    @Test
    public void unRegistroPatronalNoPareceRfc() {
        assertFalse(ReglasNomina.pareceRfc("F1318728103"));
        assertFalse(ReglasNomina.pareceRfc("F1114501100"));
        assertFalse(ReglasNomina.pareceRfc(null));
        assertFalse(ReglasNomina.pareceRfc(""));
    }

    @Test
    public void conClabeNoVaElBanco() {
        assertFalse(ReglasNomina.llevaBanco("002180700000000001"));
        assertTrue(ReglasNomina.llevaBanco("4152313800000000"));
        assertTrue(ReglasNomina.llevaBanco(null));
    }
}
