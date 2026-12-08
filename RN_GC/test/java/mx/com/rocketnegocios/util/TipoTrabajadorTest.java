package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomRiesgopuestoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipojornadaTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimenTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimencontratacionTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.testng.annotations.Test;

/**
 * Datos del trabajador según su tipo («Información nómina 12092026», tabla de obligatorios): el
 * asimilado no lleva NSS, fecha de inicio laboral, salario base, SDI, riesgo del puesto, puesto,
 * tipo de jornada ni sindicalizado; el salariado lleva todos. El régimen de contratación se limita
 * al tipo, y el tipo de contrato al régimen (Matriz de errores de nómina 1.2: NOM57, contrato 01 a 08
 * solo con régimen 02, 03 o 04; NOM58, contrato 09 o mayor solo con régimen 05 a 99).
 */
public class TipoTrabajadorTest {

    private static RnGcTrabajadoresTbl conDatosDeSueldos(String tipo) {
        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setTipoEmpleado(tipo);
        t.setCurp("IAMR021020HTLSXLA0");
        t.setNss("19169386455");
        t.setFechaInicio(new Date());
        t.setSalarioBase("120.20");
        t.setSdi("334.82");
        t.setRiesgoPuestoTblId(new RnGcNomRiesgopuestoTbl());
        t.setPuesto("Mantenimiento");
        t.setTipoJornadaTblId(new RnGcNomTipojornadaTbl());
        t.setSindicalizado("N");
        return t;
    }

    private static RnGcNomTiporegimenTbl regimen(String clave) {
        RnGcNomTiporegimenTbl r = new RnGcNomTiporegimenTbl();
        r.setCveTipoRegimen(clave);
        return r;
    }

    private static List<String> claves(List<RnGcNomTiporegimenTbl> regimenes) {
        List<String> claves = new ArrayList<>();
        for (RnGcNomTiporegimenTbl r : regimenes) {
            claves.add(r.getCveTipoRegimen());
        }
        return claves;
    }

    @Test
    public void alAsimiladoSeLeQuitanLosDatosDeSueldos() {
        RnGcTrabajadoresTbl t = conDatosDeSueldos("Asimilado");
        TipoTrabajador.quitarDatosQueNoLleva(t);
        assertEquals(t.getNss(), "");
        assertNull(t.getFechaInicio());
        assertNull(t.getSalarioBase());
        assertEquals(t.getSdi(), "");
        assertNull(t.getRiesgoPuestoTblId());
        assertNull(t.getPuesto());
        assertNull(t.getTipoJornadaTblId());
        assertNull(t.getSindicalizado());
        assertEquals(t.getCurp(), "IAMR021020HTLSXLA0");
    }

    @Test
    public void alSalariadoNoSeLeQuitaNada() {
        RnGcTrabajadoresTbl t = conDatosDeSueldos("Salariado");
        TipoTrabajador.quitarDatosQueNoLleva(t);
        assertEquals(t.getNss(), "19169386455");
        assertEquals(t.getSalarioBase(), "120.20");
        assertEquals(t.getSdi(), "334.82");
        assertEquals(t.getPuesto(), "Mantenimiento");
        assertEquals(t.getSindicalizado(), "N");
        assertTrue(t.getFechaInicio() != null && t.getTipoJornadaTblId() != null && t.getRiesgoPuestoTblId() != null);
    }

    @Test
    public void esAsimiladoSinImportarMayusculas() {
        assertTrue(TipoTrabajador.esAsimilado("asimilado "));
        assertFalse(TipoTrabajador.esAsimilado("Salariado"));
        assertFalse(TipoTrabajador.esAsimilado(null));
    }

    @Test
    public void soloLosRegimenesDelTipo() {
        List<RnGcNomTiporegimenTbl> todos = Arrays.asList(regimen("02"), regimen("03"), regimen("05"),
                regimen("09"), regimen("13"), regimen("99"));
        assertEquals(claves(TipoTrabajador.regimenesDelTipo(todos, "Salariado")), Arrays.asList("02", "03", "13"));
        assertEquals(claves(TipoTrabajador.regimenesDelTipo(todos, "Asimilado")), Arrays.asList("05", "09", "99"));
    }

    @Test
    public void sinTipoElegidoSeMuestranTodos() {
        List<RnGcNomTiporegimenTbl> todos = Arrays.asList(regimen("02"), regimen("09"));
        assertEquals(claves(TipoTrabajador.regimenesDelTipo(todos, null)), Arrays.asList("02", "09"));
    }

