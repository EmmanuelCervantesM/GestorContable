package mx.com.rocketnegocios.web.util;

import javax.faces.event.AbortProcessingException;
import javax.faces.event.SystemEvent;
import javax.faces.event.SystemEventListener;
import org.primefaces.component.datatable.DataTable;

/**
 * PrimeFaces 6.2 deja fijo en inglés el mensaje de tabla vacía ("No records found.") y no lo
 * toma de ningún bundle. Este listener (registrado en faces-config para PostAddToViewEvent de
 * DataTable) lo pone en español en todas las tablas que no definen su propio {@code emptyMessage}.
 */
public class MensajeTablaVacia implements SystemEventListener {

    static final String EN_INGLES = "No records found.";
    public static final String EN_ESPANOL = "No se encontraron registros.";

    @Override
    public void processEvent(SystemEvent event) throws AbortProcessingException {
        DataTable tabla = (DataTable) event.getSource();
        if (tabla.getValueExpression("emptyMessage") == null && EN_INGLES.equals(tabla.getEmptyMessage())) {
            tabla.setEmptyMessage(EN_ESPANOL);
        }
    }

    @Override
    public boolean isListenerForSource(Object source) {
        return source instanceof DataTable;
    }
}
