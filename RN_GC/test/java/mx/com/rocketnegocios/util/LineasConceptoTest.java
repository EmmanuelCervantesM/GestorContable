package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import org.testng.annotations.Test;

/**
 * Quitar una percepción, deducción, otro pago o incapacidad del diálogo de edición: se quita la fila
 * que se eligió (aunque haya varias nuevas sin guardar) y, si ya estaba guardada, queda marcada para
 * borrarse de la BD al guardar. Se compara con {@code ==}: la entidad iguala dos filas sin id, y
 * {@code assertSame} de TestNG 7.4 no distinguió esas filas.
 */
public class LineasConceptoTest {

    private static RnGcNomSolicitudesLineasTbl linea(Integer id) {
        RnGcNomSolicitudesLineasTbl l = new RnGcNomSolicitudesLineasTbl();
        l.setId(id);
        return l;
    }

    @Test
    public void quitaLaFilaNuevaElegidaYNoLaPrimera() {
        RnGcNomSolicitudesLineasTbl primera = linea(null);
        RnGcNomSolicitudesLineasTbl segunda = linea(null);
        List<RnGcNomSolicitudesLineasTbl> lista = new ArrayList<>();
        lista.add(primera);
        lista.add(segunda);
        List<RnGcNomSolicitudesLineasTbl> eliminadas = new ArrayList<>();

        LineasConcepto.quitar(lista, segunda, eliminadas);

        assertEquals(lista.size(), 1);
        assertTrue(lista.get(0) == primera, "debe quedar la primera fila");
        assertTrue(eliminadas.isEmpty(), "una fila nueva no se borra de la BD");
    }

    @Test
    public void laFilaGuardadaQuedaMarcadaParaBorrarse() {
        RnGcNomSolicitudesLineasTbl guardada = linea(5);
        RnGcNomSolicitudesLineasTbl nueva = linea(null);
        List<RnGcNomSolicitudesLineasTbl> lista = new ArrayList<>();
        lista.add(nueva);
        lista.add(guardada);
        List<RnGcNomSolicitudesLineasTbl> eliminadas = new ArrayList<>();

        LineasConcepto.quitar(lista, guardada, eliminadas);

        assertEquals(lista.size(), 1);
        assertTrue(lista.get(0) == nueva, "debe quedar la fila nueva");
        assertEquals(eliminadas.size(), 1);
        assertTrue(eliminadas.get(0) == guardada, "se marca la fila guardada");
    }
}
