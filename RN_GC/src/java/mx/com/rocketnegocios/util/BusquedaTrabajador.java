package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

/**
 * Búsqueda de trabajadores para agregarlos a una nómina sin saber su número: cada palabra escrita
 * se busca en el número, el nombre, los apellidos, el RFC y la CURP.
 */
public final class BusquedaTrabajador {

    public static final int MAX_PALABRAS = 5;
    public static final int MAX_SUGERENCIAS = 20;

    private BusquedaTrabajador() {
    }

    /** «%PALABRA%» por cada palabra, en mayúsculas y sin los comodines de SQL que haya escrito el usuario. */
    public static List<String> patrones(String texto) {
        List<String> patrones = new ArrayList<>();
        if (texto == null) {
            return patrones;
        }
        for (String palabra : texto.replace("%", "").replace("_", "").trim().toUpperCase().split("\\s+")) {
            if (!palabra.isEmpty() && patrones.size() < MAX_PALABRAS) {
                patrones.add("%" + palabra + "%");
            }
        }
        return patrones;
    }

    /** sin RFC, solo número y nombre. */
    public static String etiqueta(RnGcTrabajadoresTbl t) {
        if (t == null) {
            return "";
        }
        StringBuilder nombre = new StringBuilder();
        for (String parte : new String[]{t.getApPaterno(), t.getApMaterno(), t.getNombre()}) {
            if (parte != null && !parte.trim().isEmpty()) {
                nombre.append(nombre.length() == 0 ? "" : " ").append(parte.trim());
            }
        }
        StringBuilder etiqueta = new StringBuilder(t.getNoTrabajador() == null ? "" : t.getNoTrabajador().trim())
                .append(" — ").append(nombre);
        if (t.getRfc() != null && !t.getRfc().trim().isEmpty()) {
            etiqueta.append(" — ").append(t.getRfc().trim());
        }
        return etiqueta.toString();
    }

    /** El trabajador cuyo número es exactamente lo escrito va primero; los demás quedan en su orden. */
    public static List<RnGcTrabajadoresTbl> ordenar(List<RnGcTrabajadoresTbl> encontrados, String texto) {
        String numero = texto == null ? "" : texto.trim();
        List<RnGcTrabajadoresTbl> ordenados = new ArrayList<>();
        for (RnGcTrabajadoresTbl t : encontrados) {
            if (numero.equalsIgnoreCase(t.getNoTrabajador() == null ? null : t.getNoTrabajador().trim())) {
                ordenados.add(0, t);
            } else {
                ordenados.add(t);
            }
        }
        return ordenados;
    }
}
