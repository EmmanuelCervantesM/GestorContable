package mx.com.rocketnegocios.util;

import java.util.regex.Pattern;

/**
 * Reglas comunes para saber si el PAC ya timbró un CFDI (R1 y R6 de
 * {@code listas-nomina-pruebas.md}, 3.4).
 */
public final class TimbradoUtil {

    private static final Pattern UUID = Pattern.compile(
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}");

    private TimbradoUtil() {
    }

    /**
     * Indica si el texto es un UUID del timbre fiscal. Los métodos de timbrado dejan {@code " "}
     * cuando el XML no trae {@code tfd:TimbreFiscalDigital} (R8), así que no basta con revisar
     * {@code null}.
     */
    public static boolean esUuid(String uuid) {
        return uuid != null && UUID.matcher(uuid.trim()).matches();
    }
}
