package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import mx.com.rocketnegocios.entities.RnGcNomPercepcionesTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import org.testng.annotations.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** CTR-15.8: nodo SeparacionIndemnizacion (guía de llenado de nómina, páginas 62 a 64). */
public class SeparacionIndemnizacionNominaTest {

    private static Date fecha(String f) throws Exception {
        return new SimpleDateFormat("yyyy-MM-dd").parse(f);
    }

    private static RnGcNomSolicitudesLineasTbl percepcion(String clave, String gravado, String exento) {
        RnGcNomPercepcionesTbl p = new RnGcNomPercepcionesTbl();
        p.setCveTipoPercepcion(clave);
        RnGcNomSolicitudesLineasTbl l = new RnGcNomSolicitudesLineasTbl();
        l.setPercepcionId(p);
        l.setTotalGravado(new BigDecimal(gravado));
        l.setTotalExento(new BigDecimal(exento));
        return l;
    }

    @Test
    public void anosDeServicioRedondeanComoPideLaGuia() throws Exception {
        // «10 años, 6 meses y 4 días» → 11.
        assertEquals(SeparacionIndemnizacionNomina.anosDeServicio(fecha("2016-01-01"), fecha("2026-07-05")), 11);
        // Fracción de 6 meses o menos no cuenta.
        assertEquals(SeparacionIndemnizacionNomina.anosDeServicio(fecha("2016-01-01"), fecha("2026-07-01")), 10);
        // De 1 día a 6 meses → 0.
        assertEquals(SeparacionIndemnizacionNomina.anosDeServicio(fecha("2026-01-01"), fecha("2026-05-15")), 0);
    }

    @Test
    public void acumulableEsElMenorYNoAcumulableLaDiferencia() throws Exception {
        // Ejemplo de la guía: gravado 1,500,000 y último sueldo 40,000.
        List<RnGcNomSolicitudesLineasTbl> lineas = Arrays.asList(percepcion("025", "1500000.00", "0.00"));
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(lineas,
                fecha("2016-01-01"), fecha("2026-07-05"), new BigDecimal("40000.00"));
        assertEquals(c.getTotalPagado(), new BigDecimal("1500000.00"));
        assertEquals(c.getIngresoAcumulable(), new BigDecimal("40000.00"));
        assertEquals(c.getIngresoNoAcumulable(), new BigDecimal("1460000.00"));
        assertEquals(c.getNumAnosServicio(), 11);
    }

    @Test
    public void gravadoMenorAlUltimoSueldoEsTodoAcumulable() throws Exception {
        List<RnGcNomSolicitudesLineasTbl> lineas = Arrays.asList(
                percepcion("022", "3000.00", "2000.00"), percepcion("025", "5000.00", "4000.00"));
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(lineas,
                fecha("2020-03-01"), fecha("2026-03-01"), new BigDecimal("12500.00"));
        assertEquals(c.getTotalPagado(), new BigDecimal("14000.00"));
        assertEquals(c.getIngresoAcumulable(), new BigDecimal("8000.00"));
        assertEquals(c.getIngresoNoAcumulable(), new BigDecimal("0.00"));
    }

    @Test
    public void separaLosSueldosDeLaIndemnizacion() throws Exception {
        List<RnGcNomSolicitudesLineasTbl> lineas = Arrays.asList(
                percepcion("001", "1000.00", "0.00"), percepcion("025", "5000.00", "1000.00"));
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(lineas,
                fecha("2020-03-01"), fecha("2026-03-01"), new BigDecimal("9000.00"));
        assertEquals(c.getTotalSueldos(), new BigDecimal("1000.00"));
        assertEquals(c.getTotalPagado(), new BigDecimal("6000.00"));
        assertTrue(c.hayIndemnizacion());
        assertTrue(c.haySueldos());
    }

    @Test
    public void totalPercepcionesSumaGravadoYExentoDeTodas() {
        // NOM37: TotalPercepciones = TotalSueldos + TotalSeparacionIndemnizacion + TotalJubilacionPensionRetiro,
        // y cada uno es gravado más exento. El finiquito de prueba del 29/11 salía con 40,000 en vez de 60,000.
        List<RnGcNomSolicitudesLineasTbl> lineas = Arrays.asList(
                percepcion("001", "1000.00", "0.00"), percepcion("002", "1500.00", "2000.50"), percepcion("025", "40000.00", "20000.00"));
        assertEquals(SeparacionIndemnizacionNomina.totalPercepciones(lineas), new BigDecimal("64500.50"));
        assertEquals(SeparacionIndemnizacionNomina.totalPercepciones(null), new BigDecimal("0.00"));
    }

