package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;

import java.math.BigDecimal;
import mx.com.rocketnegocios.entities.RnGcNomPercepcionesTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipootropagoTbl;
import org.testng.annotations.Test;

/**
 * Al duplicar una nómina, cada línea del recibo se copia completa: sin tipoRegistro el XML deja
 * Percepciones vacío (el XSD lo rechaza) y sin tipoOtroPagoId se pierde el subsidio.
 */
public class LineaReciboNominaTest {

    @Test
    public void laCopiaLlevaTipoDeRegistroYOtroPago() {
        RnGcNomSolicitudesLineasTbl otroPago = new RnGcNomSolicitudesLineasTbl();
        otroPago.setTipoRegistro("OTROS PAGOS");
        RnGcNomTipootropagoTbl subsidio = new RnGcNomTipootropagoTbl(2);
        otroPago.setTipoOtroPagoId(subsidio);
        otroPago.setTotalGravado(new BigDecimal("195.06"));

        RnGcNomSolicitudesLineasTbl copia = LineaReciboNomina.copiar(otroPago, 99, 7);

        assertEquals(copia.getTipoRegistro(), "OTROS PAGOS");
        assertSame(copia.getTipoOtroPagoId(), subsidio);
        assertEquals(copia.getTotalGravado(), new BigDecimal("195.06"));
        assertEquals(copia.getSolicitudTrabajadorId(), 99);
        assertEquals(copia.getCreadoPor(), 7);
        assertNull(copia.getId());
    }

    @Test
    public void laCopiaDeUnaPercepcionConservaSusImportes() {
        RnGcNomSolicitudesLineasTbl perc = new RnGcNomSolicitudesLineasTbl();
        perc.setTipoRegistro("PERCEPCION");
        RnGcNomPercepcionesTbl sueldo = new RnGcNomPercepcionesTbl();
        perc.setPercepcionId(sueldo);
        perc.setTipoClave("001");
        perc.setTipoConcepto("Sueldo");
        perc.setTotalGravado(new BigDecimal("3733.95"));
        perc.setTotalExento(BigDecimal.ZERO);

        RnGcNomSolicitudesLineasTbl copia = LineaReciboNomina.copiar(perc, 10, 88);

        assertEquals(copia.getTipoRegistro(), "PERCEPCION");
        assertSame(copia.getPercepcionId(), sueldo);
        assertEquals(copia.getTipoClave(), "001");
        assertEquals(copia.getTipoConcepto(), "Sueldo");
        assertEquals(copia.getTotalGravado(), new BigDecimal("3733.95"));
        assertEquals(copia.getTotalExento(), BigDecimal.ZERO);
    }

    /** El registro patronal (columna rfc de la solicitud) va al XML como RegistroPatronal; sin él, el XSD lo rechaza. */
    @Test
    public void laSolicitudDuplicadaConservaElRegistroPatronal() {
        RnGcNomSolicitudesTbl original = new RnGcNomSolicitudesTbl();
        original.setRfc("F1318728103");
        original.setRegistroPatronal("F1318728103");
        RnGcNomSolicitudesTbl nueva = new RnGcNomSolicitudesTbl();

        LineaReciboNomina.copiarRegistroPatronal(original, nueva);

        assertEquals(nueva.getRfc(), "F1318728103");
        assertEquals(nueva.getRegistroPatronal(), "F1318728103");
    }
}
