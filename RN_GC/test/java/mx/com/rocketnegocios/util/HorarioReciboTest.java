package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.testng.annotations.Test;

/** Horario de trabajo del recibo: el de la cuenta según el régimen del trabajador. */
public class HorarioReciboTest {

    private static RnGcUsuariosTbl cuenta(String sueldos, String asimilados) {
        RnGcUsuariosTbl u = new RnGcUsuariosTbl();
        u.setHorarioSueldos(sueldos);
        u.setHorarioAsimilados(asimilados);
        return u;
    }

    private static RnGcTrabajadoresTbl trabajador(String tipoRegimen) {
        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setTipoPersona(tipoRegimen);
        return t;
    }

    private final RnGcUsuariosTbl escuela = cuenta("LUNES A SÁBADO - DE 8:00AM A 4:00PM", "HORAS CLASE DE ACUERDO A MI CONTRATO.");

    @Test
    public void sueldosLlevaElHorarioDeSueldos() {
        assertEquals(HorarioRecibo.de(escuela, trabajador("02")), "LUNES A SÁBADO - DE 8:00AM A 4:00PM");
    }

    @Test
    public void asimiladosLlevaElHorarioDeAsimilados() {
        for (String regimen : new String[]{"05", "06", "07", "08", "09", "10", "11"}) {
            assertEquals(HorarioRecibo.de(escuela, trabajador(regimen)), "HORAS CLASE DE ACUERDO A MI CONTRATO.", regimen);
        }
    }

    @Test
    public void sinHorarioCapturadoNoSeImprime() {
        assertNull(HorarioRecibo.de(cuenta(null, "  "), trabajador("02")));
        assertNull(HorarioRecibo.de(cuenta(null, "  "), trabajador("09")));
    }

    @Test
    public void otrosRegimenesOSinDatosNoLlevanHorario() {
        assertNull(HorarioRecibo.de(escuela, trabajador("03")));
        assertNull(HorarioRecibo.de(escuela, trabajador(null)));
        assertNull(HorarioRecibo.de(null, trabajador("02")));
        assertNull(HorarioRecibo.de(escuela, null));
    }

    @Test
    public void seQuitanEspaciosDeLasOrillas() {
        assertEquals(HorarioRecibo.de(cuenta("  L A V  ", null), trabajador("02")), "L A V");
    }
}
