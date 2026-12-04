package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

/**
 * Ficha del trabajador que se llena sola al capturar su número de empleado en «Timbrar Nómina»:
 * los 10 campos que la plantilla de trabajadores marca como «PANTALLA», en el mismo orden. Son
 * los datos para saber de quién se trata y los que pide el timbrado.
 */
public final class FichaTrabajador {

    private FichaTrabajador() {
    }

    /** El número capturado sin espacios, o {@code null} si viene vacío. */
    public static String numero(String capturado) {
        if (capturado == null) {
            return null;
        }
        String limpio = capturado.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    /** Etiqueta → valor para mostrar; un dato que falta queda como cadena vacía. */
    public static Map<String, String> de(RnGcTrabajadoresTbl t) {
        Map<String, String> ficha = new LinkedHashMap<>();
        ficha.put("No. empleado", texto(t.getNoTrabajador()));
        ficha.put("SYS / ASIM", texto(t.getTipoEmpleado()));
        ficha.put("Nombre", texto(t.getNombreCompleto()));
        ficha.put("CURP", texto(t.getCurp()));
        ficha.put("RFC", texto(t.getRfc()));
        ficha.put("NSS", texto(t.getNss()));
        ficha.put("Fecha de inicio", t.getFechaInicio() == null ? "" : new SimpleDateFormat("dd/MM/yyyy").format(t.getFechaInicio()));
        ficha.put("Salario base", importe(t.getSalarioBase()));
        ficha.put("SDI", importe(t.getSdi()));
        ficha.put("Sindicalizado", sindicalizado(t.getSindicalizado()));
        return ficha;
    }

    /**
     * SDI del recibo, con la misma regla que la carga de la plantilla de nómina: solo los de
     * sueldos (tipo de persona «02») lo llevan; los asimilados («09») y los que no lo tienen
     * capturado quedan sin SDI.
     */
    public static BigDecimal sdiDelRecibo(RnGcTrabajadoresTbl t) {
        String sdi = texto(t.getSdi());
        if (!"02".equals(t.getTipoPersona()) || sdi.isEmpty()) {
            return null;
        }
        return new BigDecimal(sdi);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    /** Importe con 2 decimales; si no es número se muestra tal cual. */
    private static String importe(String valor) {
        String v = texto(valor);
        if (v.isEmpty()) {
            return "";
        }
        try {
            return new BigDecimal(v).setScale(2, RoundingMode.HALF_UP).toPlainString();
        } catch (NumberFormatException e) {
            return v;
        }
    }

    /** En la BD se guarda «S», «Si», «Sí» o «N»; se muestra como en el XML: «Sí» o «No». */
    private static String sindicalizado(String valor) {
        String v = texto(valor).toUpperCase();
        if (v.isEmpty()) {
            return "";
        }
        return v.startsWith("S") ? "Sí" : "No";
    }
}
