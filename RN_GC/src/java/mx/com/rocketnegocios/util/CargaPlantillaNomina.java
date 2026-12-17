package mx.com.rocketnegocios.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Reglas de carga de la plantilla de nómina que no dependen de la base de datos: cómo se lee el
 * No. empleado, qué pasa cuando un trabajador viene en varias filas y cómo se llena su recibo.
 */
public final class CargaPlantillaNomina {

    private CargaPlantillaNomina() {
    }

    /**
     * No. empleado de una celda leída como texto. Excel guarda el número 12 como «12.0»; se
     * regresa «12» para encontrar al trabajador igual que si se hubiera escrito como texto.
     */
    public static String numeroEmpleado(String valorCelda) {
        String valor = valorCelda == null ? "" : valorCelda.trim();
        if (valor.matches("\\d+\\.0+")) {
            return valor.substring(0, valor.indexOf('.'));
        }
        return valor;
    }

    /**
     * Trabajadores que vienen en más de una fila, en el orden en que aparecen. Cada uno dice en qué
     * filas viene y qué datos del trabajador (nombre, apellidos, monto del recurso propio) cambian
     * de una fila a otra. Mayúsculas y espacios de más no cuentan como diferencia.
     */
    public static List<Repetido> repetidos(List<FilaTrabajador> filas) {
        Map<String, List<FilaTrabajador>> porNumero = new LinkedHashMap<>();
        for (FilaTrabajador fila : filas) {
            porNumero.computeIfAbsent(numeroEmpleado(fila.numero), k -> new ArrayList<>()).add(fila);
        }
        List<Repetido> repetidos = new ArrayList<>();
        for (Map.Entry<String, List<FilaTrabajador>> e : porNumero.entrySet()) {
            List<FilaTrabajador> grupo = e.getValue();
            if (grupo.size() < 2) {
                continue;
            }
            List<Integer> numerosDeFila = new ArrayList<>();
            for (FilaTrabajador f : grupo) {
                numerosDeFila.add(f.filaExcel);
            }
            List<String> diferencias = new ArrayList<>();
            agregarDiferencia(diferencias, "Nombre", grupo, 0);
            agregarDiferencia(diferencias, "Apellido paterno", grupo, 1);
            agregarDiferencia(diferencias, "Apellido materno", grupo, 2);
            agregarDiferencia(diferencias, "Monto del recurso propio", grupo, 3);
            repetidos.add(new Repetido(e.getKey(), numerosDeFila, diferencias));
        }
        return repetidos;
    }

    /** Si el dato no es igual en todas las filas, agrega «Campo: «A» (filas 17, 20), «B» (fila 18)». */
    private static void agregarDiferencia(List<String> diferencias, String campo, List<FilaTrabajador> grupo, int dato) {
        Map<String, List<FilaTrabajador>> porValor = new LinkedHashMap<>();
        for (FilaTrabajador f : grupo) {
            porValor.computeIfAbsent(normalizado(f.dato(dato)), k -> new ArrayList<>()).add(f);
        }
        if (porValor.size() < 2) {
            return;
        }
        StringBuilder texto = new StringBuilder(campo).append(": ");
        boolean primero = true;
        for (List<FilaTrabajador> mismas : porValor.values()) {
            if (!primero) {
                texto.append(", ");
            }
            primero = false;
            texto.append('«').append(limpio(mismas.get(0).dato(dato))).append("» (")
                    .append(mismas.size() == 1 ? "fila " : "filas ");
            for (int i = 0; i < mismas.size(); i++) {
                texto.append(i == 0 ? "" : ", ").append(mismas.get(i).filaExcel);
            }
            texto.append(')');
        }
        diferencias.add(texto.toString());
    }

