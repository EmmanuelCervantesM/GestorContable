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
}
