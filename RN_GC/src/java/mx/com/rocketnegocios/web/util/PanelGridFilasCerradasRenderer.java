package mx.com.rocketnegocios.web.util;

import java.io.IOException;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import org.primefaces.component.panelgrid.PanelGrid;
import org.primefaces.component.panelgrid.PanelGridRenderer;

/**
 * p:panelGrid de PrimeFaces 6.2, pero cerrando la última fila cuando las celdas no la llenan.
 *
 * PrimeFaces solo escribe {@code </tr>} al completar una fila. El navegador lo tolera, pero el
 * escritor de Mojarra 2.3.9, después de escribir un {@code <option>}, saca cada etiqueta de cierre
 * de una pila: la fila sin cerrar corre todos los cierres siguientes. En una respuesta AJAX que
 * actualiza una tabla con un select y luego un diálogo con panelGrid (Usuarios > Editar > Guardar),
 * el XML queda mal formado, PrimeFaces no aplica nada y el diálogo no se cierra.
 */
public class PanelGridFilasCerradasRenderer extends PanelGridRenderer {

    @Override
    public void encodeDynamicBody(FacesContext context, PanelGrid grid, int columns) throws IOException {
        super.encodeDynamicBody(context, grid, columns);
        if (filaIncompleta(celdasRenderizadas(grid), columns)) {
            context.getResponseWriter().endElement("tr");
        }
    }

    /** Las mismas celdas que cuenta PrimeFaces: los hijos que se dibujan. */
    private static int celdasRenderizadas(PanelGrid grid) {
        int n = 0;
        for (UIComponent hijo : grid.getChildren()) {
            if (hijo.isRendered()) {
                n++;
            }
        }
        return n;
    }

    /** true si la última fila quedó abierta: hay celdas y no llenan la fila. */
    static boolean filaIncompleta(int celdas, int columnas) {
        return columnas > 0 && celdas % columnas != 0;
    }
}
