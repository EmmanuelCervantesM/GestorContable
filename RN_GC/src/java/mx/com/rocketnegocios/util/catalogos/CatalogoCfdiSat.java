package mx.com.rocketnegocios.util.catalogos;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.DateUtil;

/**
 * Catálogos del CFDI 4.0 que publica el SAT en la página del Anexo 20. El nombre del archivo trae su fecha
 * (catCFDI_V_4_AAAAMMDD.xls), así que se busca en la página cuál es el vigente. Patentes y pedimentos son los
 * que el SAT cambia varias veces al año.
 */
public final class CatalogoCfdiSat {

    /** Por HTTP: la página no responde por HTTPS (comprobado el 02/10 y el 22/12/2026). */
    private static final String SITIO = "http://omawww.sat.gob.mx/tramitesyservicios/Paginas/";
    public static final String URL_PAGINA = SITIO + "anexo_20.htm";

    static final String HOJA_PATENTES = "c_PatenteAduanal";
    static final String HOJA_PEDIMENTOS = "c_NumPedimentoAduana";

    private static final Pattern ARCHIVO = Pattern.compile("catCFDI_V_4_(\\d{8})\\.xls\\b");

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

    /** Una clave del catálogo con su vigencia. */
    public static class Clave {

        private final String clave;
        private final String cantidad;
        private final Date inicio;
        private final Date fin;

        Clave(String clave, String cantidad, Date inicio, Date fin) {
            this.clave = clave;
            this.cantidad = cantidad;
            this.inicio = inicio;
            this.fin = fin;
        }

        /** La patente, o «aduana|patente|ejercicio» en los pedimentos. */
        public String getClave() {
            return clave;
        }

        public String getCantidad() {
            return cantidad;
        }

        public Date getInicio() {
            return inicio;
        }

        public Date getFin() {
            return fin;
        }
    }

    /** Lo leído de un archivo del SAT. */
    public static class Contenido implements LectorXls.Filas {

        private final Map<String, Clave> patentes = new LinkedHashMap<>();
        private final Map<String, Clave> pedimentos = new LinkedHashMap<>();
        private final Map<String, String> versiones = new LinkedHashMap<>();
        private final Map<String, Date> publicados = new LinkedHashMap<>();
        private final List<String> errores = new ArrayList<>();
        private String hojaConVersion;

        @Override
        public void fila(String hoja, List<String> celdas) {
            if (hoja.equals(hojaConVersion)) { // la fila que sigue a los títulos de versión
                hojaConVersion = null;
                versiones.put(hoja, celda(celdas, 1) + "." + celda(celdas, 2));
                publicados.put(hoja, fecha(celda(celdas, 3)));
                return;
            }
            String primera = celda(celdas, 0);
            if (primera != null && primera.startsWith("Versión CFDI")) {
                hojaConVersion = hoja;
            } else if (HOJA_PATENTES.equals(hoja)) {
                patente(celdas);
            } else if (HOJA_PEDIMENTOS.equals(hoja)) {
                pedimento(celdas);
            }
        }

        private void patente(List<String> celdas) {
            String patente = celda(celdas, 0);
            Date inicio = fecha(celda(celdas, 1));
            if (inicio == null) {
                return; // títulos
            }
            if (patente == null || !patente.matches("[0-9]{4}")) {
                errores.add("patente «" + patente + "»");
                return;
            }
            patentes.put(patente, new Clave(patente, null, inicio, fecha(celda(celdas, 2))));
        }

        private void pedimento(List<String> celdas) {
            Date inicio = fecha(celda(celdas, 4));
            if (inicio == null) {
                return; // títulos
            }
            String clave = celda(celdas, 0) + "|" + celda(celdas, 1) + "|" + celda(celdas, 2);
            String cantidad = celda(celdas, 3);
            if (!clave.matches("[0-9]{2}\\|[0-9]{4}\\|[0-9]{4}") || cantidad == null || !cantidad.matches("[0-9]{1,6}")) {
                errores.add("pedimento «" + clave + "»");
                return;
            }
            pedimentos.put(clave, new Clave(clave, cantidad, inicio, fecha(celda(celdas, 5))));
        }

        public List<Clave> getPatentes() {
            return new ArrayList<>(patentes.values());
        }

        public List<Clave> getPedimentos() {
            return new ArrayList<>(pedimentos.values());
        }

        public String getVersionPatentes() {
            return versiones.get(HOJA_PATENTES);
        }

        public String getVersionPedimentos() {
            return versiones.get(HOJA_PEDIMENTOS);
        }

        public List<String> getErrores() {
            return errores;
        }

        /** Los demás catálogos publicados después de esa fecha: se tienen que revisar a mano. */
        public List<String> otrosPublicadosDespuesDe(Date fecha) {
            List<String> otros = new ArrayList<>();
            for (Map.Entry<String, Date> e : publicados.entrySet()) {
                if (e.getValue() != null && e.getValue().after(fecha)
                        && !HOJA_PATENTES.equals(e.getKey()) && !HOJA_PEDIMENTOS.equals(e.getKey())) {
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
