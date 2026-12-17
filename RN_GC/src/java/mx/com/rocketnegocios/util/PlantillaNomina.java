package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Plantilla de nómina que se descarga. El archivo del sistema viene sin datos; al descargarla se le
 * pone el encabezado de la cuenta: D2, el registro patronal (sale como RegistroPatronal en el XML),
 * y D3, la razón social. Lo demás lo llena quien la baja.
 */
public final class PlantillaNomina {

    private PlantillaNomina() {
    }

    /** La plantilla con el encabezado de la cuenta; sin cuenta, la misma plantilla. */
    public static byte[] paraCuenta(byte[] plantilla, RnGcUsuariosTbl cuenta) throws IOException {
        if (cuenta == null) {
            return plantilla;
        }
        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(plantilla));
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            XSSFSheet hoja = libro.getSheetAt(0);
            escribir(hoja, 1, cuenta.getNumeroRegistroPatronal());
            escribir(hoja, 2, cuenta.getNombreCompleto());
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    /**
     * Revisión de D2 (registro patronal) para una fila de trabajador. Por NOM42 y NOM43 el
     * RegistroPatronal solo va con TipoContrato del 01 al 08 (sueldos); con asimilados (09, 10 o
     * 99) no sale en el XML, así que D2 vacía solo es error si el trabajador es de sueldos.
     *
     * @return el mensaje para el usuario, o {@code null} si está bien
     */
    public static String errorRegistroPatronal(String valorD2, int filaExcel, String tipoContrato) {
        if (valorD2 != null && !valorD2.trim().isEmpty()) {
            return null;
        }
        if (!ReglasNomina.llevaRegistroPatronal(tipoContrato)) {
            return null;
        }
        return "La celda D2 (registro patronal) está vacía y la fila " + filaExcel + " es de sueldos (TipoContrato "
                + tipoContrato.trim() + "); con TipoContrato 01 a 08 el recibo lleva el registro patronal.";
    }

    /** Escribe el texto en la columna D de la fila; vacío o {@code null} no escribe nada. */
    private static void escribir(XSSFSheet hoja, int fila, String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return;
        }
        Row row = hoja.getRow(fila) == null ? hoja.createRow(fila) : hoja.getRow(fila);
        Cell celda = row.getCell(3) == null ? row.createCell(3) : row.getCell(3);
        celda.setCellValue(texto.trim());
    }

    /**
     * Revisión de D12 (origen del recurso). Solo la cuenta de gobierno (adherida al SNCF) lo lleva
     * en el XML; a la privada no se le pide ni se le revisa. {@code null} si está bien.
     */
    public static String errorOrigen(boolean gobierno, String valorD12, boolean existeEnCatalogo) {
        if (!gobierno) {
            return null;
        }
        if (valorD12 == null || valorD12.trim().isEmpty()) {
            return "La celda D12 (origen del recurso) está vacía; la cuenta es de gobierno (SNCF).";
        }
        return existeEnCatalogo ? null
                : "El valor '" + valorD12.trim() + "' en la celda D12 no existe en el catálogo de origen del recurso.";
    }

    /**
     * Revisión de la columna J (monto del recurso propio) de una fila de trabajador: con ingresos
     * mixtos es obligatorio y numérico (NOM48); con otro origen debe ir vacío (NOM49).
     */
    public static String errorMontoRecursoPropio(boolean mixtos, String valorJ, int filaExcel) {
        boolean vacio = valorJ == null || valorJ.trim().isEmpty();
        if (!mixtos) {
            return vacio ? null : "Fila " + filaExcel + ": el monto del recurso propio (columna J) solo va con ingresos mixtos.";
        }
        if (vacio) {
            return "Fila " + filaExcel + ": con ingresos mixtos falta el monto del recurso propio (columna J).";
        }
        try {
            new java.math.BigDecimal(valorJ.trim());
            return null;
        } catch (NumberFormatException e) {
            return "Fila " + filaExcel + ": el monto del recurso propio (columna J) debe ser numérico.";
        }
    }
}
