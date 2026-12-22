package mx.com.rocketnegocios.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.xml.XMLConstants;
import javax.xml.transform.Source;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * A1: valida el XML del CFDI contra los esquemas del SAT antes de mandarlo al PAC, para no
 * gastar timbres en rechazos de esquema (como el de {@code Sindicalizado="Si"}).
 *
 * <p>Cubre CFDI 4.0, nómina 1.2 (rev. E), pagos 2.0 y carta porte 3.1. Los XSD están en
 * {@code util/xsd} y sus {@code xs:import} se resuelven con esas copias: nunca se consulta al SAT
 * por red. Un complemento sin XSD local (impuestos locales, IEDU…) no se valida ni se marca
 * como error. Para apagar la validación: JVM option {@code -Drn.gc.xsd.validar=false}.
 */
public final class ValidadorXsd {

    /** JVM option para apagar la validación ({@code false}). Por omisión está activa. */
    public static final String PROPIEDAD_VALIDAR = "rn.gc.xsd.validar";

    private static final String CARPETA = "/mx/com/rocketnegocios/util/xsd/";
    private static final String[] ESQUEMAS = {"cfdv40.xsd", "nomina12.xsd", "Pagos20.xsd", "CartaPorte31.xsd"};
    private static final String[] IMPORTADOS = {"catCFDI.xsd", "tdCFDI.xsd", "catNomina.xsd", "catPagos.xsd",
        "catCartaPorte.xsd", "catComExt.xsd"};
    /** Error de Xerces cuando un elemento de un {@code xs:any} estricto no tiene esquema. */
    private static final String SIN_ESQUEMA = "cvc-complex-type.2.4.c";
    private static final int MAX_ERRORES = 10;
    private static final Logger LOG = Logger.getLogger(ValidadorXsd.class.getName());

    private static volatile Schema esquema;

    private ValidadorXsd() {
    }

    /** Indica si la validación está activa (no se definió {@code rn.gc.xsd.validar=false}). */
    public static boolean activa() {
        return !"false".equalsIgnoreCase(System.getProperty(PROPIEDAD_VALIDAR, "true").trim());
    }

    /**
     * Valida el XML y regresa los errores del esquema (a lo más {@value #MAX_ERRORES}); lista vacía
     * si cumple o si la validación está apagada. Si los esquemas no se pueden cargar, lo escribe
     * en el log y no bloquea el timbrado: la validación es una ayuda, la última palabra es del PAC.
     */
    public static List<String> revisar(String xml) {
        if (!activa()) {
            return Collections.emptyList();
        }
        Schema schema;
        try {
            schema = esquema();
        } catch (SAXException | RuntimeException e) {
            LOG.log(Level.SEVERE, "No se pudieron cargar los XSD del SAT; se timbra sin validar", e);
            return Collections.emptyList();
        }
        List<String> errores = new ArrayList<>();
        // Un BOM al inicio no es error de esquema: se quita antes de validar.
        if (xml != null && xml.startsWith("﻿")) {
            xml = xml.substring(1);
        }
        try {
            Validator validator = schema.newValidator();
            validator.setResourceResolver(new ResolvedorLocal());
            validator.setErrorHandler(new Recolector(errores));
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException | RuntimeException e) {
            // RuntimeException: el XML pide un recurso externo (DOCTYPE, entidad) que no se resuelve.
            if (errores.isEmpty()) {
                errores.add(e.getMessage());
            }
        }
        return errores;
    }

