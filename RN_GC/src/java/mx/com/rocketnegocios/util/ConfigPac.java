package mx.com.rocketnegocios.util;

import com.sefactura.pac.client.Sefactura;

/**
 * Datos de conexión al PAC (SeFactura) en un solo lugar; antes estaban repetidos en cada
 * controlador que timbra o cancela.
 *
 * <p><b>TEMPORAL (20/11/2026):</b> por defecto todo apunta al ambiente de <b>pruebas</b> del PAC
 * para probar el timbrado con el RFC de pruebas EWE1709045U0. Para volver a producción, definir
 * la JVM option {@code -Drn.gc.pac.url=https://www.sefactura.com.mx} o cambiar
 * {@link #URL_PRUEBAS} por la de producción en {@link #url()}. Qué URL tenía cada llamada antes
 * del cambio está en {@code TODO/despliegue-test-prod.md}, «Cómo volver a producción».
 */
public final class ConfigPac {

    /**
     * Ambiente de pruebas del PAC (manual de SeFactura, docs/AmbienteDePruebas), siempre por HTTPS
     * (D16). El puerto 8443 tiene certificado válido (*.sefactura.com.mx, GoDaddy) y el JDK 8 del
     * servidor lo acepta; sus WSDL declaran también direcciones https:8443 (comprobado el 26/11/2026).
     */
    public static final String URL_PRUEBAS = "https://pruebas.sefactura.com.mx:8443";
    /** Ambiente de producción del PAC. */
    public static final String URL_PRODUCCION = "https://www.sefactura.com.mx";

    public static final String PROPIEDAD_URL = "rn.gc.pac.url";
    public static final String PROPIEDAD_USUARIO = "rn.gc.pac.usuario";
    public static final String PROPIEDAD_CLAVE = "rn.gc.pac.clave";
    public static final String PROPIEDAD_SOAP_PROPIO = "rn.gc.pac.soapPropio";
    public static final String PROPIEDAD_LOGS = "rn.gc.pac.logs";

    // Mismo usuario que ya usaban las llamadas de producción; el PAC lo tiene habilitado también en pruebas.
    private static final String USUARIO = "AFC060520V16";
    private static final String CLAVE = "AFC060520V16";

    private ConfigPac() {
    }

    /** URL base del PAC: la JVM option {@value #PROPIEDAD_URL} o, si no está, la de pruebas. */
    public static String url() {
        return propiedad(PROPIEDAD_URL, URL_PRUEBAS);
    }

    /**
     * Cliente del PAC para timbrar, cancelar o consultar. Con {@value #PROPIEDAD_LOGS}, el propio kit
     * guarda cada SOAP que manda y recibe en {@code <carpeta>/sefacturakit_request.txt} y
     * {@code <carpeta>/sefacturakitResponse.txt}.
     */
    public static Sefactura cliente() {
        Sefactura sf = new Sefactura(url(), usuario(), clave());
        if (logs() != null) {
            sf.fijaPathLog(new java.io.File(logs(), "sefacturakit").getPath());
        }
        return sf;
    }

    public static String usuario() {
        return propiedad(PROPIEDAD_USUARIO, USUARIO);
    }

    public static String clave() {
        return propiedad(PROPIEDAD_CLAVE, CLAVE);
    }

    /**
     * Con la JVM option {@code -Drn.gc.pac.soapPropio=true} se timbra con {@link ClienteSoapSefactura}
     * (SOAP propio, CFDI escapado completo) en lugar del kit de SeFactura.
     */
    public static boolean soapPropio() {
        return Boolean.parseBoolean(propiedad(PROPIEDAD_SOAP_PROPIO, "false"));
    }

    /** Carpeta donde se guardan los SOAP enviados y recibidos, o {@code null} si no se guardan. */
    public static String logs() {
        String v = System.getProperty(PROPIEDAD_LOGS);
        return v == null || v.trim().isEmpty() ? null : v.trim();
    }

    private static String propiedad(String nombre, String porDefecto) {
        String v = System.getProperty(nombre);
        return v == null || v.trim().isEmpty() ? porDefecto : v.trim();
    }
}
