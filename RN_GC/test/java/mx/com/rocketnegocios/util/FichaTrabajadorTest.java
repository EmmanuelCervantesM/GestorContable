package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.testng.annotations.Test;

/**
 * Al capturar el número de empleado en «Timbrar Nómina» se llenan solos los 10 campos
 * que la plantilla marca como «PANTALLA».
 */
public class FichaTrabajadorTest {

    private static RnGcTrabajadoresTbl trabajador() throws Exception {
        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setNoTrabajador("49");
        t.setTipoEmpleado("Salariado");
        t.setNombreCompleto("PRUEBA LOCAL UNO");
        t.setCurp("PULU800101HDFRRR09");
        t.setRfc("PULU800101AB1");
        t.setNss("12345678901");
        t.setFechaInicio(new SimpleDateFormat("dd/MM/yyyy").parse("23/01/2019"));
        t.setSalarioBase("317");
        t.setSdi("333.9278");
        t.setSindicalizado("N");
        return t;
    }

    @Test
    public void tieneLosDiezCamposEnElOrdenDeLaPlantilla() throws Exception {
        Map<String, String> f = FichaTrabajador.de(trabajador());
        assertEquals(new ArrayList<>(f.keySet()), Arrays.asList("No. empleado", "SYS / ASIM", "Nombre", "CURP", "RFC",
                "NSS", "Fecha de inicio", "Salario base", "SDI", "Sindicalizado"));
    }

    @Test
    public void muestraLosValoresDelTrabajador() throws Exception {
        Map<String, String> f = FichaTrabajador.de(trabajador());
        assertEquals(f.get("No. empleado"), "49");
        assertEquals(f.get("SYS / ASIM"), "Salariado");
        assertEquals(f.get("Nombre"), "PRUEBA LOCAL UNO");
        assertEquals(f.get("CURP"), "PULU800101HDFRRR09");
        assertEquals(f.get("RFC"), "PULU800101AB1");
        assertEquals(f.get("NSS"), "12345678901");
        assertEquals(f.get("Fecha de inicio"), "23/01/2019");
        assertEquals(f.get("Salario base"), "317.00");
        assertEquals(f.get("SDI"), "333.93");
        assertEquals(f.get("Sindicalizado"), "No");
    }

    @Test
    public void sindicalizadoSiConCualquierFormaGuardada() throws Exception {
        RnGcTrabajadoresTbl t = trabajador();
        for (String valor : new String[]{"S", "Si", "Sí", "SI"}) {
            t.setSindicalizado(valor);
            assertEquals(FichaTrabajador.de(t).get("Sindicalizado"), "Sí", valor);
        }
    }

    @Test
    public void unAsimiladoSinDatosDeSueldosDejaLosCamposVacios() throws Exception {
        RnGcTrabajadoresTbl t = trabajador();
        t.setTipoEmpleado("Asimilado");
        t.setNss(null);
        t.setFechaInicio(null);
        t.setSalarioBase("");
        t.setSdi(null);
        t.setSindicalizado(null);
        Map<String, String> f = FichaTrabajador.de(t);
        assertEquals(f.get("SYS / ASIM"), "Asimilado");
        assertEquals(f.get("NSS"), "");
        assertEquals(f.get("Fecha de inicio"), "");
        assertEquals(f.get("Salario base"), "");
        assertEquals(f.get("SDI"), "");
        assertEquals(f.get("Sindicalizado"), "");
    }

    @Test
    public void elReciboLlevaElSdiSoloConSueldos() throws Exception {
        RnGcTrabajadoresTbl t = trabajador();
        t.setTipoPersona("02");
        assertEquals(FichaTrabajador.sdiDelRecibo(t), new java.math.BigDecimal("333.9278"));
        t.setTipoPersona("09");
        assertNull(FichaTrabajador.sdiDelRecibo(t));
    }

    @Test
    public void sinSdiCapturadoElReciboQuedaSinSdi() throws Exception {
        RnGcTrabajadoresTbl t = trabajador();
        t.setTipoPersona("02");
        t.setSdi("");
        assertNull(FichaTrabajador.sdiDelRecibo(t));
        t.setSdi(null);
        assertNull(FichaTrabajador.sdiDelRecibo(t));
    }

    @Test
    public void elNumeroCapturadoSeLimpia() {
        assertEquals(FichaTrabajador.numero(" 49 "), "49");
        assertNull(FichaTrabajador.numero("   "));
        assertNull(FichaTrabajador.numero(null));
    }
}
