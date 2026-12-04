package mx.com.rocketnegocios.web.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import javax.faces.FacesException;
import javax.faces.application.ViewExpiredException;
import org.testng.annotations.Test;

/**
 * Con la sesión vencida, cualquier botón (normal o AJAX) debe llevar al inicio de sesión en lugar
 * de la página 500 de GlassFish o de no hacer nada.
 */
public class SesionVencidaTest {

    @Test
    public void reconoceLaVistaVencidaAunqueVengaEnvuelta() {
        ViewExpiredException vencida = new ViewExpiredException("/serv/x.xhtml");
        assertTrue(SesionVencidaExceptionHandler.esSesionVencida(vencida));
        assertTrue(SesionVencidaExceptionHandler.esSesionVencida(new FacesException(vencida)));
    }

    @Test
    public void otrosErroresSiguenSuCurso() {
        assertFalse(SesionVencidaExceptionHandler.esSesionVencida(new FacesException(new IllegalStateException("x"))));
        assertFalse(SesionVencidaExceptionHandler.esSesionVencida(null));
    }
}