    private static String limpio(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static String normalizado(String valor) {
        return limpio(valor).replaceAll("\\s+", " ").toUpperCase();
    }

    /**
     * Llena el recibo del trabajador con los datos de la nómina. Va con cualquier régimen.
     */
    public static void llenarRecibo(RnGcNomSolicitudTrabajadorTbl recibo, RnGcTrabajadoresTbl trabajador,
            RnGcNomSolicitudesTbl solicitud, int diasPagados, Date fechaPago) {
        recibo.setTrabajadorId(trabajador);
        recibo.setSolicitudId(solicitud);
        recibo.setDiasPagados(diasPagados);
        recibo.setFechaPago(fechaPago);
        recibo.setSdi(FichaTrabajador.sdiDelRecibo(trabajador));
        recibo.setEstatus("A");
    }

    /**
     * No. empleado de la plantilla que no están en Trabajadores, en el orden en que aparecen, con el
     * nombre y apellidos de su primera fila que los trae, para ofrecer darlos de alta. Un No. vacío o
     * que no es número no se ofrece: lo avisa la validación de la plantilla.
     */
    public static List<TrabajadorNuevo> nuevos(List<FilaTrabajador> filas, java.util.function.Predicate<String> existe) {
        Map<String, TrabajadorNuevo> porNumero = new LinkedHashMap<>();
        for (FilaTrabajador fila : filas) {
            String numero = numeroEmpleado(fila.numero);
            if (!numero.matches("\\d+") || existe.test(numero)) {
                continue;
            }
            TrabajadorNuevo nuevo = porNumero.computeIfAbsent(numero, TrabajadorNuevo::new);
            nuevo.celdas.add(fila.columna + fila.filaExcel);
            if (nuevo.nombre.isEmpty() && fila.dato(0) != null && !fila.dato(0).trim().isEmpty()) {
                nuevo.nombre = fila.dato(0).trim();
                nuevo.apPaterno = fila.dato(1) == null ? "" : fila.dato(1).trim();
                nuevo.apMaterno = fila.dato(2) == null ? "" : fila.dato(2).trim();
            }
        }
        return new ArrayList<>(porNumero.values());
    }

    /** Columnas con No. empleado: A (recibo) y K, P y U (listas de deducciones, otros pagos e incapacidades). */
    private static final int[] COLUMNAS_NUMERO = {0, 10, 15, 20};
    /** Primera fila de datos de la plantilla (fila 17 de Excel). */
    private static final int PRIMERA_FILA = 16;

    /**
     * Revisa que el No. empleado de la fila sea de la persona que dice la plantilla (columnas B, C y
     * D). Un número mal escrito que existe sería el recibo de otra persona. No cuentan mayúsculas,
     * acentos ni espacios de más; sin nombre en la plantilla no se compara.
     *
     * @return el mensaje para el usuario, o {@code null} si coincide
     */
    public static String errorNombre(int filaExcel, String numero, String nombre, String apPaterno, String apMaterno,
            RnGcTrabajadoresTbl trabajador) {
        String enPlantilla = nombreCompleto(nombre, apPaterno, apMaterno);
        if (trabajador == null || enPlantilla.isEmpty()) {
            return null;
        }
        String enTrabajadores = nombreCompleto(trabajador.getNombre(), trabajador.getApPaterno(), trabajador.getApMaterno());
        if (sinAcentos(enPlantilla).equals(sinAcentos(enTrabajadores))) {
            return null;
        }
        return "Fila " + filaExcel + ": el No. empleado " + numero + " es de «" + enTrabajadores
                + "», pero la plantilla dice «" + enPlantilla + "». Revisa el número.";
    }

    private static String nombreCompleto(String nombre, String apPaterno, String apMaterno) {
        return (limpio(nombre) + " " + limpio(apPaterno) + " " + limpio(apMaterno)).trim().replaceAll("\\s+", " ").toUpperCase();
    }

    private static String sinAcentos(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /**
     * Cambia en la plantilla cada No. empleado de {@code cambios} (No. del Excel → No. asignado al
     * darlo de alta) en las columnas A, K, P y U, desde la fila 17 hasta la primera celda vacía de
     * cada columna. Una celda numérica sigue numérica y una de texto sigue de texto.
     */
    public static byte[] renumerar(byte[] archivo, Map<String, String> cambios) throws IOException {
        try (XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo));
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            XSSFSheet hoja = excel.getSheetAt(0);
            for (int columna : COLUMNAS_NUMERO) {
                for (int fila = PRIMERA_FILA;; fila++) {
                    Row row = hoja.getRow(fila);
                    Cell celda = row == null ? null : row.getCell(columna);
                    String valor = textoDe(celda);
                    if (valor.isEmpty()) {
                        break;
                    }
                    String nuevo = cambios.get(numeroEmpleado(valor));
                    if (nuevo == null) {
                        continue;
                    }
                    if (celda.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                        celda.setCellValue(Double.parseDouble(nuevo));
                    } else {
                        celda.setCellValue(nuevo);
                    }
                }
            }
            excel.write(salida);
            return salida.toByteArray();
        }
    }

