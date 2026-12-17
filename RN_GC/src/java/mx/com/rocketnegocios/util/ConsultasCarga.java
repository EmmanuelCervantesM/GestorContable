package mx.com.rocketnegocios.util;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

/**
 * Consultas de la carga de la plantilla de nómina hechas una sola vez: con 1000 trabajadores, cada fila
 * consultaba su percepción, deducción, trabajador y contrato. Se crea una por carga, así que lo que se
 * cambie en los catálogos o en los trabajadores entre una carga y otra sí se ve.
 */
public final class ConsultasCarga {

    private ConsultasCarga() {
    }

    /** Resultado de una consulta por clave; también recuerda cuando no encontró nada. */
    public static final class Memo<K, V> {

        private final Function<K, V> consulta;
        private final Map<K, V> resultados = new HashMap<>();

        public Memo(Function<K, V> consulta) {
            this.consulta = consulta;
        }

        public V get(K clave) {
            if (!resultados.containsKey(clave)) {
                resultados.put(clave, consulta.apply(clave));
            }
            return resultados.get(clave);
        }
    }

    /**
     * Trabajadores de la cuenta por No. empleado. La consulta de antes ({@code noTrabajador = :numero} en
     * MariaDB, intercalación utf8_general_ci) no distingue mayúsculas ni espacios al final; la clave del
     * mapa hace lo mismo y, si dos se parecen, gana el primero, como el {@code get(0)} de la consulta.
     */
    public static Map<String, RnGcTrabajadoresTbl> porNumero(List<RnGcTrabajadoresTbl> trabajadores) {
        Map<String, RnGcTrabajadoresTbl> mapa = new LinkedHashMap<>();
        if (trabajadores != null) {
            for (RnGcTrabajadoresTbl t : trabajadores) {
                String clave = clave(t.getNoTrabajador());
                if (clave != null && !mapa.containsKey(clave)) {
                    mapa.put(clave, t);
                }
            }
        }
        return mapa;
    }

    public static RnGcTrabajadoresTbl trabajador(Map<String, RnGcTrabajadoresTbl> mapa, String numero) {
        String clave = clave(numero);
        return clave == null ? null : mapa.get(clave);
    }

    private static String clave(String numero) {
        return numero == null ? null : numero.replaceAll("\\s+$", "").toLowerCase(Locale.ROOT);
    }
}
