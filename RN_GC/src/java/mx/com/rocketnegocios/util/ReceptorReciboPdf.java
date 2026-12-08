package mx.com.rocketnegocios.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Datos del trabajador en el PDF del recibo de nómina: el PDF muestra solo los que lleva el XML.
 * Lo que el XML no trae, porque es de otro régimen o es opcional y no se capturó, no sale en el
 * PDF (ni la etiqueta ni el valor).
 */
public final class ReceptorReciboPdf {

    /** Parámetro del .jasper → atributo del XML (nomina12:Receptor, o nomina12:Emisor para RegistroPatronal). */
    private static final Map<String, String> PARAMETRO_ATRIBUTO = new LinkedHashMap<>();

    static {
        PARAMETRO_ATRIBUTO.put("NSS_Receptor", "NumSeguridadSocial");
        PARAMETRO_ATRIBUTO.put("fechaInicioLaboral", "FechaInicioRelLaboral");
        PARAMETRO_ATRIBUTO.put("antiguedad", "Antigüedad");
        PARAMETRO_ATRIBUTO.put("riesgoPuesto", "RiesgoPuesto");
        PARAMETRO_ATRIBUTO.put("salarioDiario", "SalarioDiarioIntegrado");
        PARAMETRO_ATRIBUTO.put("salarioBase", "SalarioBaseCotApor");
        PARAMETRO_ATRIBUTO.put("tipoJornada", "TipoJornada");
        PARAMETRO_ATRIBUTO.put("sindicalizado", "Sindicalizado");
        PARAMETRO_ATRIBUTO.put("puesto", "Puesto");
        PARAMETRO_ATRIBUTO.put("departamento", "Departamento");
        PARAMETRO_ATRIBUTO.put("banco", "Banco");
        PARAMETRO_ATRIBUTO.put("cuentaBancaria", "CuentaBancaria");
        PARAMETRO_ATRIBUTO.put("registroPatronal", "RegistroPatronal");
        PARAMETRO_ATRIBUTO.put("origenRecurso", "OrigenRecurso");
    }

    private static final Pattern SEMANAS = Pattern.compile("P(\\d+)W");

    private ReceptorReciboPdf() {
    }

    /**
     * Atributos del nomina12:Receptor del XML, más RegistroPatronal del nomina12:Emisor y
     * OrigenRecurso de nomina12:EntidadSNCF. Mapa vacío si el XML no se puede leer.
     */
    public static Map<String, String> datosDelXml(String xml) {
        Document doc = ReglasNomina.leer(xml);
        if (doc == null) {
            return Collections.emptyMap();
        }
        Map<String, String> datos = new HashMap<>();
        copiarAtributos(doc, "Receptor", datos);
        Element emisor = primero(doc, "Emisor");
        if (emisor != null && emisor.hasAttribute("RegistroPatronal")) {
            datos.put("RegistroPatronal", emisor.getAttribute("RegistroPatronal"));
        }
        Element sncf = primero(doc, "EntidadSNCF");
        if (sncf != null && sncf.hasAttribute("OrigenRecurso")) {
            datos.put("OrigenRecurso", sncf.getAttribute("OrigenRecurso"));
        }
        return datos;
    }

