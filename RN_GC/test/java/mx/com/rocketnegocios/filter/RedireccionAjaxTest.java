package mx.com.rocketnegocios.filter;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/**
 * Sin sesión, una petición AJAX de PrimeFaces no sigue un 302: recibe el HTML del inicio de sesión,
 * no lo puede leer y el botón no hace nada. A esas peticiones se les responde la redirección en el
 * formato parcial de JSF.
 */
public class RedireccionAjaxTest {

    @Test
    public void reconoceLaPeticionAjaxDeJsf() {
        assertTrue(AuthorizationFilter.esAjaxJsf("partial/ajax"));
        assertFalse(AuthorizationFilter.esAjaxJsf(null));
        assertFalse(AuthorizationFilter.esAjaxJsf("partial/process"));
    }

    @Test
    public void respondeLaRedireccionComoRespuestaParcial() {
        assertEquals(AuthorizationFilter.redireccionParcial("/RN_GC/faces/login.xhtml"),
                "<?xml version='1.0' encoding='UTF-8'?>\n"
                + "<partial-response><redirect url=\"/RN_GC/faces/login.xhtml\"></redirect></partial-response>");
    }
}
