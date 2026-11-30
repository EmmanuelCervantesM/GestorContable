package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/**
 * R5: el estatus del CFDI sin timbre cabe en la columna {@code rn_gc_cfdis_tbl.estatus}
 * (varchar(20)); si no, el XML sellado enviado al PAC no se guarda.
 */
public class EstatusCfdiPendienteTest {

    @Test
    public void estatusSinRespuestaCabeEnLaColumna() {
        String estatus = RnGcNomSolicitudTrabajadorTblController.CFDI_SIN_RESPUESTA;
        assertTrue(estatus.length() <= 20, estatus + " tiene " + estatus.length() + " caracteres");
    }
}
