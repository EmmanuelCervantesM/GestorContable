package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/**
 * Cliente («Información nómina 12092026»): «DEL 02 AL 04, 12 Y 13, LOS DATOS OBLIGATORIOS SERAN LOS
 * DEL TIMBRE SUELDOS Y SALARIOS»; «DEL 05 AL 11 Y 99 LOS DATOS OBLIGATORIOS SERAN LOS DEL TIMBRE
 * ASIMILADOS».
 */
public class TipoTrabajadorRegimenTest {

    @Test
    public void regimenesDeSueldosPidenSalariado() {
        for (String clave : new String[]{"02", "03", "04", "12", "13", "2", "13 "}) {
            assertEquals(ReglasNomina.tipoTrabajadorPorRegimen(clave), "Salariado", clave);
        }
    }

    @Test
    public void regimenesDeAsimiladosPidenAsimilado() {
        for (String clave : new String[]{"05", "06", "07", "08", "09", "10", "11", "99", "9"}) {
            assertEquals(ReglasNomina.tipoTrabajadorPorRegimen(clave), "Asimilado", clave);
        }
    }

    @Test
    public void claveDesconocidaNoDecide() {
        assertNull(ReglasNomina.tipoTrabajadorPorRegimen(null));
        assertNull(ReglasNomina.tipoTrabajadorPorRegimen(""));
        assertNull(ReglasNomina.tipoTrabajadorPorRegimen("01"));
        assertNull(ReglasNomina.tipoTrabajadorPorRegimen("abc"));
    }

    @Test
    public void tipoQueNoCorrespondeAlRegimenDaMensaje() {
        String error = ReglasNomina.revisarTipoTrabajador("Asimilado", "13");
        assertTrue(error.contains("régimen 13") && error.contains("Salariado"), error);
        assertTrue(ReglasNomina.revisarTipoTrabajador("Salariado", "09").contains("Asimilado"));
    }

    @Test
    public void tipoQueCorrespondeOClaveDesconocidaNoDaMensaje() {
        assertNull(ReglasNomina.revisarTipoTrabajador("Salariado", "02"));
        assertNull(ReglasNomina.revisarTipoTrabajador("salariado", "13"));
        assertNull(ReglasNomina.revisarTipoTrabajador("Asimilado", "99"));
        assertNull(ReglasNomina.revisarTipoTrabajador("Asimilado", null));
    }
}