    private static String textoDe(Cell celda) {
        if (celda == null) {
            return "";
        }
        if (celda.getCellType() == Cell.CELL_TYPE_NUMERIC) {
            return String.valueOf(celda.getNumericCellValue());
        }
        if (celda.getCellType() == Cell.CELL_TYPE_STRING) {
            return celda.getStringCellValue().trim();
        }
        return "";
    }

    /** Un No. empleado de la plantilla que no existe en Trabajadores. */
    public static final class TrabajadorNuevo {

        private final String numero;
        private final List<String> celdas = new ArrayList<>();
        private String nombre = "";
        private String apPaterno = "";
        private String apMaterno = "";

        TrabajadorNuevo(String numero) {
            this.numero = numero;
        }

        public String getNumero() {
            return numero;
        }

        public String getNombre() {
            return nombre;
        }

        public String getApPaterno() {
            return apPaterno;
        }

        public String getApMaterno() {
            return apMaterno;
        }

        /** «JUAN PEREZ LOPEZ»; vacío si la plantilla no trae el nombre. */
        public String getNombreCompleto() {
            return (nombre + " " + apPaterno + " " + apMaterno).trim().replaceAll("\\s+", " ");
        }

        /** Celdas de la plantilla donde viene su No. empleado: «A18, K17». */
        public String getCeldasTexto() {
            return String.join(", ", celdas);
        }
    }

    /** Datos de un trabajador en una fila de la plantilla (columnas A, B, C, D y J). */
    public static final class FilaTrabajador {

        private final int filaExcel;
        private final String columna;
        private final String numero;
        private final String[] datos;

        public FilaTrabajador(int filaExcel, String numero, String nombre, String apPaterno, String apMaterno,
                String montoRecursoPropio) {
            this(filaExcel, "A", numero, nombre, apPaterno, apMaterno, montoRecursoPropio);
        }

        /** {@code columna}: dónde viene el No. empleado (A en el recibo; K, P o U en las listas). */
        public FilaTrabajador(int filaExcel, String columna, String numero, String nombre, String apPaterno,
                String apMaterno, String montoRecursoPropio) {
            this.filaExcel = filaExcel;
            this.columna = columna;
            this.numero = numero;
            this.datos = new String[]{nombre, apPaterno, apMaterno, montoRecursoPropio};
        }

        private String dato(int i) {
            return datos[i];
        }
    }

    /** Un trabajador que viene en varias filas de la plantilla. */
    public static final class Repetido {

        private final String numero;
        private final List<Integer> filas;
        private final List<String> diferencias;

        Repetido(String numero, List<Integer> filas, List<String> diferencias) {
            this.numero = numero;
            this.filas = filas;
            this.diferencias = diferencias;
        }

        public String getNumero() {
            return numero;
        }

        public List<Integer> getFilas() {
            return filas;
        }

        /** «17, 18, 20» */
        public String getFilasTexto() {
            StringBuilder texto = new StringBuilder();
            for (Integer fila : filas) {
                texto.append(texto.length() == 0 ? "" : ", ").append(fila);
            }
            return texto.toString();
        }

        /** Datos que no son iguales en todas sus filas; vacía si todas dicen lo mismo. */
        public List<String> getDiferencias() {
            return diferencias;
        }

        /** «No. empleado 12: las filas 17 y 19 se juntaron en un solo recibo.» */
        public String aviso() {
            StringBuilder texto = new StringBuilder("No. empleado ").append(numero).append(": las filas ");
            for (int i = 0; i < filas.size(); i++) {
                texto.append(i == 0 ? "" : i == filas.size() - 1 ? " y " : ", ").append(filas.get(i));
            }
            return texto.append(" se juntaron en un solo recibo.").toString();
        }
    }
}
