package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Datos del XML timbrado del recibo de nómina que la plantilla no tiene en su propio campo. */
public final class NominaPdf {

    /** Régimen que lleva todo receptor de nómina en el XML. */
    public static final String REGIMEN_RECEPTOR = "605 - Sueldos y Salarios e Ingresos Asimilados a Salarios";

    // Descripciones de catNomina
    private static final Map<String, String> PERIODICIDAD = new HashMap<>();
    private static final Map<String, String> TIPO_HORAS = new HashMap<>();
    private static final Map<String, String> INCAPACIDAD = new HashMap<>();

    static {
        PERIODICIDAD.put("01", "Diario");
        PERIODICIDAD.put("02", "Semanal");
        PERIODICIDAD.put("03", "Catorcenal");
        PERIODICIDAD.put("04", "Quincenal");
        PERIODICIDAD.put("05", "Mensual");
        PERIODICIDAD.put("06", "Bimestral");
        PERIODICIDAD.put("07", "Unidad obra");
        PERIODICIDAD.put("08", "Comisión");
        PERIODICIDAD.put("09", "Precio alzado");
        PERIODICIDAD.put("10", "Decenal");
        PERIODICIDAD.put("99", "Otra Periodicidad");
        TIPO_HORAS.put("01", "Dobles");
        TIPO_HORAS.put("02", "Triples");
        TIPO_HORAS.put("03", "Simples");
        INCAPACIDAD.put("01", "Riesgo de trabajo");
        INCAPACIDAD.put("02", "Enfermedad en general");
        INCAPACIDAD.put("03", "Maternidad");
        INCAPACIDAD.put("04", "Licencia por cuidados médicos de hijos diagnosticados con cáncer");
    }

    private NominaPdf() {
    }

    /**
     * Código postal y régimen del receptor (el código postal lo pide el artículo 29-A, fracción IV, del CFF) y el
     * detalle del recibo. Sin XML no cambia nada.
     */
    public static void ponerEnReporte(Map<String, Object> parametros, String xml) {
        Document doc = ReglasNomina.leer(xml);
        if (doc == null) {
            return;
        }
        Element receptor = (Element) doc.getElementsByTagNameNS(RespuestaPac.NS_CFDI, "Receptor").item(0);
        if (receptor != null) {
            String regimen = receptor.getAttribute("RegimenFiscalReceptor");
            parametros.put("CodigoPostalReceptor", receptor.getAttribute("DomicilioFiscalReceptor"));
            parametros.put("RegimenFiscalReceptor", "605".equals(regimen) ? REGIMEN_RECEPTOR : regimen);
        }
        parametros.put("detalleNomina", detalle(doc));
    }

    private static String detalle(Document doc) {
        StringBuilder texto = new StringBuilder();
        NodeList relacionados = doc.getElementsByTagNameNS(RespuestaPac.NS_CFDI, "CfdiRelacionado");
        for (int i = 0; i < relacionados.getLength(); i++) {
            PagoPdf.renglon(texto, PagoPdf.relacionado((Element) relacionados.item(i)));
        }
        for (Element emisor : nodos(doc, "Emisor")) {
            if (emisor.hasAttribute("Curp")) {
                PagoPdf.renglon(texto, "CURP del emisor: " + emisor.getAttribute("Curp"));
            }
        }
        for (Element receptor : nodos(doc, "Receptor")) {
            PagoPdf.renglon(texto, "Periodicidad de pago: " + conDescripcion(receptor.getAttribute("PeriodicidadPago"), PERIODICIDAD));
        }
        for (Element horas : nodos(doc, "HorasExtra")) {
            PagoPdf.renglon(texto, "Horas extra " + conDescripcion(horas.getAttribute("TipoHoras"), TIPO_HORAS)
                    + " - Días: " + horas.getAttribute("Dias") + " - Horas: " + horas.getAttribute("HorasExtra")
                    + " - Importe pagado: " + PagoPdf.importe(horas.getAttribute("ImportePagado")));
        }
        for (Element incapacidad : nodos(doc, "Incapacidad")) {
            PagoPdf.renglon(texto, "Incapacidad " + conDescripcion(incapacidad.getAttribute("TipoIncapacidad"), INCAPACIDAD)
                    + " - Días: " + incapacidad.getAttribute("DiasIncapacidad")
                    + (incapacidad.hasAttribute("ImporteMonetario")
                    ? " - Importe: " + PagoPdf.importe(incapacidad.getAttribute("ImporteMonetario")) : ""));
        }
        for (Element separacion : nodos(doc, "SeparacionIndemnizacion")) {
            PagoPdf.renglon(texto, "Separación o indemnización - Total pagado: " + PagoPdf.importe(separacion.getAttribute("TotalPagado"))
                    + " - Años de servicio: " + separacion.getAttribute("NumAñosServicio")
                    + " - Último sueldo mensual ordinario: " + PagoPdf.importe(separacion.getAttribute("UltimoSueldoMensOrd"))
                    + " - Ingreso acumulable: " + PagoPdf.importe(separacion.getAttribute("IngresoAcumulable"))
                    + " - Ingreso no acumulable: " + PagoPdf.importe(separacion.getAttribute("IngresoNoAcumulable")));
        }
        return texto.length() == 0 ? null : texto.toString();
    }

    private static String conDescripcion(String clave, Map<String, String> catalogo) {
        return catalogo.containsKey(clave) ? clave + " - " + catalogo.get(clave) : clave;
    }

    private static List<Element> nodos(Document doc, String nombre) {
        NodeList lista = doc.getElementsByTagNameNS(ReglasNomina.NS_NOMINA, nombre);
        List<Element> elementos = new ArrayList<>();
        for (int i = 0; i < lista.getLength(); i++) {
            elementos.add((Element) lista.item(i));
        }
        return elementos;
    }
}
