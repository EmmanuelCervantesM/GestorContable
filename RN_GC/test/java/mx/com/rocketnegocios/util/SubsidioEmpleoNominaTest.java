package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomDeduccionesTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipootropagoTbl;
import org.testng.annotations.Test;

/**
 * Subsidio para el empleo según el SAT: OtroPago 002 con Importe 0, el causado en SubsidioCausado
 * y el subsidio aplicado contra el ISR (Decreto DOF 31/12/2025; guía de llenado de nómina, página 76).
 */
public class SubsidioEmpleoNominaTest {

    private static RnGcNomSolicitudesLineasTbl deduccion(String clave, String importe) {
        RnGcNomDeduccionesTbl d = new RnGcNomDeduccionesTbl();
        d.setCveTipoDeduccion(clave);
        RnGcNomSolicitudesLineasTbl l = new RnGcNomSolicitudesLineasTbl();
        l.setDeduccionId(d);
        l.setTipoConcepto("Deduccion " + clave);
        l.setTotalGravado(new BigDecimal(importe));
        l.setTotalExento(BigDecimal.ZERO);
        return l;
    }

    private static RnGcNomSolicitudesLineasTbl otroPago(String clave, String importe) {
        RnGcNomTipootropagoTbl t = new RnGcNomTipootropagoTbl();
        t.setCveTipoOtroPago(clave);
        RnGcNomSolicitudesLineasTbl l = new RnGcNomSolicitudesLineasTbl();
        l.setTipoOtroPagoId(t);
        l.setTotalGravado(new BigDecimal(importe));
        l.setTotalExento(BigDecimal.ZERO);
        return l;
    }

    @Test
    public void elOtroPago002VaEnCeroYLosDemasConSuImporte() {
        RnGcNomSolicitudesLineasTbl subsidio = otroPago("002", "267.82");
        RnGcNomSolicitudesLineasTbl viaticos = otroPago("003", "100.00");
        List<RnGcNomSolicitudesLineasTbl> otros = Arrays.asList(subsidio, viaticos);

        assertEquals(SubsidioEmpleoNomina.importeOtroPago(subsidio), new BigDecimal("0.00"));
        assertEquals(SubsidioEmpleoNomina.importeOtroPago(viaticos), new BigDecimal("100.00"));
        assertEquals(SubsidioEmpleoNomina.subsidioCausado(otros), new BigDecimal("267.82"));
        assertEquals(SubsidioEmpleoNomina.totalOtrosPagos(otros), new BigDecimal("100.00"));
    }

    @Test
    public void reciboRealDelClienteConservaElTotal() {
        // docs/assets/CFDI TIPO SUELDOS Y SALARIOS.xml: ISR 321.13 y subsidio 267.82, Total 3578.44.
        RnGcNomSolicitudesLineasTbl imss = deduccion("001", "64.87");
        RnGcNomSolicitudesLineasTbl isr = deduccion("002", "321.13");
        List<RnGcNomSolicitudesLineasTbl> deducciones = Arrays.asList(imss, isr,
                deduccion("004", "1000.00"), deduccion("003", "58.38"));
        List<RnGcNomSolicitudesLineasTbl> otros = Arrays.asList(otroPago("002", "267.82"));

        List<RnGcNomSolicitudesLineasTbl> ajustadas =
                SubsidioEmpleoNomina.deducciones(deducciones, SubsidioEmpleoNomina.subsidioCausado(otros));

        assertEquals(ajustadas.size(), 4);
        assertEquals(ajustadas.get(1).getTotalGravado(), new BigDecimal("53.31"));
        assertSame(ajustadas.get(0), imss, "las deducciones que no son ISR no se copian");
        assertEquals(isr.getTotalGravado(), new BigDecimal("321.13"), "la línea guardada no se toca");
        assertEquals(SubsidioEmpleoNomina.totalDeducciones(ajustadas), new BigDecimal("1176.56"));

        BigDecimal total = new BigDecimal("4755.00").add(SubsidioEmpleoNomina.totalOtrosPagos(otros))
                .subtract(SubsidioEmpleoNomina.totalDeducciones(ajustadas));
        assertEquals(total, new BigDecimal("3578.44"));
    }

    @Test
    public void conSubsidioMayorQueElIsrLaDeduccionDesaparece() {
        // NOM96: una deducción con Importe 0 no puede ir; lo que sobra del subsidio no se entrega.
        List<RnGcNomSolicitudesLineasTbl> ajustadas = SubsidioEmpleoNomina.deducciones(
                Arrays.asList(deduccion("002", "100.00"), deduccion("001", "50.00")), new BigDecimal("267.82"));

        assertEquals(ajustadas.size(), 1);
        assertEquals(ajustadas.get(0).getDeduccionId().getCveTipoDeduccion(), "001");
        assertEquals(SubsidioEmpleoNomina.totalDeducciones(ajustadas), new BigDecimal("50.00"));
    }

    @Test
    public void elSubsidioSeAplicaEnOrdenSiHayVariasLineasDeIsr() {
        List<RnGcNomSolicitudesLineasTbl> ajustadas = SubsidioEmpleoNomina.deducciones(
                Arrays.asList(deduccion("002", "100.00"), deduccion("002", "300.00")), new BigDecimal("150.00"));

        assertEquals(ajustadas.size(), 1);
        assertEquals(ajustadas.get(0).getTotalGravado(), new BigDecimal("250.00"));
    }

    @Test
    public void sinSubsidioLasDeduccionesQuedanIguales() {
        List<RnGcNomSolicitudesLineasTbl> deducciones = Arrays.asList(deduccion("002", "321.13"));
        List<RnGcNomSolicitudesLineasTbl> ajustadas = SubsidioEmpleoNomina.deducciones(deducciones, BigDecimal.ZERO);

        assertSame(ajustadas.get(0), deducciones.get(0));
        assertTrue(SubsidioEmpleoNomina.subsidioCausado(null).signum() == 0);
        assertEquals(SubsidioEmpleoNomina.totalOtrosPagos(null), new BigDecimal("0.00"));
    }
}
