package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

import org.testng.annotations.Test;

/**
 * Un trabajador con recibos de nómina no se elimina: con recibos timbrados se avisa que ya tiene
 * timbres; con recibos sin timbrar, que está en una nómina. La base tampoco lo permite (llave
 * foránea de rn_gc_nom_solicitud_trabajador_tbl).
 */
public class BorradoTrabajadorTest {

    @Test
    public void sinRecibosSePuedeEliminar() {
        assertNull(BorradoTrabajador.motivoParaNoBorrar("ANA LOPEZ", 0, 0));
    }

    @Test
    public void conRecibosTimbradosAvisaQueYaTieneTimbres() {
        assertEquals(BorradoTrabajador.motivoParaNoBorrar("ANA LOPEZ", 3, 1),
                "No se puede eliminar a ANA LOPEZ: ya tiene 3 recibos de nómina timbrados.");
        assertEquals(BorradoTrabajador.motivoParaNoBorrar("ANA LOPEZ", 1, 0),
                "No se puede eliminar a ANA LOPEZ: ya tiene 1 recibo de nómina timbrado.");
    }

    @Test
    public void conRecibosSinTimbrarAvisaQueEstaEnUnaNomina() {
        assertEquals(BorradoTrabajador.motivoParaNoBorrar("ANA LOPEZ", 0, 2),
                "No se puede eliminar a ANA LOPEZ: está en 2 recibos de nómina sin timbrar.");
        assertEquals(BorradoTrabajador.motivoParaNoBorrar("ANA LOPEZ", 0, 1),
                "No se puede eliminar a ANA LOPEZ: está en 1 recibo de nómina sin timbrar.");
    }
}
