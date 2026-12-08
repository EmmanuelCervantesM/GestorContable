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
 * PDF del recibo (el .jasper que va en el WAR): un dato del trabajador que el XML no trae no sale,
 * ni su etiqueta; el que sí trae, como la Antigüedad, sale con su etiqueta.
 */
public class ReciboNominaDatosXmlTest {

    private static final String JASPER = "RN_GC/web/resources/Reports/complemento_nomina.jasper";

    private static final String[] ETIQUETAS = {"Registro Patronal:", "Origen Recurso:", "NSS:", "Fecha Inicio Laboral:",
        "Antigüedad:", "Sindicalizado:", "Tipo Jornada:", "Departamento:", "Puesto:", "Riesgo del puesto:", "Banco:",
        "Cuenta Bancaria:", "Salario Base:", "Salario Diario Integrado:", "Forma de pago:"};

    private static List<String> textos(Map<String, Object> datos) throws Exception {
        Map<String, Object> parametros = new HashMap<>(datos);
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
    public void sinLosDatosNoSalenSusEtiquetas() throws Exception {
        Map<String, Object> asimilado = new HashMap<>();
        asimilado.put("CURP_Receptor", "IAMR021020HTLSXLA0");
        asimilado.put("NSS_Receptor", "");
        List<String> t = textos(asimilado);
        for (String etiqueta : ETIQUETAS) {
            assertFalse(t.contains(etiqueta), etiqueta);
        }
        assertTrue(t.contains("CURP:"), t.toString());
        assertTrue(t.contains("IAMR021020HTLSXLA0"), t.toString());
    }

    @Test
    public void conAntiguedadSaleConSuEtiqueta() throws Exception {
        Map<String, Object> sueldos = new HashMap<>();
        sueldos.put("antiguedad", "412 semanas (P412W)");
        sueldos.put("salarioBase", 120.2);
        sueldos.put("sindicalizado", "No");
        List<String> t = textos(sueldos);
        assertTrue(t.contains("Antigüedad:"), t.toString());
        assertTrue(t.contains("412 semanas (P412W)"), t.toString());
        assertTrue(t.contains("Salario Base:"), t.toString());
        assertTrue(t.contains("Sindicalizado:"), t.toString());
        assertFalse(t.contains("NSS:"), t.toString());
    }
}
