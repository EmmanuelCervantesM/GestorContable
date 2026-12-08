package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import org.testng.annotations.Test;

/** «Facturar» y «Vista Previa» avisan, sin cerrar el diálogo, cuando no hay recibos marcados. */
public class RecibosMarcadosTest {

    @Test
    public void sinMarcarNoSigue() {
        assertFalse(RnGcNomSolicitudTrabajadorTblController.hayRecibosMarcados(null));
        assertFalse(RnGcNomSolicitudTrabajadorTblController.hayRecibosMarcados(new ArrayList<>()));
    }

    @Test
    public void conUnoMarcadoSigue() {
        assertTrue(RnGcNomSolicitudTrabajadorTblController.hayRecibosMarcados(
                Collections.singletonList(new RnGcNomSolicitudTrabajadorTbl())));
    }

    @Test
    public void aviso() {
        assertEquals(RnGcNomSolicitudTrabajadorTblController.SIN_RECIBOS_MARCADOS,
                "Marque al menos un recibo de la lista.");
    }
}
