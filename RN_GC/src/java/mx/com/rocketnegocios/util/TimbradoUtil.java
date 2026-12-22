package mx.com.rocketnegocios.util;

import java.util.List;
import java.util.regex.Pattern;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcFolioserieTbl;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;

/**
 * Reglas comunes para saber si el PAC ya timbró un CFDI (R1 y R6 de
 * {@code TODO/riesgos-timbrado-cancelacion.md}).
 */
public final class TimbradoUtil {

    private static final Pattern UUID = Pattern.compile(
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}");

    /**
     * R5: estatus del CFDI que se mandó al PAC y no regresó timbre. Su {@code xmlTrama} es el XML sellado
     * que se envió; se reenvía ese mismo, sin volver a sellarlo.
     */
    public static final String SIN_RESPUESTA = "Sin respuesta PAC"; // cabe en estatus varchar(20)

    /** Estatus del CFDI que quedó sin respuesta y que el PAC rechazó al reenviarlo. */
    public static final String RECHAZADO = "Rechazado PAC";

    private TimbradoUtil() {
    }

    /** Deja en el CFDI el XML sellado que se envió, para reenviarlo igual. */
    public static void marcarSinRespuesta(RnGcCfdisTbl cfdi, String xmlSellado, String motivo) {
        String respuesta = "Sin timbre: " + motivo + ". Se reenviará el mismo XML.";
        cfdi.setXmlTrama(xmlSellado);
        cfdi.setEstatus(SIN_RESPUESTA);
        cfdi.setRespuestaTimbrado(respuesta.length() > 250 ? respuesta.substring(0, 250) : respuesta);
    }

    /** Indica si el CFDI espera que se reenvíe su XML sellado al PAC. */
    public static boolean sinRespuesta(RnGcCfdisTbl cfdi) {
        return cfdi != null && SIN_RESPUESTA.equals(cfdi.getEstatus()) && !esUuid(cfdi.getUuid())
                && cfdi.getXmlTrama() != null && !cfdi.getXmlTrama().trim().isEmpty();
    }

    /** R12: primer folio de la lista, o {@code null} si la serie no tiene folio registrado. */
    public static RnGcFolioserieTbl primerFolio(List<RnGcFolioserieTbl> folios) {
        return folios == null || folios.isEmpty() ? null : folios.get(0);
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
     * no pasó el XSD, las reglas de nómina o el PAC lo rechazó, no se descuenta de los timbres del
     * sistema. Ojo: el PAC sí cobra de su saldo los intentos que rechaza.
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

    /**
     * Confirmación que se muestra antes de mandar al PAC: el PAC cobra también los intentos que
     * rechaza (por ejemplo, CFDI40147 por un código postal del receptor que no coincide con el SAT),
     * y esos datos solo los puede validar el PAC al timbrar.
     */
    public static final String CONFIRMAR_ANTES_DE_TIMBRAR
            = "El PAC cobra el timbre aunque rechace el comprobante. Revise dos veces los datos antes de timbrar: "
            + "RFC, nombre, código postal y régimen fiscal del receptor, conceptos e importes. ¿Desea timbrar?";

    /**
     * Aviso de un recibo que el PAC rechazó, con el motivo tal cual lo regresa (código y descripción
     * del SAT) para saber qué corregir. El contador del sistema no baja.
     */
    public static String avisoRechazoPac(String resultado) {
        return "el PAC rechazó el recibo (" + resultado + "). No se descontó de los timbres del sistema; "
                + "corrija lo que indica el PAC y vuelva a timbrar.";
    }
}