    /**
     * Los mismos atributos que arma el XML del recibo para el trabajador, para la vista previa,
     * que todavía no tiene XML timbrado. Sigue las reglas del XML: NOM42-44 (datos de seguridad
     * social solo con TipoContrato 01 a 08), NOM63 (con CLABE no va Banco) y los opcionales solo
     * si están capturados. La Antigüedad se cuenta en semanas hasta la fecha final del periodo.
     */
    public static Map<String, String> datosEsperados(RnGcTrabajadoresTbl t, String cveTipoContrato, String registroPatronal, Date finPeriodo) {
        Map<String, String> datos = new HashMap<>();
        if (t.getBanco() != null && ReglasNomina.llevaBanco(t.getCuentaBancaria())) {
            datos.put("Banco", t.getBanco());
        }
        if (t.getTipoJornadaTblId() != null) {
            datos.put("TipoJornada", t.getTipoJornadaTblId().getCveTipoJornada());
        }
        if (conValor(t.getPuesto())) {
            datos.put("Puesto", t.getPuesto().trim());
        }
        if (ReglasNomina.llevaRegistroPatronal(cveTipoContrato)) {
            datos.put("RegistroPatronal", registroPatronal);
            datos.put("NumSeguridadSocial", t.getNss());
            if (t.getFechaInicio() != null) {
                datos.put("FechaInicioRelLaboral", new SimpleDateFormat("yyyy-MM-dd").format(t.getFechaInicio()));
                if (finPeriodo != null) {
                    datos.put("Antigüedad", antiguedad(t.getFechaInicio(), finPeriodo));
                }
            }
            if (t.getRiesgoPuestoTblId() != null) {
                datos.put("RiesgoPuesto", t.getRiesgoPuestoTblId().getCveRiesgoPuesto());
            }
            datos.put("SalarioDiarioIntegrado", t.getSdi());
        }
        if ("S".equals(t.getSindicalizado()) || "N".equals(t.getSindicalizado())) {
            datos.put("Sindicalizado", "S".equals(t.getSindicalizado()) ? "Sí" : "No");
        }
        if (t.getSalarioBase() != null) {
            datos.put("SalarioBaseCotApor", t.getSalarioBase());
        }
        if (conValor(t.getCuentaBancaria())) {
            datos.put("CuentaBancaria", t.getCuentaBancaria());
        }
        return datos;
    }

    /**
     * Deja en los parámetros del PDF solo lo que trae el XML. Si el XML no lleva el atributo, el
     * parámetro queda en {@code null} y el PDF no muestra el renglón. Si lo lleva: la Antigüedad,
     * los salarios, la fecha de inicio y Sindicalizado salen del XML; los demás conservan el texto
     * que ya traían (por ejemplo «01 - Diurna») o, si venían vacíos, toman el valor del XML.
     */
    public static void soloLoDelXml(Map<String, Object> parametros, Map<String, String> xml) {
        for (Map.Entry<String, String> e : PARAMETRO_ATRIBUTO.entrySet()) {
            String parametro = e.getKey();
            String valor = xml.get(e.getValue());
            if (!conValor(valor)) {
                parametros.put(parametro, null);
                continue;
            }
            switch (parametro) {
                case "antiguedad":
                    parametros.put(parametro, antiguedadParaMostrar(valor));
                    break;
                case "salarioBase":
                case "salarioDiario":
                    parametros.put(parametro, importe(valor));
                    break;
                case "fechaInicioLaboral":
                    parametros.put(parametro, fecha(valor));
                    break;
                case "sindicalizado":
                    parametros.put(parametro, valor);
                    break;
                default:
                    Object actual = parametros.get(parametro);
                    if (actual == null || actual.toString().trim().isEmpty()) {
                        parametros.put(parametro, valor);
                    }
            }
        }
    }

    /** «P412W» se muestra como «412 semanas (P412W)»; otro formato, tal cual. */
    public static String antiguedadParaMostrar(String antiguedad) {
        Matcher m = SEMANAS.matcher(antiguedad.trim());
        if (!m.matches()) {
            return antiguedad.trim();
        }
        long semanas = Long.parseLong(m.group(1));
        return semanas + (semanas == 1 ? " semana" : " semanas") + " (" + antiguedad.trim() + ")";
    }

    /** Semanas completas del inicio al fin del periodo, contando los dos días («P2W»). */
    static String antiguedad(Date inicio, Date fin) {
        long dias = ChronoUnit.DAYS.between(inicio.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
                fin.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()) + 1;
        return "P" + Math.max(0, dias / 7) + "W";
    }

    private static void copiarAtributos(Document doc, String elemento, Map<String, String> datos) {
        Element e = primero(doc, elemento);
        if (e == null) {
            return;
        }
        NamedNodeMap atributos = e.getAttributes();
        for (int i = 0; i < atributos.getLength(); i++) {
            Node a = atributos.item(i);
            datos.put(a.getNodeName(), a.getNodeValue());
        }
    }

    private static Element primero(Document doc, String nombre) {
        NodeList nodos = doc.getElementsByTagNameNS(ReglasNomina.NS_NOMINA, nombre);
        return nodos.getLength() == 0 ? null : (Element) nodos.item(0);
    }

    private static boolean conValor(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }

    private static Object importe(String valor) {
        try {
            return Double.valueOf(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Date fecha(String valor) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd").parse(valor.trim());
        } catch (ParseException e) {
            return null;
        }
    }
}
