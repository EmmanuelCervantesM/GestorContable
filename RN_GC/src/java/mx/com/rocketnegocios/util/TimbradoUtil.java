package mx.com.rocketnegocios.util;

import java.util.regex.Pattern;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;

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

    /**
     * R15: descuenta un timbre (un restante menos, un usado más) solo si el PAC timbró. Si el XML
     * no pasó el XSD, las reglas de nómina o el PAC lo rechazó, no se gastó ningún timbre.
     *
     * @return {@code true} si se descontó; el llamador guarda el registro solo en ese caso.
     */
    public static boolean descontarSiTimbro(RnGcTimbresTbl timbres, boolean timbro) {
        if (!timbro || timbres == null) {
            return false;
        }
        timbres.setTimbresRestantes(timbres.getTimbresRestantes() - 1);
        timbres.setTimbresUsados(timbres.getTimbresUsados() + 1);
        return true;
    }
}
