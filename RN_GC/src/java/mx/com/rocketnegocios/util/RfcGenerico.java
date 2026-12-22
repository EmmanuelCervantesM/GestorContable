package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos del receptor cuando su RFC es genérico: XAXX010101000, público en general, y XEXX010101000, residente en
 * el extranjero (Anexo 20, guías de llenado del CFDI y del CFDI global; matriz de errores del CFDI 4.0).
 */
public final class RfcGenerico {

    public static final String NACIONAL = "XAXX010101000";
    public static final String EXTRANJERO = "XEXX010101000";
    /** Sin acento: así lo comparan CFDI40130 y CFDI40146. */
    public static final String PUBLICO_EN_GENERAL = "PUBLICO EN GENERAL";
    /** Sin obligaciones fiscales (CFDI40159). */
    public static final String REGIMEN = "616";
    /** Sin efectos fiscales. */
    public static final String USO = "S01";

    /** Formato de Registro de Identidad Tributaria de c_Pais; los demás países no tienen. */
    private static final Map<String, String> FORMATO_REGISTRO = new HashMap<>();

    static {
        FORMATO_REGISTRO.put("USA", "[0-9]{9}");
        FORMATO_REGISTRO.put("CAN", "[0-9]{9}");
    }

    private RfcGenerico() {
    }

    public static boolean esNacional(String rfc) {
        return rfc != null && NACIONAL.equalsIgnoreCase(rfc.trim());
    }

    public static boolean esExtranjero(String rfc) {
        return rfc != null && EXTRANJERO.equalsIgnoreCase(rfc.trim());
    }

    public static boolean es(String rfc) {
        return esNacional(rfc) || esExtranjero(rfc);
    }

    /** Con XAXX el nombre es siempre el del SAT, sin importar cómo se registró el cliente. */
    public static String nombre(String rfc, String registrado) {
        return esNacional(rfc) ? PUBLICO_EN_GENERAL : registrado;
    }

    public static String regimen(String rfc, String registrado) {
        return es(rfc) ? REGIMEN : registrado;
    }

    /** El domicilio fiscal del receptor es el lugar de expedición (CFDI40149). */
    public static String codigoPostal(String rfc, String registrado, int lugarExpedicion) {
        return es(rfc) ? CodigoPostal.formatear(lugarExpedicion) : registrado;
    }

    /** Clave de c_Pais; el cliente la guarda sola («USA») o con su nombre («USA - Estados Unidos»). */
    public static String clavePais(String pais) {
        String clave = pais == null ? "" : pais.trim();
        return clave.length() > 3 ? clave.substring(0, 3) : clave;
    }

    /** País del residente en el extranjero; null si el atributo ResidenciaFiscal no debe existir (CFDI40151 y 40152). */
    public static String residenciaFiscal(String rfc, String pais) {
        String clave = clavePais(pais);
        return !esExtranjero(rfc) || clave.length() != 3 || "MEX".equals(clave) ? null : clave;
    }

    /** Registro fiscal del residente en el extranjero; null si no lo tiene o no debe existir (CFDI40154). */
    public static String registroTributario(String rfc, String registro) {
        return !esExtranjero(rfc) || registro == null || registro.trim().isEmpty() ? null : registro.trim();
    }

    /** Lo que le falta al cliente extranjero para facturarle; vacía con cualquier otro RFC. */
    public static List<String> erroresExtranjero(String rfc, String nombre, String pais, String registro) {
        if (!esExtranjero(rfc)) {
            return Collections.emptyList();
        }
        List<String> errores = new ArrayList<>();
        if (nombre != null && PUBLICO_EN_GENERAL.equals(sinAcentos(nombre).trim().toUpperCase())) { // CFDI40146
            errores.add("Con el RFC " + EXTRANJERO + " escriba el nombre real del cliente extranjero; "
                    + "«PUBLICO EN GENERAL» solo va con " + NACIONAL);
        }
        String residencia = residenciaFiscal(rfc, pais);
        if (residencia == null) {
            errores.add("El cliente extranjero necesita su país de residencia, distinto de México");
            return errores;
        }
        String formato = FORMATO_REGISTRO.get(residencia);
        String numero = registroTributario(rfc, registro);
        if (numero != null && (numero.length() > 40 || formato != null && !numero.matches(formato))) { // CFDI40156
            errores.add("El número de registro fiscal «" + numero + "» no tiene el formato de " + residencia
                    + (formato == null ? " (hasta 40 caracteres)" : " (9 dígitos)"));
        }
        return errores;
    }

    private static String sinAcentos(String texto) {
        return java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