    /**
     * Los errores del esquema con el dato que falla. El validador reporta cada valor dos veces: la regla que
     * no cumple (cvc-pattern-valid, cvc-minInclusive-valid…) y luego cvc-attribute.3, que dice en qué dato;
     * se deja solo la segunda. Lo que no se reconoce queda como viene.
     */
    static List<String> enClaro(List<String> errores) {
        List<String> claros = new ArrayList<>();
        int pendientes = 0; // reglas sin el nombre del dato, desde el último error ya explicado
        for (String error : errores) {
            List<String> partes = new ArrayList<>();
            java.util.regex.Matcher m = ENTRE_COMILLAS.matcher(error == null ? "" : error);
            while (m.find()) {
                partes.add(m.group(1));
            }
            if (error != null && error.startsWith("cvc-attribute.3") && partes.size() >= 3) {
                while (pendientes > 0) {
                    claros.remove(claros.size() - 1);
                    pendientes--;
                }
                claros.add("el dato «" + partes.get(1) + "» de «" + partes.get(2) + "» no es válido: «" + partes.get(0) + "»");
            } else if (error != null && error.startsWith("cvc-complex-type.4") && partes.size() >= 2) {
                pendientes = 0;
                claros.add("falta el dato «" + partes.get(0) + "» de «" + partes.get(1) + "»");
            } else {
                boolean regla = error != null && error.matches("(?s)cvc-(?!complex-type|attribute|elt|type)[\\w.-]+:.*");
                pendientes = regla ? pendientes + 1 : 0;
                claros.add(String.valueOf(error));
            }
        }
        return claros;
    }

    private static final java.util.regex.Pattern ENTRE_COMILLAS = java.util.regex.Pattern.compile("'([^']*)'");

    /** Une los errores en un texto de a lo más {@code max} caracteres, para mensajes y la BD. */
    public static String resumen(List<String> errores, int max) {
        String texto = "El XML no cumple el esquema del SAT: " + String.join(" | ", enClaro(errores));
        return texto.length() <= max ? texto : texto.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static Schema esquema() throws SAXException {
        Schema local = esquema;
        if (local == null) {
            synchronized (ValidadorXsd.class) {
                local = esquema;
                if (local == null) {
                    SchemaFactory fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
                    fabrica.setResourceResolver(new ResolvedorLocal());
                    Source[] fuentes = new Source[ESQUEMAS.length];
                    for (int i = 0; i < ESQUEMAS.length; i++) {
                        fuentes[i] = new StreamSource(abrir(ESQUEMAS[i]), "xsd:" + ESQUEMAS[i]);
                    }
                    local = fabrica.newSchema(fuentes);
                    esquema = local;
                }
            }
        }
        return local;
    }

    private static InputStream abrir(String archivo) {
        InputStream in = ValidadorXsd.class.getResourceAsStream(CARPETA + archivo);
        if (in == null) {
            throw new IllegalStateException("No está el XSD " + CARPETA + archivo + " en el classpath");
        }
        return in;
    }

    /** Resuelve los {@code xs:import} del SAT con las copias locales; cualquier otro, error. */
    private static final class ResolvedorLocal implements LSResourceResolver {

        @Override
        public LSInput resolveResource(String type, String namespaceURI, String publicId, String systemId, String baseURI) {
            String archivo = systemId == null ? "" : systemId.substring(systemId.lastIndexOf('/') + 1);
            for (String conocido : IMPORTADOS) {
                if (conocido.equals(archivo)) {
                    LSInput entrada = implementacionLs().createLSInput();
                    entrada.setByteStream(abrir(conocido));
                    entrada.setSystemId("xsd:" + conocido);
                    entrada.setPublicId(publicId);
                    return entrada;
                }
            }
            throw new IllegalStateException("Esquema no disponible localmente: " + systemId);
        }

        private static DOMImplementationLS implementacionLs() {
            try {
                return (DOMImplementationLS) DOMImplementationRegistry.newInstance().getDOMImplementation("LS");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Junta los errores; ignora los complementos que no tienen XSD local. */
    private static final class Recolector implements ErrorHandler {

        private final List<String> errores;

        Recolector(List<String> errores) {
            this.errores = errores;
        }

        @Override
        public void warning(SAXParseException e) {
            // Las advertencias no impiden timbrar.
        }

        @Override
        public void error(SAXParseException e) {
            agregar(e);
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            agregar(e);
            throw e;
        }

        private void agregar(SAXParseException e) {
            String mensaje = e.getMessage();
            if (mensaje != null && mensaje.startsWith(SIN_ESQUEMA)) {
                return;
            }
            if (errores.size() < MAX_ERRORES) {
                errores.add(mensaje);
            }
        }
    }
}
