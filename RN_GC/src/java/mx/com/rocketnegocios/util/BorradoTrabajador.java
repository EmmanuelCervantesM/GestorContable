package mx.com.rocketnegocios.util;

/**
 * Regla para eliminar un trabajador: si ya tiene recibos de nómina no se elimina, porque los
 * timbrados ya están ante el SAT y la base no deja borrar a quien está en un recibo (llave foránea
 * de rn_gc_nom_solicitud_trabajador_tbl).
 */
public final class BorradoTrabajador {

    private BorradoTrabajador() {
    }

    /**
     * El aviso para el usuario, o {@code null} si se puede eliminar.
     *
     * @param timbrados recibos del trabajador ya timbrados
     * @param sinTimbrar recibos del trabajador que aún no se timbran
     */
    public static String motivoParaNoBorrar(String nombre, long timbrados, long sinTimbrar) {
        if (timbrados > 0) {
            return "No se puede eliminar a " + nombre + ": ya tiene " + recibos(timbrados) + (timbrados == 1 ? " timbrado." : " timbrados.");
        }
        if (sinTimbrar > 0) {
            return "No se puede eliminar a " + nombre + ": está en " + recibos(sinTimbrar) + " sin timbrar.";
        }
        return null;
    }

    private static String recibos(long n) {
        return n + (n == 1 ? " recibo de nómina" : " recibos de nómina");
    }
}
