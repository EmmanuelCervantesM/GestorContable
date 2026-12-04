package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;

import mx.com.rocketnegocios.util.TrippleDes;
import org.testng.annotations.Test;

/**
 * Editar un usuario ya no vuelve a cifrar la contraseña guardada (antes quedaba cifrada dos veces y
 * el usuario no podía entrar). El campo de la edición viene vacío: vacío deja la contraseña como
 * estaba; si se escribe una, se cifra una sola vez, igual que al crear el usuario.
 */
public class ContraseniaAlEditarTest {

    @Test
    public void vaciaDejaLaGuardadaSinTocar() throws Exception {
        String guardada = new TrippleDes().encrypt("A123456a");
        assertEquals(RnGcUsuariosTblController.contraseniaAlEditar(guardada, ""), guardada);
        assertEquals(RnGcUsuariosTblController.contraseniaAlEditar(guardada, null), guardada);
    }

    @Test
    public void nuevaSeCifraUnaSolaVezYSirveParaEntrar() throws Exception {
        String guardada = new TrippleDes().encrypt("A123456a");
        String resultado = RnGcUsuariosTblController.contraseniaAlEditar(guardada, "Nueva12345");
        // El inicio de sesión cifra lo que se escribe y lo compara con lo guardado.
        assertEquals(resultado, new TrippleDes().encrypt("Nueva12345"));
        assertEquals(new TrippleDes().decrypt(resultado), "Nueva12345");
    }

    @Test
    public void nuevaDeMenosDeOchoSeRechaza() {
        assertNotNull(RnGcUsuariosTblController.errorContraseniaNueva("Corta1"));
        assertNull(RnGcUsuariosTblController.errorContraseniaNueva("Ocho1234"));
        assertNull(RnGcUsuariosTblController.errorContraseniaNueva(""));
        assertNull(RnGcUsuariosTblController.errorContraseniaNueva(null));
    }
}
