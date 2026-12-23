package mx.com.rocketnegocios.util;

import com.sefactura.pac.client.Sefactura;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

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

    private static final String RUTA_CANCELACION = "/sefacturapac/Cancelaciones_33?wsdl";
    private static final int TIEMPO_COMPROBACION_MS = 30000;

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

    /**
     * Cliente del PAC para cancelar o consultar una cancelación. El kit lee el WSDL de cancelación sin
     * límite de tiempo la primera vez, y si el PAC no contesta la pantalla se queda esperando. Por eso
     * antes se comprueba aquí que el servicio responde; si no, falla sin haber enviado nada.
     */
    public static Sefactura clienteCancelacion() throws PacNoDisponibleException {
        comprobarCancelacion(url(), TIEMPO_COMPROBACION_MS);
        return cliente();
    }

    static void comprobarCancelacion(String urlBase, int tiempoMs) throws PacNoDisponibleException {
        String base = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(base + RUTA_CANCELACION).openConnection();
            con.setConnectTimeout(tiempoMs);
            con.setReadTimeout(tiempoMs);
            int estado = con.getResponseCode();
            if (estado != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + estado);
            }
            try (InputStream in = con.getInputStream()) {
                byte[] bloque = new byte[8192];
                while (in.read(bloque) >= 0) {
                    // se lee completo: el kit lo va a pedir igual
                }
            }
        } catch (IOException ex) {
            throw new PacNoDisponibleException(ex);
        } finally {
            if (con != null) {
                con.disconnect();
            }
        }
    }

    /** El servicio de cancelación del PAC no respondió; no se le envió ninguna solicitud. */
    public static class PacNoDisponibleException extends IOException {

        private static final long serialVersionUID = 1L;

        PacNoDisponibleException(IOException causa) {
            super("el servicio de cancelación del PAC no responde; intente más tarde", causa);
        }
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
