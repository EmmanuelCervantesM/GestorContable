package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRPrintElement;
import net.sf.jasperreports.engine.JRPrintPage;
import net.sf.jasperreports.engine.JRPrintText;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.testng.annotations.Test;

/**
 * PDF del recibo de nómina (el .jasper que va en el WAR): las leyendas de horas extras y de adeudo
 * salen con el texto que manda la cuenta y no salen si no llegan; el horario de trabajo solo si la
 * cuenta lo capturó, con el texto como el recibo actual del cliente.
 */
public class ReciboNominaLeyendaTest {

    private static final String JASPER = "RN_GC/web/resources/Reports/complemento_nomina.jasper";

    private static List<String> textos(String horario) throws Exception {
        return textos(horario, LeyendasRecibo.SUGERIDA_HORAS_EXTRAS, LeyendasRecibo.SUGERIDA_ADEUDO);
    }

    private static List<String> textos(String horario, String horasExtras, String adeudo) throws Exception {
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("horarioTrabajo", horario);
        parametros.put("leyendaHorasExtras", horasExtras);
        parametros.put("leyendaAdeudo", adeudo);
        parametros.put("listaPercepciones", new ArrayList<>());
        parametros.put("listaDeducciones", new ArrayList<>());
        JasperPrint print = JasperFillManager.fillReport(new File(JASPER).getPath(), parametros, new JREmptyDataSource());
        List<String> textos = new ArrayList<>();
        for (JRPrintPage pagina : print.getPages()) {
            for (JRPrintElement e : pagina.getElements()) {
                if (e instanceof JRPrintText && ((JRPrintText) e).getFullText() != null) {
                    textos.add(((JRPrintText) e).getFullText().trim());
                }
            }
        }
        return textos;
    }

    @Test
    public void lasLeyendasSugeridasSalen() throws Exception {
        List<String> t = textos(null);
        assertTrue(t.contains("HORAS EXTRAS TRABAJADAS EN EL PERIODO: NINGUNA."), t.toString());
        assertTrue(t.contains("NO SE ME ADEUDAN HORAS EXTRAS, NI ALGÚN OTRA CANTIDAD POR CONCEPTO DE INGRESOS."), t.toString());
    }

    @Test
    public void conHorarioSaleComoEnSuRecibo() throws Exception {
        assertTrue(textos("LUNES A SÁBADO - DE 8:00AM A 4:00PM").contains("HORARIO DE TRABAJO: LUNES A SÁBADO - DE 8:00AM A 4:00PM"));
        assertTrue(textos("HORAS CLASE DE ACUERDO A MI CONTRATO.").contains("HORARIO DE TRABAJO: HORAS CLASE DE ACUERDO A MI CONTRATO."));
    }

    @Test
    public void sinHorarioNoSaleLaLinea() throws Exception {
        for (String t : textos(null)) {
            assertFalse(t.startsWith("HORARIO DE TRABAJO"), t);
        }
    }

    @Test
    public void lasLeyendasEditadasSalenConSuTexto() throws Exception {
        List<String> t = textos(null, "HORAS EXTRAS: LAS DEL CONTRATO.", "SIN ADEUDOS.");
        assertTrue(t.contains("HORAS EXTRAS: LAS DEL CONTRATO."), t.toString());
        assertTrue(t.contains("SIN ADEUDOS."), t.toString());
        assertFalse(t.contains(LeyendasRecibo.SUGERIDA_HORAS_EXTRAS), t.toString());
    }

    @Test
    public void lasLeyendasApagadasNoSalen() throws Exception {
        List<String> t = textos(null, null, null);
        assertFalse(t.contains(LeyendasRecibo.SUGERIDA_HORAS_EXTRAS), t.toString());
        assertFalse(t.contains(LeyendasRecibo.SUGERIDA_ADEUDO), t.toString());
    }
}
