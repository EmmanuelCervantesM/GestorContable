package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcNomRiesgopuestoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipojornadaTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.testng.annotations.Test;

/**
 * El PDF del recibo solo muestra los datos del trabajador que lleva el XML de nómina: lo que el
 * XML no trae (de otro régimen u opcional sin capturar) no sale, y lo que trae, como la
 * Antigüedad, sí sale. Los XML son los de ejemplo del cliente (docs/assets, «CFDI TIPO ...»).
 */
public class ReceptorReciboPdfTest {

    private static final String ASIMILADO = "<cfdi:Comprobante xmlns:cfdi=\"http://www.sat.gob.mx/cfd/4\" xmlns:nomina12=\"http://www.sat.gob.mx/nomina12\">"
            + "<cfdi:Complemento><nomina12:Nomina>"
            + "<nomina12:Receptor ClaveEntFed=\"TLA\" Curp=\"IAMR021020HTLSXLA0\" NumEmpleado=\"208\" PeriodicidadPago=\"99\" TipoContrato=\"09\" TipoRegimen=\"09\" />"
            + "</nomina12:Nomina></cfdi:Complemento></cfdi:Comprobante>";

    private static final String SUELDOS = "<cfdi:Comprobante xmlns:cfdi=\"http://www.sat.gob.mx/cfd/4\" xmlns:nomina12=\"http://www.sat.gob.mx/nomina12\">"
            + "<cfdi:Complemento><nomina12:Nomina><nomina12:Emisor RegistroPatronal=\"F1318728103\" />"
            + "<nomina12:Receptor Antigüedad=\"P7Y10M16D\" ClaveEntFed=\"TLA\" Curp=\"CABO930225HTLHLR14\" FechaInicioRelLaboral=\"2018-10-16\" NumEmpleado=\"1\""
            + " NumSeguridadSocial=\"19169386455\" PeriodicidadPago=\"04\" Puesto=\"Mantenimiento\" RiesgoPuesto=\"1\" SalarioBaseCotApor=\"120.2\""
            + " SalarioDiarioIntegrado=\"334.82\" Sindicalizado=\"No\" TipoContrato=\"04\" TipoJornada=\"01\" TipoRegimen=\"02\" />"
            + "</nomina12:Nomina></cfdi:Complemento></cfdi:Comprobante>";

    /** Lo que hoy llena el controlador con los datos del trabajador, antes de revisar el XML. */
    private static Map<String, Object> parametrosDelTrabajador() {
        Map<String, Object> p = new HashMap<>();
        p.put("NSS_Receptor", "");
        p.put("puesto", "Mantenimiento");
        p.put("riesgoPuesto", "1 - Clase I");
        p.put("tipoJornada", "01 - Diurna");
        p.put("banco", "002");
        p.put("cuentaBancaria", "");
        p.put("registroPatronal", "F1318728103");
        p.put("fechaInicioLaboral", new Date());
        p.put("salarioBase", 1.0);
        p.put("salarioDiario", 1.0);
        p.put("sindicalizado", "N");
        p.put("CURP_Receptor", "IAMR021020HTLSXLA0");
        return p;
    }

    @Test
    public void elAsimiladoNoMuestraLoQueSuXmlNoTrae() {
        Map<String, Object> p = parametrosDelTrabajador();
        ReceptorReciboPdf.soloLoDelXml(p, ReceptorReciboPdf.datosDelXml(ASIMILADO));
        for (String clave : new String[]{"NSS_Receptor", "puesto", "riesgoPuesto", "tipoJornada", "banco", "cuentaBancaria",
            "registroPatronal", "fechaInicioLaboral", "salarioBase", "salarioDiario", "sindicalizado", "antiguedad",
            "departamento", "origenRecurso"}) {
            assertNull(p.get(clave), clave);
        }
        assertEquals(p.get("CURP_Receptor"), "IAMR021020HTLSXLA0");
    }

