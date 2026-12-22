package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.TreeSet;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Hoja del complemento Carta Porte 3.1 para la representación impresa. Los datos salen del XML timbrado,
 * así que el PDF dice lo mismo que el CFDI. El QR es el de la sección 4 del estándar Carta Porte 3.1.
 */
public final class CartaPortePdf {

    static final String NS_CARTA_PORTE = "http://www.sat.gob.mx/CartaPorte31";
    private static final String URL_VERIFICACION = "https://verificacfdi.facturaelectronica.sat.gob.mx/verificaccp/default.aspx";
    private static final Map<String, String> SECCIONES = new HashMap<>();
    private static final Map<String, String> ETIQUETAS = new HashMap<>();

    static {
        String[][] secciones = {{"CartaPorte", "Datos generales"}, {"RegimenAduaneroCCP", "Régimen aduanero"},
            {"Mercancias", "Resumen de mercancías"}, {"Mercancia", "Mercancía"},
            {"DocumentacionAduanera", "Documentación aduanera"}, {"GuiasIdentificacion", "Guía de identificación"},
            {"CantidadTransporta", "Cantidad que se transporta"}, {"DetalleMercancia", "Detalle de la mercancía"},
            {"IdentificacionVehicular", "Vehículo"}, {"TiposFigura", "Figura del transporte"},
            {"PartesTransporte", "Parte del transporte"}};
        for (String[] s : secciones) {
            SECCIONES.put(s[0], s[1]);
        }
        String[][] etiquetas = {{"Version", "Versión"}, {"TranspInternac", "Transporte internacional"},
            {"TotalDistRec", "Distancia total (km)"}, {"IDUbicacion", "Id. de ubicación"},
            {"RFCRemitenteDestinatario", "RFC"}, {"NombreRemitenteDestinatario", "Nombre"},
            {"FechaHoraSalidaLlegada", "Fecha y hora"}, {"DistanciaRecorrida", "Distancia (km)"},
            {"NumeroExterior", "Núm. exterior"}, {"NumeroInterior", "Núm. interior"}, {"Pais", "País"},
            {"CodigoPostal", "Código postal"}, {"PesoBrutoTotal", "Peso bruto total"}, {"UnidadPeso", "Unidad de peso"},
            {"NumTotalMercancias", "Total de mercancías"}, {"BienesTransp", "Clave del bien"}, {"Descripcion", "Descripción"},
            {"ClaveUnidad", "Clave de unidad"}, {"PesoEnKg", "Peso (kg)"}, {"MaterialPeligroso", "Material peligroso"},
            {"CveMaterialPeligroso", "Clave de material peligroso"}, {"Embalaje", "Embalaje"},
            {"DescripEmbalaje", "Descripción del embalaje"}, {"ParteTransporte", "Clave"}, {"IDOrigen", "Id. de origen"},
            {"IDDestino", "Id. de destino"}, {"PermSCT", "Permiso SCT"}, {"NumPermisoSCT", "Núm. de permiso SCT"},
            {"ConfigVehicular", "Configuración vehicular"}, {"PesoBrutoVehicular", "Peso bruto vehicular (t)"},
            {"PlacaVM", "Placa"}, {"AnioModeloVM", "Año modelo"}, {"AseguraRespCivil", "Aseguradora resp. civil"},
            {"PolizaRespCivil", "Póliza resp. civil"}, {"AseguraMedAmbiente", "Aseguradora medio ambiente"},
            {"PolizaMedAmbiente", "Póliza medio ambiente"}, {"AseguraCarga", "Aseguradora de la carga"},
            {"PolizaCarga", "Póliza de la carga"}, {"SubTipoRem", "Subtipo de remolque"}, {"TipoFigura", "Tipo de figura"},
            {"RFCFigura", "RFC"}, {"NombreFigura", "Nombre"}, {"NumLicencia", "Núm. de licencia"}};
        for (String[] e : etiquetas) {
            ETIQUETAS.put(e[0], e[1]);
        }
    }

    private CartaPortePdf() {
    }

    /** Llena la hoja con el XML timbrado. Regresa {@code null} si el CFDI no lleva Carta Porte 3.1. */
    public static JasperPrint hoja(String xmlTimbrado, String jasper) throws JRException {
        Element cartaPorte = leer(xmlTimbrado);
        if (cartaPorte == null) {
            return null;
        }
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("IdCCP", cartaPorte.getAttribute("IdCCP"));
        parametros.put("QR", RespuestaPac.generarQr(urlVerificacion(cartaPorte)));
        return JasperFillManager.fillReport(jasper, parametros, new JRMapCollectionDataSource(new ArrayList<>(filas(cartaPorte))));
    }

    /**
     * Condiciones de prestación de servicios que ampara la Carta Porte: Anexo Único del acuerdo de la SICT
     * (DOF 16/12/2021). Su artículo cuarto las hace parte del impreso, en ingreso y en traslado.
     */
    public static JasperPrint condiciones(String jasper) throws JRException {
        ResourceBundle texto = ResourceBundle.getBundle("mx.com.rocketnegocios.util.condicionesCartaPorte");
        List<Map<String, ?>> clausulas = new ArrayList<>();
        for (String clave : new TreeSet<>(texto.keySet())) {
            clausulas.add(Collections.singletonMap("clausula", texto.getString(clave)));
        }
        return JasperFillManager.fillReport(jasper, new HashMap<>(), new JRMapCollectionDataSource(clausulas));
    }

