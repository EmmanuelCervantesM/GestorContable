package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/** N6: validaciones del formulario VBA del .xlsm del cliente que faltaban en la carga masiva. */
public class AltaTrabajadorTest {

    @Test
    public void codigoPostalDeCincoDigitos() {
        assertTrue(AltaTrabajador.codigoPostalValido("06600"));
        assertFalse(AltaTrabajador.codigoPostalValido("6600"));
        assertFalse(AltaTrabajador.codigoPostalValido("066001"));
        assertFalse(AltaTrabajador.codigoPostalValido("06A00"));
        assertFalse(AltaTrabajador.codigoPostalValido(null));
    }

    @Test
    public void codigoPostalNumericoRecuperaElCeroInicial() {
        org.testng.Assert.assertEquals(AltaTrabajador.completarCodigoPostal("6600"), "06600");
        org.testng.Assert.assertEquals(AltaTrabajador.completarCodigoPostal("44100"), "44100");
        org.testng.Assert.assertEquals(AltaTrabajador.completarCodigoPostal("abc"), "abc");
        org.testng.Assert.assertEquals(AltaTrabajador.completarCodigoPostal(""), "");
    }

    @Test
    public void importeConDosDecimalesComoMaximo() {
        assertTrue(AltaTrabajador.importeValido("1500"));
        assertTrue(AltaTrabajador.importeValido("1500.5"));
        assertTrue(AltaTrabajador.importeValido("1500.50"));
        assertFalse(AltaTrabajador.importeValido("1500.505"));
        assertFalse(AltaTrabajador.importeValido("1,500.00"));
        assertFalse(AltaTrabajador.importeValido("-10"));
        assertFalse(AltaTrabajador.importeValido("abc"));
        assertFalse(AltaTrabajador.importeValido(""));
    }

    @Test
    public void correoConFormatoValido() {
        assertTrue(AltaTrabajador.correoValido("juan.perez@empresa.com.mx"));
        assertTrue(AltaTrabajador.correoValido("ana_1+nomina@correo.mx"));
        assertFalse(AltaTrabajador.correoValido("juan.perez"));
        assertFalse(AltaTrabajador.correoValido("juan@empresa"));
        assertFalse(AltaTrabajador.correoValido("juan @empresa.com"));
        assertFalse(AltaTrabajador.correoValido(null));
    }
}
