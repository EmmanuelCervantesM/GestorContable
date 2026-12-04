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
 * PDF del recibo de nómina (el .jasper que va en el WAR): «Serie:» y su valor solo salen si el
 * recibo tiene serie.
 */
public class ReciboNominaSerieTest {

    private static final String JASPER = "RN_GC/web/resources/Reports/complemento_nomina.jasper";

    private static List<String> textos(String serie) throws Exception {
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("NoSerie_CSD", serie);
        parametros.put("Folio_Fiscal", "15");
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
    public void conSerieSaleLaEtiquetaYLaSerie() throws Exception {
        List<String> t = textos("NOM");
        assertTrue(t.contains("Serie:"), "falta la etiqueta: " + t);
        assertTrue(t.contains("NOM"), "falta la serie: " + t);
    }

    @Test
    public void sinSerieNoSaleLaEtiqueta() throws Exception {
        List<String> t = textos(SerieComprobante.efectiva("-"));
        assertFalse(t.contains("Serie:"), "no debe salir la etiqueta: " + t);
        assertFalse(t.contains("-"), "no debe salir el guion: " + t);
        assertTrue(t.contains("Folio:"), "el folio sigue saliendo: " + t);
    }
}
