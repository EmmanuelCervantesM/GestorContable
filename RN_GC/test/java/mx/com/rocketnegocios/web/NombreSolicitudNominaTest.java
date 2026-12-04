package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.testng.annotations.Test;

/**
 * La solicitud de una nómina se llama como su periodo, con sus propias fechas. Al duplicar ya no
 * se agrega « - Copia» al nombre de la original: la copia de una copia pasaba de 45 caracteres
 * (rn_gc_nom_solicitudes_tbl.nombreSolicitud) y la duplicación fallaba.
 */
public class NombreSolicitudNominaTest {

    private static Date fecha(String ddMMyyyy) throws ParseException {
        return new SimpleDateFormat("dd/MM/yyyy").parse(ddMMyyyy);
    }

    @Test
    public void llevaLasFechasDelPeriodo() throws ParseException {
        assertEquals(RnGcNomNominasTblController.nombrePeriodo(fecha("16/11/2026"), fecha("30/11/2026")),
                "Periodo 16/11/2026 - 30/11/2026");
    }

    @Test
    public void cabeEnLaColumnaDeLaSolicitud() throws ParseException {
        assertTrue(RnGcNomNominasTblController.nombrePeriodo(fecha("01/12/2026"), fecha("31/12/2026")).length() <= 45);
    }
}
