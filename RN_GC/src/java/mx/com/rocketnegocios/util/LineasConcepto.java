package mx.com.rocketnegocios.util;

import java.util.Iterator;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;

/**
 * Filas de percepciones, deducciones, otros pagos e incapacidades del diálogo de edición del recibo.
 */
public final class LineasConcepto {

    private LineasConcepto() {
    }

    /**
     * Quita de la lista la fila elegida. Se busca por referencia y no con {@code equals}: la entidad
     * iguala todas las filas sin id, así que {@code remove} quitaba la primera fila nueva y no la
     * elegida. Si la fila ya estaba guardada, se agrega a {@code eliminadas} para borrarla al guardar.
     */
    public static void quitar(List<RnGcNomSolicitudesLineasTbl> lista, RnGcNomSolicitudesLineasTbl item,
            List<RnGcNomSolicitudesLineasTbl> eliminadas) {
        if (lista == null || item == null) {
            return;
        }
        for (Iterator<RnGcNomSolicitudesLineasTbl> it = lista.iterator(); it.hasNext();) {
            if (it.next() == item) {
                it.remove();
                if (item.getId() != null) {
                    eliminadas.add(item);
                }
                return;
            }
        }
    }
}