    /** Un solo PDF con la factura y después las hojas de Carta Porte. */
    public static byte[] unir(JasperPrint... hojas) throws JRException {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        JRPdfExporter exportador = new JRPdfExporter();
        exportador.setExporterInput(SimpleExporterInput.getInstance(Arrays.asList(hojas)));
        exportador.setExporterOutput(new SimpleOutputStreamExporterOutput(pdf));
        exportador.exportReport();
        return pdf.toByteArray();
    }

    /**
     * Conceptos del CFDI de traslado para su impreso, leídos del XML: los de la captura pueden faltar o ser de
     * otro traslado cuando se reenvía uno que quedó sin respuesta del PAC.
     */
    public static List<RnGcCfdisLineasTbl> conceptosTraslado(String xml) {
        List<RnGcCfdisLineasTbl> lineas = new ArrayList<>();
        NodeList conceptos = documento(xml).getElementsByTagNameNS(RespuestaPac.NS_CFDI, "Concepto");
        for (int i = 0; i < conceptos.getLength(); i++) {
            Element concepto = (Element) conceptos.item(i);
            RnGcCfdisLineasTbl linea = new RnGcCfdisLineasTbl();
            linea.setClaveProdServ(concepto.getAttribute("ClaveProdServ"));
            linea.setNoIdentificacion(concepto.getAttribute("NoIdentificacion"));
            linea.setCantidad(Double.parseDouble(concepto.getAttribute("Cantidad")));
            linea.setClaveUnidad(concepto.getAttribute("ClaveUnidad"));
            linea.setUnidad(concepto.getAttribute("Unidad"));
            linea.setDescripcion(concepto.getAttribute("Descripcion"));
            linea.setNoCuentaPredial("01-No objeto de impuesto");
            lineas.add(linea);
        }
        return lineas;
    }

    static Element leer(String xmlTimbrado) {
        return (Element) documento(xmlTimbrado).getElementsByTagNameNS(NS_CARTA_PORTE, "CartaPorte").item(0);
    }

    private static Document documento(String xmlTimbrado) {
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return fabrica.newDocumentBuilder().parse(new ByteArrayInputStream(xmlTimbrado.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo leer la Carta Porte del XML timbrado", e);
        }
    }

    /** Liga del QR: IdCCP, FechaOrig = salida del origen y FechaTimb = certificación del CFDI. */
    static String urlVerificacion(Element cartaPorte) {
        String fechaOrigen = "";
        NodeList ubicaciones = cartaPorte.getElementsByTagNameNS(NS_CARTA_PORTE, "Ubicacion");
        for (int i = 0; i < ubicaciones.getLength() && fechaOrigen.isEmpty(); i++) {
            Element ubicacion = (Element) ubicaciones.item(i);
            if ("Origen".equals(ubicacion.getAttribute("TipoUbicacion"))) {
                fechaOrigen = ubicacion.getAttribute("FechaHoraSalidaLlegada");
            }
        }
        Element timbre = (Element) cartaPorte.getOwnerDocument().getElementsByTagNameNS(RespuestaPac.NS_TFD, "TimbreFiscalDigital").item(0);
        return URL_VERIFICACION + "?IdCCP=" + cartaPorte.getAttribute("IdCCP") + "&FechaOrig=" + fechaOrigen
                + "&FechaTimb=" + (timbre == null ? "" : timbre.getAttribute("FechaTimbrado"));
    }

    /** Un renglón por nodo del complemento, en el orden del XML, con todos sus atributos. */
    static List<Map<String, ?>> filas(Element cartaPorte) {
        List<Map<String, ?>> filas = new ArrayList<>();
        agregar(cartaPorte, filas);
        return filas;
    }

    private static void agregar(Element nodo, List<Map<String, ?>> filas) {
        StringBuilder datos = new StringBuilder();
        NamedNodeMap atributos = nodo.getAttributes();
        for (int i = 0; i < atributos.getLength(); i++) {
            Attr atributo = (Attr) atributos.item(i);
            String nombre = atributo.getName();
            if (nombre.startsWith("xmlns") || nombre.contains(":") || "TipoUbicacion".equals(nombre) || "IdCCP".equals(nombre)) {
                continue;
            }
            datos.append(datos.length() == 0 ? "" : "   |   ")
                    .append(ETIQUETAS.getOrDefault(nombre, nombre)).append(": ").append(atributo.getValue());
        }
        if (datos.length() > 0) {
            Map<String, Object> fila = new LinkedHashMap<>();
            String seccion = nodo.getLocalName();
            fila.put("seccion", "Ubicacion".equals(seccion) ? nodo.getAttribute("TipoUbicacion")
                    : SECCIONES.getOrDefault(seccion, seccion));
            fila.put("datos", datos.toString());
            filas.add(fila);
        }
        for (Node hijo = nodo.getFirstChild(); hijo != null; hijo = hijo.getNextSibling()) {
            if (hijo instanceof Element) {
                agregar((Element) hijo, filas);
            }
        }
    }
}
