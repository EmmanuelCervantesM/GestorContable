package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import org.testng.annotations.Test;

/** Buscar un trabajador para la nómina sin saber su número: por nombre, apellidos, RFC o CURP. */
public class BusquedaTrabajadorTest {

    /** Cada palabra escrita busca por separado, sin importar mayúsculas ni espacios de más. */
    @Test
    public void cadaPalabraEsUnPatron() {
        assertEquals(BusquedaTrabajador.patrones("  juan  pérez "), Arrays.asList("%JUAN%", "%PÉREZ%"));
        assertEquals(BusquedaTrabajador.patrones("PELJ800101"), Arrays.asList("%PELJ800101%"));
    }

    /** Los comodines de SQL que escriba el usuario no cuentan; sin texto no se busca. */
    @Test
    public void sinTextoOComodinesNoHayPatron() {
        assertTrue(BusquedaTrabajador.patrones("").isEmpty());
        assertTrue(BusquedaTrabajador.patrones(null).isEmpty());
        assertTrue(BusquedaTrabajador.patrones(" % _ ").isEmpty());
        assertEquals(BusquedaTrabajador.patrones("12%"), Arrays.asList("%12%"));
    }

    /** La sugerencia dice número, nombre y RFC para distinguir a dos con el mismo nombre. */
    @Test
    public void laEtiquetaDiceNumeroNombreYRfc() {
        assertEquals(BusquedaTrabajador.etiqueta(trabajador("12", "JUAN", "PÉREZ", "LÓPEZ", "PELJ800101AB1")),
                "12 — PÉREZ LÓPEZ JUAN — PELJ800101AB1");
        assertEquals(BusquedaTrabajador.etiqueta(trabajador("7", "ANA", "RUIZ", null, "")), "7 — RUIZ ANA");
        assertEquals(BusquedaTrabajador.etiqueta(null), "");
    }

    /** Escribir el número exacto lo pone primero, como antes con el campo «No. empleado». */
    @Test
    public void elNumeroExactoVaPrimero() {
        List<RnGcTrabajadoresTbl> encontrados = new ArrayList<>(Arrays.asList(
                trabajador("112", "B", "B", "B", ""), trabajador("12", "A", "A", "A", ""), trabajador("120", "C", "C", "C", "")));

        List<RnGcTrabajadoresTbl> ordenados = BusquedaTrabajador.ordenar(encontrados, " 12 ");

        assertEquals(ordenados.get(0).getNoTrabajador(), "12");
        assertEquals(ordenados.size(), 3);
    }

    private static RnGcTrabajadoresTbl trabajador(String numero, String nombre, String paterno, String materno, String rfc) {
        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setNoTrabajador(numero);
        t.setNombre(nombre);
        t.setApPaterno(paterno);
        t.setApMaterno(materno);
        t.setRfc(rfc);
        return t;
    }
}