    @Test
    public void unRegimenDeOtroTipoNoSeConserva() {
        assertFalse(TipoTrabajador.regimenCorresponde("Asimilado", "02"));
        assertTrue(TipoTrabajador.regimenCorresponde("Asimilado", "09"));
        assertTrue(TipoTrabajador.regimenCorresponde("Salariado", null));
    }

    private static List<RnGcNomTiporegimencontratacionTbl> catalogoContratacion() {
        List<RnGcNomTiporegimencontratacionTbl> l = new ArrayList<>();
        for (String c : new String[]{"2", "3", "4", "5", "6", "7", "8", "9", "10"}) {
            RnGcNomTiporegimencontratacionTbl r = new RnGcNomTiporegimencontratacionTbl();
            r.setCveTipoRegimenContratacion(c);
            l.add(r);
        }
        return l;
    }

    private static List<RnGcNomTipocontratoTbl> catalogoContratos() {
        List<RnGcNomTipocontratoTbl> l = new ArrayList<>();
        for (String c : new String[]{"01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "99"}) {
            RnGcNomTipocontratoTbl t = new RnGcNomTipocontratoTbl();
            t.setCveTipoContrato(c);
            l.add(t);
        }
        return l;
    }

    private static List<String> clavesContratacion(List<RnGcNomTiporegimencontratacionTbl> l) {
        List<String> c = new ArrayList<>();
        for (RnGcNomTiporegimencontratacionTbl r : l) {
            c.add(r.getCveTipoRegimenContratacion());
        }
        return c;
    }

    private static List<String> clavesContrato(List<RnGcNomTipocontratoTbl> l) {
        List<String> c = new ArrayList<>();
        for (RnGcNomTipocontratoTbl t : l) {
            c.add(t.getCveTipoContrato());
        }
        return c;
    }

    @Test
    public void elRegimenDeContratacionSeLimitaAlTipo() {
        assertEquals(clavesContratacion(TipoTrabajador.regimenesContratacionDelTipo(catalogoContratacion(), "Salariado")),
                Arrays.asList("2", "3", "4"));
        assertEquals(clavesContratacion(TipoTrabajador.regimenesContratacionDelTipo(catalogoContratacion(), "Asimilado")),
                Arrays.asList("5", "6", "7", "8", "9", "10"));
        assertEquals(TipoTrabajador.regimenesContratacionDelTipo(catalogoContratacion(), null).size(), 9);
    }

    @Test
    public void elTipoDeContratoSeLimitaAlRegimen() {
        List<String> laborales = Arrays.asList("01", "02", "03", "04", "05", "06", "07", "08");
        List<String> sinRelacion = Arrays.asList("09", "10", "99");
        assertEquals(clavesContrato(TipoTrabajador.contratosPermitidos(catalogoContratos(), "Salariado", "02")), laborales);
        assertEquals(clavesContrato(TipoTrabajador.contratosPermitidos(catalogoContratos(), "Salariado", "13")), sinRelacion);
        assertEquals(clavesContrato(TipoTrabajador.contratosPermitidos(catalogoContratos(), "Asimilado", "09")), sinRelacion);
        // Sin régimen elegido: el asimilado nunca lleva contrato laboral; al salariado se le muestran todos.
        assertEquals(clavesContrato(TipoTrabajador.contratosPermitidos(catalogoContratos(), "Asimilado", null)), sinRelacion);
        assertEquals(TipoTrabajador.contratosPermitidos(catalogoContratos(), "Salariado", null).size(), 11);
    }

    @Test
    public void unContratoQueNoVaConElRegimenSeRechaza() {
        assertTrue(TipoTrabajador.errorContrato("Asimilado", "09", "01").contains("NOM57"));
        assertTrue(TipoTrabajador.errorContrato("Salariado", "02", "09").contains("NOM58"));
        assertNull(TipoTrabajador.errorContrato("Salariado", "02", "01"));
        assertNull(TipoTrabajador.errorContrato("Asimilado", "09", "09"));
        assertNull(TipoTrabajador.errorContrato("Salariado", "02", null));
    }

    @Test
    public void unRegimenDeContratacionDeOtroTipoSeRechaza() {
        assertTrue(TipoTrabajador.errorRegimenContratacion("Asimilado", "2").contains("Asimilado"));
        assertNull(TipoTrabajador.errorRegimenContratacion("Salariado", "2"));
        assertNull(TipoTrabajador.errorRegimenContratacion("Asimilado", "9"));
        assertNull(TipoTrabajador.errorRegimenContratacion("Asimilado", null));
        assertFalse(TipoTrabajador.regimenContratacionCorresponde("Salariado", "5"));
    }
}
