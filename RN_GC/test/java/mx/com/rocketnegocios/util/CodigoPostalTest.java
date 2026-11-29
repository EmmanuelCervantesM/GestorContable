package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/** El código postal se guarda como número: al escribirlo y validarlo se conservan los ceros a la izquierda. */
public class CodigoPostalTest {

    // S8: el CFDI lleva siempre 5 dígitos (c_CodigoPostal), también con cero inicial.
    @Test
    public void s8SeFormateaACincoDigitos() {
        assertEquals(CodigoPostal.formatear(6060), "06060");
        assertEquals(CodigoPostal.formatear(1000), "01000");
        assertEquals(CodigoPostal.formatear(90110), "90110");
    }

    // S9: el registro acepta los CP de la CDMX (01000 a 16999) y rechaza los que no tienen 5 dígitos.
    @Test
    public void s9SeValidaElRangoDelSat() {
        assertTrue(CodigoPostal.esValido(6060));
        assertTrue(CodigoPostal.esValido(1000));
        assertTrue(CodigoPostal.esValido(99999));
        assertFalse(CodigoPostal.esValido(0));
        assertFalse(CodigoPostal.esValido(999));
        assertFalse(CodigoPostal.esValido(100000));
    }

    // S10: la opción de la lista de lugares de expedición empieza con los 5 dígitos que las pantallas cortan con substring(0,5).
    @Test
    public void s10LaOpcionEmpiezaConCincoDigitos() {
        assertEquals(CodigoPostal.opcion(6060, "Matriz"), "06060 - Matriz");
        assertEquals(CodigoPostal.opcion(6060, null).substring(0, 5), "06060");
        assertEquals(CodigoPostal.opcion(90110, "Sucursal"), "90110 - Sucursal");
    }
}
