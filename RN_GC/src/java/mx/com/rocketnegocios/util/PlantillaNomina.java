package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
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

    /** Encabezado que se copia de la nómina anterior: D4, D6, D11 y D12. Las fechas quedan vacías. */
    public static final class Encabezado {

        private final String nombre;
        private final String tipo;
        private final String periodicidad;
        private final String origen;

        public Encabezado(String nombre, String tipo, String periodicidad, String origen) {
            this.nombre = nombre;
            this.tipo = tipo;
            this.periodicidad = periodicidad;
            this.origen = origen;
        }
    }

    /** Un trabajador con las líneas de su recibo anterior (vacías si no hay nómina anterior). */
    public static final class Recibo {

        private final RnGcTrabajadoresTbl trabajador;
        private final List<RnGcNomSolicitudesLineasTbl> lineas;
        private final BigDecimal montoRecursoPropio;

        public Recibo(RnGcTrabajadoresTbl trabajador, List<RnGcNomSolicitudesLineasTbl> lineas) {
            this(trabajador, lineas, null);
        }

        public Recibo(RnGcTrabajadoresTbl trabajador, List<RnGcNomSolicitudesLineasTbl> lineas, BigDecimal montoRecursoPropio) {
            this.trabajador = trabajador;
            this.lineas = lineas == null ? Collections.<RnGcNomSolicitudesLineasTbl>emptyList() : lineas;
            this.montoRecursoPropio = montoRecursoPropio;
        }
    }

    /** Primera fila de datos (17 en Excel). */
    private static final int PRIMERA_FILA = 16;

    /**
     * Plantilla prellenada para muchos trabajadores: el encabezado de la cuenta (D2, D3), el de la
     * nómina anterior (D4, D6, D11, D12; sin fechas) y, desde la fila 17, cada trabajador. Cada
     * percepción va en su fila con el No. empleado y el nombre (A a J) y, si es de horas extra, sus días,
     * tipo y número de horas (Z a AB); deducciones (K a N), otros
     * pagos (P a S) e incapacidades (U a X) van en sus listas, seguidas desde la fila 17, que es como
     * las lee la carga. Un trabajador sin percepciones lleva solo A a D. Las claves se escriben con el
     * mismo texto de las listas desplegables («1 - Sueldos, ...»), tomado de las hojas de catálogo.
     */
    public static byte[] prellenada(byte[] plantilla, RnGcUsuariosTbl cuenta, Encabezado encabezado, List<Recibo> recibos)
            throws IOException {
        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(plantilla));
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            XSSFSheet hoja = libro.getSheetAt(0);
            if (cuenta != null) {
                escribir(hoja, 1, cuenta.getNumeroRegistroPatronal());
                escribir(hoja, 2, cuenta.getNombreCompleto());
            }
            if (encabezado != null) {
                escribir(hoja, 3, encabezado.nombre);
                escribir(hoja, 5, encabezado.tipo);
                escribir(hoja, 10, encabezado.periodicidad);
                escribir(hoja, 11, encabezado.origen);
            }
            Map<Integer, String> percepciones = lista(libro, "Percepciones");
            Map<Integer, String> deducciones = lista(libro, "Deducciones");
            Map<Integer, String> otrosPagos = lista(libro, "TipoOtroPago");
            Map<Integer, String> incapacidades = lista(libro, "TipoIncapacidad");
            int fp = PRIMERA_FILA;
            int fd = PRIMERA_FILA;
            int fo = PRIMERA_FILA;
            int fi = PRIMERA_FILA;
            for (Recibo r : recibos == null ? Collections.<Recibo>emptyList() : recibos) {
                String no = numeroEmpleado(r.trabajador.getNoTrabajador());
                boolean conPercepcion = false;
                for (RnGcNomSolicitudesLineasTbl l : r.lineas) {
                    if (l.getPercepcionId() != null) {
                        Row row = fila(hoja, fp++);
                        trabajador(row, no, r.trabajador);
                        texto(row, 4, l.getPercepcionId().getDescripcion());
                        texto(row, 5, clave(percepciones, l.getPercepcionId().getCveTipoPercepcion(), l.getPercepcionId().getDescripcion()));
                        texto(row, 6, l.getTipoConcepto());
                        numero(row, 7, l.getTotalGravado());
                        numero(row, 8, l.getTotalExento());
                        if (!conPercepcion) {
                            numero(row, 9, r.montoRecursoPropio);
                        }
                        if (l.getTipoHorasId() != null) {
                            numero(row, HorasExtraNomina.COLUMNA_DIAS, l.getDiasHorasExtra() == null ? null : new BigDecimal(l.getDiasHorasExtra()));
                            texto(row, HorasExtraNomina.COLUMNA_TIPO, clave(Collections.<Integer, String>emptyMap(),
                                    l.getTipoHorasId().getCveTipoHoras(), l.getTipoHorasId().getDescripcion()));
                            numero(row, HorasExtraNomina.COLUMNA_HORAS, l.getHorasExtra() == null ? null : new BigDecimal(l.getHorasExtra()));
                        }
                        conPercepcion = true;
                    } else if (l.getDeduccionId() != null) {
                        Row row = fila(hoja, fd++);
                        texto(row, 10, no);
                        texto(row, 11, clave(deducciones, l.getDeduccionId().getCveTipoDeduccion(), l.getDeduccionId().getDescripcion()));
                        texto(row, 12, l.getTipoConcepto());
                        numero(row, 13, l.getTotalGravado());
                    } else if (l.getTipoOtroPagoId() != null) {
                        Row row = fila(hoja, fo++);
                        texto(row, 15, no);
                        texto(row, 16, clave(otrosPagos, l.getTipoOtroPagoId().getCveTipoOtroPago(), l.getTipoOtroPagoId().getDescripcion()));
                        texto(row, 17, l.getTipoConcepto());
                        numero(row, 18, l.getTotalGravado());
                    } else if (l.getTipoIncapacidadId() != null) {
                        Row row = fila(hoja, fi++);
                        texto(row, 20, no);
                        numero(row, 21, l.getDiasIncapacidad() == null ? null : new BigDecimal(l.getDiasIncapacidad()));
                        texto(row, 22, clave(incapacidades, l.getTipoIncapacidadId().getCveTipoIncapacidad(),
                                l.getTipoIncapacidadId().getDescripcion()));
                        numero(row, 23, l.getTotalGravado());
                    }
                }
                if (!conPercepcion) {
                    trabajador(fila(hoja, fp++), no, r.trabajador);
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    /** No. empleado como texto: «7.0» (número de Excel) queda «7»; {@code null} se queda {@code null}. */
    public static String numeroEmpleado(String valor) {
        if (valor == null) {
            return null;
        }
        String v = valor.trim();
        return v.matches("\\d+\\.0+") ? v.substring(0, v.indexOf('.')) : v;
    }

    /** Clave numérica → texto de la columna F de la hoja de catálogo («1 - Sueldos, ...»). */
    private static Map<Integer, String> lista(XSSFWorkbook libro, String nombreHoja) {
        Map<Integer, String> mapa = new HashMap<>();
        XSSFSheet hoja = libro.getSheet(nombreHoja);
        if (hoja == null) {
            return mapa;
        }
        for (Row row : hoja) {
            Cell a = row.getCell(0);
            Cell f = row.getCell(5);
            Integer clave = a == null ? null : entero(a.getCellType() == Cell.CELL_TYPE_NUMERIC
                    ? String.valueOf((long) a.getNumericCellValue()) : a.getStringCellValue());
            if (clave != null && f != null) {
                int tipo = f.getCellType() == Cell.CELL_TYPE_FORMULA ? f.getCachedFormulaResultType() : f.getCellType();
                if (tipo == Cell.CELL_TYPE_STRING) {
                    mapa.put(clave, f.getStringCellValue());
                }
            }
        }
        return mapa;
    }

    private static String clave(Map<Integer, String> lista, String clave, String descripcion) {
        Integer n = entero(clave);
        if (n != null && lista.containsKey(n)) {
            return lista.get(n);
        }
        return n == null ? descripcion : n + " - " + (descripcion == null ? "" : descripcion);
    }

    private static Integer entero(String texto) {
        try {
            return texto == null ? null : Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Row fila(XSSFSheet hoja, int n) {
        return hoja.getRow(n) == null ? hoja.createRow(n) : hoja.getRow(n);
    }

    private static void trabajador(Row row, String no, RnGcTrabajadoresTbl t) {
        texto(row, 0, no);
        texto(row, 1, t.getNombre());
        texto(row, 2, t.getApPaterno());
        texto(row, 3, t.getApMaterno());
    }

    private static void texto(Row row, int columna, String valor) {
        if (valor == null) {
            return;
        }
        Cell c = row.getCell(columna) == null ? row.createCell(columna) : row.getCell(columna);
        c.setCellType(Cell.CELL_TYPE_STRING);
        c.setCellValue(valor);
    }

    private static void numero(Row row, int columna, BigDecimal valor) {
        if (valor == null) {
            return;
        }
        Cell c = row.getCell(columna) == null ? row.createCell(columna) : row.getCell(columna);
        c.setCellValue(valor.doubleValue());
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
