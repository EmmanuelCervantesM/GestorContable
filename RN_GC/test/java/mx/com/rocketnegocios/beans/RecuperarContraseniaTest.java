package mx.com.rocketnegocios.beans;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.util.Date;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.testng.annotations.Test;

/**
 * Lógica pura de la recuperación de contraseña: código, vigencia, validación de
 * la contraseña nueva y correo de destino.
 */
public class RecuperarContraseniaTest {

    @Test
    public void codigoGeneradoTieneSeisDigitos() {
        for (int i = 0; i < 200; i++) {
            String codigo = RecuperarContraseniaController.generarCodigo();
            assertNotNull(codigo);
            assertTrue(codigo.matches("\\d{6}"), "Código no válido: " + codigo);
        }
    }

    @Test
    public void codigoVigenteSoloAceptaElCorrectoYNoExpirado() {
        Date ahora = new Date();
        Date futuro = new Date(ahora.getTime() + 60000);
        Date pasado = new Date(ahora.getTime() - 60000);

        assertTrue(RecuperarContraseniaController.codigoVigente("123456", "123456", futuro, ahora));
        assertTrue(RecuperarContraseniaController.codigoVigente(" 123456 ", "123456", futuro, ahora));

        assertFalse(RecuperarContraseniaController.codigoVigente("000000", "123456", futuro, ahora));
        assertFalse(RecuperarContraseniaController.codigoVigente(null, "123456", futuro, ahora));
        assertFalse(RecuperarContraseniaController.codigoVigente("123456", null, futuro, ahora));
        assertFalse(RecuperarContraseniaController.codigoVigente("123456", "123456", null, ahora));
        assertFalse(RecuperarContraseniaController.codigoVigente("123456", "123456", pasado, ahora));
    }

    @Test
    public void contraseniaNuevaSeValida() {
        assertNull(RecuperarContraseniaController.errorContrasenia("Ocho1234", "Ocho1234"));
        assertNotNull(RecuperarContraseniaController.errorContrasenia("Corta1", "Corta1"));
        assertNotNull(RecuperarContraseniaController.errorContrasenia(null, null));
        assertNotNull(RecuperarContraseniaController.errorContrasenia("", ""));
        assertNotNull(RecuperarContraseniaController.errorContrasenia("Ocho1234", "Ocho12345"));
    }

    @Test
    public void correoDestinoPrefiereEmailYUsaClaveSiEsCorreo() {
        RnGcUsuariosTbl usuario = new RnGcUsuariosTbl();
        usuario.setEmail("persona@dominio.com");
        usuario.setUsuarioClave("clave");
        assertEquals(RecuperarContraseniaController.correoDestino(usuario), "persona@dominio.com");

        usuario.setEmail(null);
        usuario.setUsuarioClave("usuario@dominio.com");
        assertEquals(RecuperarContraseniaController.correoDestino(usuario), "usuario@dominio.com");

        usuario.setUsuarioClave("sin-arroba");
        assertNull(RecuperarContraseniaController.correoDestino(usuario));

        assertNull(RecuperarContraseniaController.correoDestino(null));
    }
}
