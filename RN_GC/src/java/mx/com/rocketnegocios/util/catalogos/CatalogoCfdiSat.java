package mx.com.rocketnegocios.util.catalogos;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.DateUtil;

/**
 * Catálogos del CFDI 4.0 que publica el SAT en la página del Anexo 20. El nombre del archivo trae su fecha
 * (catCFDI_V_4_AAAAMMDD.xls), así que se busca en la página cuál es el vigente.
 */
public final class CatalogoCfdiSat {

    /** Por HTTP: la página no responde por HTTPS (comprobado el 02/10 y el 22/12/2026). */
    private static final String SITIO = "http://omawww.sat.gob.mx/tramitesyservicios/Paginas/";
    public static final String URL_PAGINA = SITIO + "anexo_20.htm";

    private static final Pattern ARCHIVO = Pattern.compile("catCFDI_V_4_(\\d{8})\\.xls\\b");

    /**
     * Catálogos que se actualizan solos. Los que tienen reglas en las pantallas (usos, regímenes, formas de
     * pago, relaciones, tasas y objeto de impuesto) no están: un cambio en ellos pide revisar el sistema.
     */
    public enum Catalogo {
        PATENTES("patentes", "c_PatenteAduanal", "[0-9]{4}", null, columnas(0), 1, columnas()),
        PEDIMENTOS("pedimentos", "c_NumPedimentoAduana", "[0-9]{2}\\|[0-9]{4}\\|[0-9]{4}", "[0-9]{1,6}",
                columnas(0, 1, 2), 4, columnas(3)),
        /** Descripción. */
        MUNICIPIOS("municipios", "C_Municipio", "[0-9]{3}\\|[A-Z]{3}", ".+", columnas(0, 1), 3, columnas(2)),
        /** Estado, municipio y localidad. El SAT lo reparte en varias hojas. */
        CODIGOS_POSTALES("códigos postales", "c_CodigoPostal.*", "[0-9]{5}", "[A-Z]{3}", columnas(0), 5, columnas(1, 2, 3)),
        /** Descripción, decimales y porcentaje de variación. */
        MONEDAS("monedas", "c_Moneda", "[A-Z]{3}", ".+", columnas(0), 4, columnas(1, 2, 3)),
        /** Descripción. */
        ADUANAS("aduanas", "c_Aduana", "[0-9]{1,2}", ".+", columnas(0), 2, columnas(1)),
        /** Descripción, IVA, IEPS, complemento, franja fronteriza y palabras similares. */
        PRODUCTOS("productos y servicios", "c_ClaveProdServ", "[0-9]{8}", ".+", columnas(0), 5, columnas(1, 2, 3, 4, 7, 8)),
        /** Nombre, descripción y símbolo. */
        UNIDADES("unidades", "c_ClaveUnidad", "[0-9A-Za-z]{2,3}", ".+", columnas(0), 4, columnas(1, 2, 6));

        private final String nombre;
        private final Pattern hoja;
        private final Pattern formatoClave;
        private final Pattern formatoPrimerDato;
        private final int[] clave;
        private final int inicio;
        private final int[] datos;

        Catalogo(String nombre, String hoja, String formatoClave, String formatoPrimerDato, int[] clave, int inicio, int[] datos) {
            this.nombre = nombre;
            this.hoja = Pattern.compile(hoja);
            this.formatoClave = Pattern.compile(formatoClave);
            this.formatoPrimerDato = formatoPrimerDato == null ? null : Pattern.compile(formatoPrimerDato);
            this.clave = clave;
            this.inicio = inicio;
            this.datos = datos;
        }

        private static int[] columnas(int... columnas) {
            return columnas;
        }

        public String getNombre() {
            return nombre;
        }

        static Catalogo deHoja(String hoja) {
            for (Catalogo c : values()) {
                if (c.hoja.matcher(hoja).matches()) {
                    return c;
                }
            }
            return null;
        }
    }

    private CatalogoCfdiSat() {
    }

    /** Fecha (AAAAMMDD) del catálogo más reciente enlazado en la página; {@code null} si no hay ninguno. */
    public static String fechaVigente(String pagina) {
        String mayor = null;
        Matcher m = ARCHIVO.matcher(pagina);
        while (m.find()) {
            if (mayor == null || m.group(1).compareTo(mayor) > 0) {
                mayor = m.group(1);
            }
        }
        return mayor;
    }

    public static String url(String fecha) {
        return SITIO + "documentos/catCFDI_V_4_" + fecha + ".xls";
    }

