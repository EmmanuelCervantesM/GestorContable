package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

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

    /** Datos de un trabajador en una fila de la plantilla (columnas A, B, C, D y J). */
    public static final class FilaTrabajador {

        private final int filaExcel;
        private final String numero;
        private final String[] datos;

        public FilaTrabajador(int filaExcel, String numero, String nombre, String apPaterno, String apMaterno,
                String montoRecursoPropio) {
            this.filaExcel = filaExcel;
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