    @Test
    public void totalSueldosIncluyeElExentoSinIndemnizacion() throws Exception {
        // Aguinaldo con parte exenta: TotalSueldos también lleva el exento (NOM37).
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(
                Arrays.asList(percepcion("001", "1000.00", "0.00"), percepcion("002", "1500.00", "2000.50")),
                fecha("2020-03-01"), fecha("2026-03-01"), BigDecimal.ONE);
        assertEquals(c.getTotalSueldos(), new BigDecimal("4500.50"));
        assertTrue(c.haySueldos());
    }

    @Test
    public void sinIndemnizacionNoHayCalculo() throws Exception {
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(
                Arrays.asList(percepcion("001", "1000.00", "0.00")), fecha("2020-03-01"), fecha("2026-03-01"), BigDecimal.ONE);
        assertFalse(c.hayIndemnizacion());
    }

    @Test
    public void umaSegunLaFechaDePago() throws Exception {
        assertEquals(SeparacionIndemnizacionNomina.umaDiaria(fecha("2026-01-31")), new BigDecimal("113.14"));
        assertEquals(SeparacionIndemnizacionNomina.umaDiaria(fecha("2026-02-01")), new BigDecimal("117.31"));
        assertNull(SeparacionIndemnizacionNomina.umaDiaria(fecha("2027-02-01")));
    }

    @Test
    public void avisaSiElExentoPasaDe90UmaPorAno() throws Exception {
        // 6 años × 90 × 117.31 = 63,347.40 de exento máximo.
        List<RnGcNomSolicitudesLineasTbl> pasa = Arrays.asList(percepcion("025", "10000.00", "63347.41"));
        String aviso = SeparacionIndemnizacionNomina.calcular(pasa, fecha("2020-03-01"), fecha("2026-03-01"),
                new BigDecimal("9000.00")).getAviso();
        assertNotNull(aviso);
        assertTrue(aviso.contains("63347.41") && aviso.contains("63347.40"), aviso);
        List<RnGcNomSolicitudesLineasTbl> justo = Arrays.asList(percepcion("025", "10000.00", "63347.40"));
        assertNull(SeparacionIndemnizacionNomina.calcular(justo, fecha("2020-03-01"), fecha("2026-03-01"),
                new BigDecimal("9000.00")).getAviso());
    }

    @Test
    public void agregaElNodoAlFinalDePercepciones() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element percepciones = doc.createElement("nomina12:Percepciones");
        percepciones.appendChild(doc.createElement("nomina12:Percepcion"));
        doc.appendChild(percepciones);
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(
                Arrays.asList(percepcion("025", "1500000.00", "0.00")), fecha("2016-01-01"), fecha("2026-07-05"),
                new BigDecimal("40000.00"));
        SeparacionIndemnizacionNomina.agregar(doc, percepciones, c);
        Element nodo = (Element) percepciones.getLastChild();
        assertEquals(nodo.getTagName(), "nomina12:SeparacionIndemnizacion");
        assertEquals(nodo.getAttribute("TotalPagado"), "1500000.00");
        assertEquals(nodo.getAttribute("NumAñosServicio"), "11");
        assertEquals(nodo.getAttribute("UltimoSueldoMensOrd"), "40000.00");
        assertEquals(nodo.getAttribute("IngresoAcumulable"), "40000.00");
        assertEquals(nodo.getAttribute("IngresoNoAcumulable"), "1460000.00");
    }

    @Test
    public void ultimoSueldoUsaElCapturadoOSalarioPorTreinta() {
        // Pregunta 10 del contador (01/12/2026): se propone salario × 30 y el usuario lo puede cambiar.
        assertEquals(SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(null, "500.00"), new BigDecimal("15000.00"));
        assertEquals(SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(BigDecimal.ZERO, " 500 "), new BigDecimal("15000.00"));
        assertEquals(SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(new BigDecimal("15200.00"), "500.00"),
                new BigDecimal("15200.00"));
        assertEquals(SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(null, "no es numero"), new BigDecimal("0.00"));
        assertEquals(SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(null, null), new BigDecimal("0.00"));
    }
}