    /** Una clave del catálogo con sus datos y su vigencia. */
    public static class Clave {

        private final String clave;
        private final Date inicio;
        private final Date fin;
        private final String[] datos;

        Clave(String clave, Date inicio, Date fin, String... datos) {
            this.clave = clave;
            this.inicio = inicio;
            this.fin = fin;
            this.datos = datos;
        }

        /** Si la clave es de varias columnas van separadas con «|»: «aduana|patente|ejercicio». */
        public String getClave() {
            return clave;
        }

        public Date getInicio() {
            return inicio;
        }

        public Date getFin() {
            return fin;
        }

        /** Los datos en el orden que dice {@link Catalogo}; {@code null} si la celda está vacía. */
        public String[] getDatos() {
            return datos.clone();
        }
    }

    /** Lo leído de un archivo del SAT. */
    public static class Contenido implements LectorXls.Filas {

        private final Map<Catalogo, Map<String, Clave>> claves = new EnumMap<>(Catalogo.class);
        private final Map<Catalogo, String> versiones = new EnumMap<>(Catalogo.class);
        private final Map<String, Date> publicados = new LinkedHashMap<>();
        private final List<String> errores = new ArrayList<>();
        private String hojaConVersion;

        @Override
        public void fila(String hoja, List<String> celdas) {
            Catalogo catalogo = Catalogo.deHoja(hoja);
            if (hoja.equals(hojaConVersion)) { // la fila que sigue a los títulos de versión
                hojaConVersion = null;
                if (catalogo != null) {
                    versiones.put(catalogo, celda(celdas, 1) + "." + celda(celdas, 2));
                }
                publicados.put(hoja, fecha(celda(celdas, 3)));
                return;
            }
            String primera = celda(celdas, 0);
            if (primera != null && primera.startsWith("Versión CFDI")) {
                hojaConVersion = hoja;
            } else if (catalogo != null) {
                clave(catalogo, celdas);
            }
        }

        private void clave(Catalogo catalogo, List<String> celdas) {
            Date inicio = fecha(celda(celdas, catalogo.inicio));
            if (inicio == null) {
                return; // títulos
            }
            StringBuilder clave = new StringBuilder();
            for (int columna : catalogo.clave) {
                clave.append(clave.length() == 0 ? "" : "|").append(celda(celdas, columna));
            }
            String[] datos = new String[catalogo.datos.length];
            for (int i = 0; i < datos.length; i++) {
                datos[i] = celda(celdas, catalogo.datos[i]);
            }
            if (!catalogo.formatoClave.matcher(clave).matches() || (catalogo.formatoPrimerDato != null
                    && (datos[0] == null || !catalogo.formatoPrimerDato.matcher(datos[0]).matches()))) {
                errores.add(catalogo.nombre + " «" + clave + "»");
                return;
            }
            claves.computeIfAbsent(catalogo, c -> new LinkedHashMap<>())
                    .put(clave.toString(), new Clave(clave.toString(), inicio, fecha(celda(celdas, catalogo.inicio + 1)), datos));
        }

        public List<Clave> getClaves(Catalogo catalogo) {
            return claves.containsKey(catalogo) ? new ArrayList<>(claves.get(catalogo).values()) : new ArrayList<>();
        }

        public String getVersion(Catalogo catalogo) {
            return versiones.get(catalogo);
        }

        public List<String> getErrores() {
            return errores;
        }

        /** Los catálogos que no se actualizan solos y se publicaron después de esa fecha. */
        public List<String> otrosPublicadosDespuesDe(Date fecha) {
            List<String> otros = new ArrayList<>();
            for (Map.Entry<String, Date> e : publicados.entrySet()) {
                if (e.getValue() != null && e.getValue().after(fecha) && Catalogo.deHoja(e.getKey()) == null) {
                    otros.add(e.getKey());
                }
            }
            return otros;
        }
    }

    public static Contenido leer(File xls) throws IOException {
        Contenido contenido = new Contenido();
        LectorXls.leer(xls, contenido);
        return contenido;
    }

    private static String celda(List<String> celdas, int columna) {
        return columna < celdas.size() ? celdas.get(columna) : null;
    }

    /** Las fechas del .xls son el número de días de Excel. */
    private static Date fecha(String valor) {
        return valor == null || !valor.matches("[0-9]{5}(\\.[0-9]+)?") ? null : DateUtil.getJavaDate(Math.floor(Double.parseDouble(valor)));
    }
}
