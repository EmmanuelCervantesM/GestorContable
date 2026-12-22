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

    /**
     * Personas de la columna A cuyo nombre no es el del trabajador que tiene ese No. empleado. Las filas de una
     * misma persona con el mismo número van juntas. No se decide nada: lo elige el usuario.
     */
    public static List<NombreDistinto> nombresDistintos(List<FilaTrabajador> filas,
            java.util.function.Function<String, RnGcTrabajadoresTbl> trabajador) {
        Map<String, NombreDistinto> distintos = new LinkedHashMap<>();
        Map<String, java.util.Set<String>> personasPorNumero = new LinkedHashMap<>();
        for (FilaTrabajador fila : filas) {
            String numero = numeroEmpleado(fila.numero);
            RnGcTrabajadoresTbl registrado = trabajador.apply(numero);
            boolean distinto = errorNombre(fila.filaExcel, numero, fila.dato(0), fila.dato(1), fila.dato(2), registrado) != null;
            String persona = distinto ? sinAcentos(nombreCompleto(fila.dato(0), fila.dato(1), fila.dato(2))) : "";
            personasPorNumero.computeIfAbsent(numero, k -> new java.util.HashSet<>()).add(persona);
            if (distinto) {
                distintos.computeIfAbsent(numero + "|" + persona, k -> new NombreDistinto(k, numero, fila, registrado))
                        .filas.add(fila.filaExcel);
            }
        }
        for (NombreDistinto d : distintos.values()) {
            d.unicoConEseNumero = personasPorNumero.get(d.numero).size() == 1;
        }
        return new ArrayList<>(distintos.values());
    }

    /**
     * Pone en la plantilla lo que se eligió: el nombre registrado si es la misma persona, o el número y nombre
     * del otro trabajador. Las listas (K, P y U) solo traen el número: se cambian si nadie más lo usa en la
     * columna A. Las filas no se mueven, para que los avisos sigan diciendo la fila del Excel.
     */
    public static byte[] aplicarDecisiones(byte[] archivo, List<NombreDistinto> decididos,
            java.util.function.Function<String, RnGcTrabajadoresTbl> trabajador) throws IOException {
        byte[] resultado = archivo;
        try (XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo));
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            XSSFSheet hoja = excel.getSheetAt(0);
            for (NombreDistinto d : decididos) {
                if (NombreDistinto.NO_SUBIR.equals(d.decision)) {
                    continue;
                }
                String numero = d.numeroFinal();
                RnGcTrabajadoresTbl t = trabajador.apply(numero);
                for (Integer filaExcel : d.filas) {
                    Row row = hoja.getRow(filaExcel - 1);
                    ponerNumero(row.getCell(0), numero);
                    ponerTexto(row, 1, t.getNombre());
                    ponerTexto(row, 2, t.getApPaterno());
                    ponerTexto(row, 3, t.getApMaterno());
                }
                if (d.unicoConEseNumero && !numero.equals(d.numero)) {
                    for (int i = 1; i < COLUMNAS_NUMERO.length; i++) {
                        for (int fila = PRIMERA_FILA;; fila++) {
                            Row row = hoja.getRow(fila);
                            Cell celda = row == null ? null : row.getCell(COLUMNAS_NUMERO[i]);
                            String valor = textoDe(celda);
                            if (valor.isEmpty()) {
                                break;
                            }
                            // Se marca aparte: si el número nuevo también cambia, no se cambia dos veces.
                            if (numeroEmpleado(valor).equals(d.numero)) {
                                d.pendientes.add(celda);
                            }
                        }
                    }
                }
            }
            for (NombreDistinto d : decididos) {
                for (Cell celda : d.pendientes) {
                    ponerNumero(celda, d.numeroFinal());
                }
                d.pendientes.clear();
            }
            excel.write(salida);
            resultado = salida.toByteArray();
        }
        return resultado;
    }

    private static void ponerNumero(Cell celda, String numero) {
        if (celda.getCellType() == Cell.CELL_TYPE_NUMERIC) {
            celda.setCellValue(Double.parseDouble(numero));
        } else {
            celda.setCellValue(numero);
        }
    }

    private static void ponerTexto(Row row, int columna, String texto) {
        Cell celda = row.getCell(columna) == null ? row.createCell(columna) : row.getCell(columna);
        celda.setCellValue(limpio(texto));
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
                    ponerNumero(celda, nuevo);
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

    /** Una persona de la plantilla cuyo No. empleado es de otro trabajador, y qué se eligió hacer con ella. */
    public static final class NombreDistinto {

        public static final String MISMA_PERSONA = "MISMA";
        public static final String OTRO_NUMERO = "OTRO";
        public static final String NO_SUBIR = "NO";

        private final String clave;
        private final String numero;
        private final String nombre;
        private final String apPaterno;
        private final String apMaterno;
        private final String nombreRegistrado;
        private final List<Integer> filas = new ArrayList<>();
        private final List<Cell> pendientes = new ArrayList<>();
        private boolean unicoConEseNumero;
        private String decision;
        private String otroNumero;

        NombreDistinto(String clave, String numero, FilaTrabajador fila, RnGcTrabajadoresTbl registrado) {
            this.clave = clave;
            this.numero = numero;
            this.nombre = limpio(fila.dato(0));
            this.apPaterno = limpio(fila.dato(1));
            this.apMaterno = limpio(fila.dato(2));
            this.nombreRegistrado = CargaPlantillaNomina.nombreCompleto(registrado.getNombre(), registrado.getApPaterno(),
                    registrado.getApMaterno());
        }

        /** Número y nombre: lo distingue de otra persona con el mismo número. */
        public String getClave() {
            return clave;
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

        public String getNombreCompleto() {
            return CargaPlantillaNomina.nombreCompleto(nombre, apPaterno, apMaterno);
        }

        public String getNombreRegistrado() {
            return nombreRegistrado;
        }

        /** «fila 17» o «filas 17, 20» */
        public String getFilasTexto() {
            StringBuilder texto = new StringBuilder(filas.size() == 1 ? "fila " : "filas ");
            for (int i = 0; i < filas.size(); i++) {
                texto.append(i == 0 ? "" : ", ").append(filas.get(i));
            }
            return texto.toString();
        }

        public List<Integer> getFilas() {
            return filas;
        }

        /** Si nadie más de la columna A usa ese número; entonces también son suyas las listas K, P y U. */
        public boolean isUnicoConEseNumero() {
            return unicoConEseNumero;
        }

        public String getDecision() {
            return decision;
        }

        public void setDecision(String decision) {
            this.decision = decision;
        }

        public String getOtroNumero() {
            return otroNumero;
        }

        public void setOtroNumero(String otroNumero) {
            this.otroNumero = otroNumero;
        }

        /** Con qué No. empleado se carga. */
        String numeroFinal() {
            return OTRO_NUMERO.equals(decision) ? otroNumero.trim() : numero;
        }

        /** Qué falta elegir, o {@code null} si ya está completo. */
        public String pendiente() {
            if (decision == null || decision.isEmpty()) {
                return "Elige qué hacer con «" + getNombreCompleto() + "» (No. " + numero + ").";
            }
            if (OTRO_NUMERO.equals(decision) && (otroNumero == null || otroNumero.trim().isEmpty())) {
                return "Elige el No. empleado de «" + getNombreCompleto() + "» o dalo de alta.";
            }
            return null;
        }

        /** Lo que se hizo, para el resultado de la carga. */
        public String aviso() {
            String quien = "«" + getNombreCompleto() + "» (No. " + numero + ", " + getFilasTexto() + ")";
            String listas = unicoConEseNumero ? ""
                    : " Las deducciones, otros pagos e incapacidades con el No. " + numero + " se quedaron en ese número: revísalas.";
            if (NO_SUBIR.equals(decision)) {
                return quien + " no se subió" + (unicoConEseNumero ? ", ni sus deducciones, otros pagos e incapacidades." : "." + listas);
            }
            if (OTRO_NUMERO.equals(decision)) {
                return quien + " se cargó con el No. " + otroNumero.trim() + ". Corrige tu Excel para la próxima nómina." + listas;
            }
            return quien + " se cargó como «" + nombreRegistrado + "», el nombre de Trabajadores.";
        }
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
