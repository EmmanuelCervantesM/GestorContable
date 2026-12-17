package mx.com.rocketnegocios.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Lectura de la plantilla de trabajadores ({@code Trabajadores_Formulario.xlsm}). La columna A
 * lleva S (sueldos y salarios: régimen 02, 03, 04, 12 y 13) o A (asimilados a salarios: del 05 al
 * 11 y 99), como separa «Información nómina 12092026». El formulario VBA del archivo todavía
 * escribe «Salariado» o «Asimilado», así que esas palabras también valen.
 */
public final class PlantillaTrabajadores {

    public static final String ARCHIVO_NO_EXCEL =
            "El archivo no es un Excel válido (.xlsx o .xlsm). Descarga la plantilla y vuelve a intentarlo.";

    private PlantillaTrabajadores() {
    }

    /** Tipo de trabajador de la columna A; {@code null} si no es S, A, Salariado ni Asimilado. */
    public static String tipoDeColumnaA(String valor) {
        if (valor == null) {
            return null;
        }
        String v = valor.trim();
        if (v.equalsIgnoreCase("S") || v.equalsIgnoreCase(TipoTrabajador.SALARIADO)) {
            return TipoTrabajador.SALARIADO;
        }
        if (v.equalsIgnoreCase("A") || v.equalsIgnoreCase(TipoTrabajador.ASIMILADO)) {
            return TipoTrabajador.ASIMILADO;
        }
        return null;
    }

    /** Motivo de rechazo cuando la columna A no trae un tipo válido. */
    public static String errorTipo(String valor) {
        return "la columna S / A debe tener S (sueldos y salarios) o A (asimilado a salarios) (valor: '"
                + (valor == null ? "" : valor.trim()) + "').";
    }

    /**
     * Fecha de inicio laboral en aaaa-mm-dd; también aaaa/mm/dd, que es como la escribe el
     * formulario VBA cuando la celda queda como texto. {@code null} si no es una fecha válida.
     */
    public static Date fechaInicio(String valor) {
        if (valor == null || !valor.trim().matches("\\d{4}[-/]\\d{2}[-/]\\d{2}")) {
            return null;
        }
        SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd");
        formato.setLenient(false);
        try {
            return formato.parse(valor.trim().replace('/', '-'));
        } catch (ParseException e) {
            return null;
        }
    }

    /** «05 - Asimilado»: el régimen con su tipo (columna SYS / ASIM de la lista); sin tipo, solo la clave. */
    public static String regimenConTipo(String claveRegimen) {
        if (claveRegimen == null) {
            return null;
        }
        String tipo = ReglasNomina.tipoTrabajadorPorRegimen(claveRegimen);
        return tipo == null ? claveRegimen : claveRegimen + " - " + tipo;
    }

    /**
     * Motivo de rechazo de un valor escrito que no está en su catálogo ({@code motivo}, por ejemplo
     * «tipo de contrato no válido»); {@code null} si está en el catálogo o viene vacío.
     */
    public static String errorCatalogo(String motivo, String valor, boolean encontrado) {
        if (encontrado || valor == null || valor.trim().isEmpty()) {
            return null;
        }
        return motivo + " '" + valor.trim() + "'.";
    }
}