    @Test
    public void elDeSueldosMuestraLosDatosDeSuXml() throws Exception {
        Map<String, Object> p = parametrosDelTrabajador();
        p.remove("tipoJornada");
        ReceptorReciboPdf.soloLoDelXml(p, ReceptorReciboPdf.datosDelXml(SUELDOS));
        assertEquals(p.get("antiguedad"), "P7Y10M16D");
        assertEquals(p.get("NSS_Receptor"), "19169386455");
        assertEquals(p.get("salarioBase"), 120.2);
        assertEquals(p.get("salarioDiario"), 334.82);
        assertEquals(p.get("sindicalizado"), "No");
        assertEquals(p.get("fechaInicioLaboral"), new SimpleDateFormat("yyyy-MM-dd").parse("2018-10-16"));
        assertEquals(p.get("registroPatronal"), "F1318728103");
        assertEquals(p.get("tipoJornada"), "01");
        assertEquals(p.get("riesgoPuesto"), "1 - Clase I");
        assertEquals(p.get("puesto"), "Mantenimiento");
        assertNull(p.get("banco"));
    }

    @Test
    public void laAntiguedadEnSemanasSeLeeEnSemanas() {
        assertEquals(ReceptorReciboPdf.antiguedadParaMostrar("P412W"), "412 semanas (P412W)");
        assertEquals(ReceptorReciboPdf.antiguedadParaMostrar("P1W"), "1 semana (P1W)");
        assertEquals(ReceptorReciboPdf.antiguedadParaMostrar("P7Y10M16D"), "P7Y10M16D");
    }

    @Test
    public void xmlIlegibleNoTraeDatos() {
        assertTrue(ReceptorReciboPdf.datosDelXml("no es xml").isEmpty());
        assertTrue(ReceptorReciboPdf.datosDelXml(null).isEmpty());
    }

    private static RnGcTrabajadoresTbl trabajador() throws Exception {
        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setNss("19169386455");
        t.setFechaInicio(new SimpleDateFormat("yyyy-MM-dd").parse("2026-01-01"));
        t.setSdi("334.82");
        t.setSalarioBase("120.20");
        RnGcNomRiesgopuestoTbl riesgo = new RnGcNomRiesgopuestoTbl();
        riesgo.setCveRiesgoPuesto("1");
        t.setRiesgoPuestoTblId(riesgo);
        RnGcNomTipojornadaTbl jornada = new RnGcNomTipojornadaTbl();
        jornada.setCveTipoJornada("01");
        t.setTipoJornadaTblId(jornada);
        t.setSindicalizado("N");
        t.setPuesto("Mantenimiento");
        t.setCuentaBancaria("");
        return t;
    }

    @Test
    public void laVistaPreviaSigueLasReglasDelXml() throws Exception {
        Date finPeriodo = new SimpleDateFormat("yyyy-MM-dd").parse("2026-01-14");
        Map<String, String> conContrato01 = ReceptorReciboPdf.datosEsperados(trabajador(), "01", "F1318728103", finPeriodo);
        assertEquals(conContrato01.get("Antigüedad"), "P2W");
        assertEquals(conContrato01.get("NumSeguridadSocial"), "19169386455");
        assertEquals(conContrato01.get("FechaInicioRelLaboral"), "2026-01-01");
        assertEquals(conContrato01.get("SalarioDiarioIntegrado"), "334.82");
        assertEquals(conContrato01.get("RiesgoPuesto"), "1");
        assertEquals(conContrato01.get("RegistroPatronal"), "F1318728103");
        assertEquals(conContrato01.get("SalarioBaseCotApor"), "120.20");
        assertEquals(conContrato01.get("TipoJornada"), "01");
        assertEquals(conContrato01.get("Sindicalizado"), "No");
        assertEquals(conContrato01.get("Puesto"), "Mantenimiento");
        assertFalse(conContrato01.containsKey("CuentaBancaria"));

        Map<String, String> conContrato09 = ReceptorReciboPdf.datosEsperados(trabajador(), "09", "F1318728103", finPeriodo);
        for (String sinRegistro : new String[]{"Antigüedad", "NumSeguridadSocial", "FechaInicioRelLaboral", "SalarioDiarioIntegrado",
            "RiesgoPuesto", "RegistroPatronal"}) {
            assertFalse(conContrato09.containsKey(sinRegistro), sinRegistro);
        }
    }
}
