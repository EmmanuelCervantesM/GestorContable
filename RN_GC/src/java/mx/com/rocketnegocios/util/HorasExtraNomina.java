package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Horas extra del recibo de nómina. La percepción 019 lleva el nodo {@code nomina12:HorasExtra} con los
 * días, el tipo (c_TipoHoras: 01 dobles, 02 triples, 03 simples), el número de horas y el importe pagado
 * (matriz de errores rev. E, NOM84 y NOM85; guía de llenado, pp. 57 a 59). Cada tipo de horas va en su
 * propia percepción 019.
 */
public final class HorasExtraNomina {

    /** Clave de la percepción «Horas extra». */
    public static final String PERCEPCION = "019";
    /** Columnas Z, AA y AB de la plantilla, en la misma fila que la percepción. */
    public static final int COLUMNA_DIAS = 25;
    public static final int COLUMNA_TIPO = 26;
    public static final int COLUMNA_HORAS = 27;

    private static final String NS_NOMINA = "http://www.sat.gob.mx/nomina12";

    private HorasExtraNomina() {
    }

    /**
     * Agrega el nodo a la percepción 019. ImportePagado es el gravado más el exento de la percepción. Si
     * falta algún dato no agrega nada: {@link ReglasNomina} frena el recibo con NOM84 antes del PAC.
     *
     * @return {@code true} si agregó el nodo.
     */
    public static boolean agregar(Document doc, Element percepcion, RnGcNomSolicitudesLineasTbl linea) {
        if (!esHorasExtra(linea) || !completa(linea)) {
            return false;
        }
        Element horas = percepcion.getNamespaceURI() == null ? doc.createElement("nomina12:HorasExtra")
                : doc.createElementNS(NS_NOMINA, "nomina12:HorasExtra");
        horas.setAttribute("Dias", String.valueOf(linea.getDiasHorasExtra()));
        horas.setAttribute("TipoHoras", linea.getTipoHorasId().getCveTipoHoras());
        horas.setAttribute("HorasExtra", String.valueOf(linea.getHorasExtra()));
        horas.setAttribute("ImportePagado", cero(linea.getTotalGravado()).add(cero(linea.getTotalExento()))
                .setScale(2, RoundingMode.HALF_UP).toPlainString());
        percepcion.appendChild(horas);
        return true;
    }

    /**
     * Antes de guardar una percepción: si no es 019, quita los datos de horas extra que hayan quedado.
     *
     * @return {@code true} si es 019 y le falta algún dato
     */
    public static boolean limpiarOFaltan(RnGcNomSolicitudesLineasTbl linea) {
        if (esHorasExtra(linea)) {
            return !completa(linea);
        }
        linea.setDiasHorasExtra(null);
        linea.setHorasExtra(null);
        linea.setTipoHorasId(null);
        return false;
    }

    /**
     * Revisa los datos de horas extra de una fila de la plantilla. Una 019 sin ninguno de los tres datos se
     * acepta (se pueden capturar después en la pantalla), igual que en las plantillas sin estas columnas.
     *
     * @return el mensaje para el usuario, o {@code null} si está bien
     */
    public static String errorFila(int filaExcel, String clavePercepcion, String dias, String tipo, String horas) {
        if (vacio(dias) && vacio(tipo) && vacio(horas)) {
            return null;
        }
        String fila = "Fila " + filaExcel + ": ";
        if (!PERCEPCION.equals(clavePercepcion)) {
            return fila + "los datos de horas extra (columnas Z, AA y AB) solo van con la percepción 19.";
        }
        if (dias(dias) == null) {
            return fila + "los días de horas extra (columna Z) deben ser un número entero de 1 o más.";
        }
        if (claveTipo(tipo) == null) {
            return fila + "el tipo de horas extra (columna AA) debe ser 1 - Dobles, 2 - Triples o 3 - Simples.";
        }
        if (horas(horas) == null) {
            return fila + "el número de horas extra (columna AB) debe ser de 1 o más.";
        }
        return null;
    }

    /** Clave de c_TipoHoras de «1 - Dobles», «1», «1.0» o «01»; {@code null} si no es 1, 2 ni 3. */
    public static String claveTipo(String valor) {
        BigDecimal clave = vacio(valor) ? null : numero(valor.split(" - ")[0]);
        for (int i = 1; clave != null && i <= 3; i++) {
            if (clave.compareTo(BigDecimal.valueOf(i)) == 0) {
                return "0" + i;
            }
        }
        return null;
    }

    /** Días en que hubo horas extra: entero de 1 o más; si no, {@code null}. */
    public static Integer dias(String valor) {
        BigDecimal dias = numero(valor);
        return dias == null || dias.stripTrailingZeros().scale() > 0 ? null : desdeUno(dias);
    }

    /** Número de horas; las fracciones se redondean, como pide la guía de llenado. {@code null} si no llega a 1. */
    public static Integer horas(String valor) {
        BigDecimal horas = numero(valor);
        return horas == null ? null : desdeUno(horas.setScale(0, RoundingMode.HALF_UP));
    }

    private static Integer desdeUno(BigDecimal n) {
        return n.signum() <= 0 || n.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0 ? null : n.intValue();
    }

    private static boolean esHorasExtra(RnGcNomSolicitudesLineasTbl linea) {
        return linea.getPercepcionId() != null && PERCEPCION.equals(linea.getPercepcionId().getCveTipoPercepcion());
    }

    private static boolean completa(RnGcNomSolicitudesLineasTbl linea) {
        return linea.getTipoHorasId() != null && linea.getDiasHorasExtra() != null && linea.getDiasHorasExtra() > 0
                && linea.getHorasExtra() != null && linea.getHorasExtra() > 0;
    }

    private static BigDecimal numero(String valor) {
        try {
            return vacio(valor) ? null : new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal cero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}
