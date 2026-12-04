package mx.com.rocketnegocios.beans;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import javax.transaction.Status;
import javax.transaction.Synchronization;
import org.testng.annotations.Test;

/**
 * Una carga solo cuenta como guardada si su transacción se confirmó. GlassFish revierte en
 * silencio la transacción que excede el timeout, e importar regresa sin excepción.
 */
public class ListaNegraServiceConfirmacionTest {

    @Test
    public void transaccionConfirmadaMarcaLaCargaComoGuardada() {
        ListaNegraService.Resumen r = new ListaNegraService.Resumen();
        Synchronization s = ListaNegraService.vigilar(r);
        s.beforeCompletion();
        s.afterCompletion(Status.STATUS_COMMITTED);
        assertTrue(r.isConfirmada());
    }

    @Test
    public void transaccionRevertidaPorTimeoutNoCuentaComoGuardada() {
        ListaNegraService.Resumen r = new ListaNegraService.Resumen();
        ListaNegraService.vigilar(r).afterCompletion(Status.STATUS_ROLLEDBACK);
        assertFalse(r.isConfirmada());
    }

    @Test
    public void sinResultadoDeLaTransaccionNoCuentaComoGuardada() {
        assertFalse(new ListaNegraService.Resumen().isConfirmada());
    }
}
