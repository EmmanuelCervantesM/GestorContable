package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertEquals;

import org.testng.annotations.Test;

/** Al duplicar una nómina se confirma con su nombre y cuántos trabajadores se copiaron. */
public class DuplicarNominaMensajeTest {

    @Test
    public void conVariosTrabajadores() {
        assertEquals(RnGcNomNominasTblController.mensajeDuplicada("Quincena 2 diciembre", 12),
                "Nómina «Quincena 2 diciembre» duplicada con 12 trabajadores.");
    }

    @Test
    public void conUnTrabajador() {
        assertEquals(RnGcNomNominasTblController.mensajeDuplicada("Finiquito", 1),
                "Nómina «Finiquito» duplicada con 1 trabajador.");
    }
}
