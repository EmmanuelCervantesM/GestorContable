package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;

/**
 * Totales que se guardan en el recibo (lista de recibos, vista previa y cancelación), calculados
 * igual que el XML: SubTotal = TotalPercepciones + TotalOtrosPagos y Total = SubTotal − Descuento
 * (Anexo 20 y guía de llenado de nómina). El subsidio para el empleo va en 0 y se resta del ISR,
 * como en {@link SubsidioEmpleoNomina}. Las incapacidades no son un pago y no suman.
 */
public final class TotalesReciboNomina {

    private TotalesReciboNomina() {
    }

    /**
     * Pone en el recibo: totalPercepciones = SubTotal del CFDI, totalDeducciones = Descuento e
     * importeNeto = Total.
     */
    public static void aplicar(RnGcNomSolicitudTrabajadorTbl recibo, List<RnGcNomSolicitudesLineasTbl> percepciones,
            List<RnGcNomSolicitudesLineasTbl> deducciones, List<RnGcNomSolicitudesLineasTbl> otrosPagos) {
        BigDecimal subTotal = SeparacionIndemnizacionNomina.totalPercepciones(percepciones)
                .add(SubsidioEmpleoNomina.totalOtrosPagos(otrosPagos));
        BigDecimal descuento = SubsidioEmpleoNomina.totalDeducciones(
                SubsidioEmpleoNomina.deducciones(deducciones, SubsidioEmpleoNomina.subsidioCausado(otrosPagos)));
        recibo.setTotalPercepciones(subTotal);
        recibo.setTotalDeducciones(descuento);
        recibo.setImporteNeto(subTotal.subtract(descuento));
    }
}
