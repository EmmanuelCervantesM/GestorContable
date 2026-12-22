package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;

/**
 * Subsidio para el empleo como lo pide el SAT.
 *
 * <p>Desde el Decreto del 1/05/2024 (reformado el 31/12/2025) el subsidio se aplica contra el ISR del
 * trabajador y no se entrega en efectivo. En el CFDI va el OtroPago 002 con Importe 0, el subsidio
 * causado en SubsidioAlEmpleo/SubsidioCausado, y la deducción 002 (ISR) ya con el subsidio restado.
 * La plantilla del cliente trae el ISR sin restar y el subsidio como un pago, así que el neto no cambia
 * mientras el subsidio no pase del ISR. Si pasa, la deducción se quita (NOM96: no puede ir en 0) y lo
 * que sobra no se paga.</p>
 *
 * <p>Las líneas guardadas no se modifican: la deducción de ISR ajustada es una copia.</p>
 */
public final class SubsidioEmpleoNomina {

    /** c_TipoOtroPago 002: subsidio para el empleo. */
    public static final String OTRO_PAGO_SUBSIDIO = "002";
    /** c_TipoDeduccion 002: ISR. */
    public static final String DEDUCCION_ISR = "002";

    private SubsidioEmpleoNomina() {
    }

    /** Si la línea es el OtroPago 002 (subsidio para el empleo). */
    public static boolean esSubsidio(RnGcNomSolicitudesLineasTbl otroPago) {
        return otroPago != null && otroPago.getTipoOtroPagoId() != null
                && OTRO_PAGO_SUBSIDIO.equals(otroPago.getTipoOtroPagoId().getCveTipoOtroPago());
    }

    private static boolean esIsr(RnGcNomSolicitudesLineasTbl deduccion) {
        return deduccion != null && deduccion.getDeduccionId() != null
                && DEDUCCION_ISR.equals(deduccion.getDeduccionId().getCveTipoDeduccion());
    }

    private static BigDecimal importe(RnGcNomSolicitudesLineasTbl linea) {
        return linea.getTotalGravado() == null ? BigDecimal.ZERO : linea.getTotalGravado();
    }

    private static BigDecimal dos(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Subsidio causado: lo que la plantilla trae en los OtroPago 002. */
    public static BigDecimal subsidioCausado(List<RnGcNomSolicitudesLineasTbl> otrosPagos) {
        BigDecimal total = BigDecimal.ZERO;
        if (otrosPagos != null) {
            for (RnGcNomSolicitudesLineasTbl o : otrosPagos) {
                if (esSubsidio(o)) {
                    total = total.add(importe(o));
                }
            }
        }
        return dos(total);
    }

    /** Importe que va en el XML: 0 para el subsidio y el de la plantilla para los demás. */
    public static BigDecimal importeOtroPago(RnGcNomSolicitudesLineasTbl otroPago) {
        return esSubsidio(otroPago) ? dos(BigDecimal.ZERO) : dos(importe(otroPago));
    }

    /**
     * NOM105: con TipoRegimen 02 el recibo debe llevar el OtroPago 002, salvo que traiga un 007 o un 008. Si
     * la plantilla no lo trae, regresa una copia de la lista con un 002 en cero al final (Importe 0 y
     * SubsidioCausado 0), como los recibos reales de sueldos del cliente. La línea agregada no se guarda.
     * Con otro régimen, o sin el catálogo del 002, regresa la lista tal cual (NOM106 la revisa aparte).
     */
    public static List<RnGcNomSolicitudesLineasTbl> conSubsidioObligatorio(List<RnGcNomSolicitudesLineasTbl> otrosPagos,
            String tipoRegimen, mx.com.rocketnegocios.entities.RnGcNomTipootropagoTbl tipo002) {
        List<RnGcNomSolicitudesLineasTbl> lista = otrosPagos == null ? new ArrayList<RnGcNomSolicitudesLineasTbl>() : otrosPagos;
        if (!"02".equals(tipoRegimen) || tipo002 == null) {
            return lista;
        }
        for (RnGcNomSolicitudesLineasTbl o : lista) {
            String clave = o.getTipoOtroPagoId() == null ? null : o.getTipoOtroPagoId().getCveTipoOtroPago();
            if (OTRO_PAGO_SUBSIDIO.equals(clave) || "007".equals(clave) || "008".equals(clave)) {
                return lista;
            }
        }
        RnGcNomSolicitudesLineasTbl subsidio = new RnGcNomSolicitudesLineasTbl();
        subsidio.setTipoOtroPagoId(tipo002);
        subsidio.setTotalGravado(dos(BigDecimal.ZERO));
        subsidio.setTotalExento(dos(BigDecimal.ZERO));
        List<RnGcNomSolicitudesLineasTbl> resultado = new ArrayList<>(lista);
        resultado.add(subsidio);
        return resultado;
    }

    /** TotalOtrosPagos (NOM40): la suma de los Importe que van en el XML. */
    public static BigDecimal totalOtrosPagos(List<RnGcNomSolicitudesLineasTbl> otrosPagos) {
        BigDecimal total = BigDecimal.ZERO;
        if (otrosPagos != null) {
            for (RnGcNomSolicitudesLineasTbl o : otrosPagos) {
                total = total.add(importeOtroPago(o));
            }
        }
        return dos(total);
    }

    /**
     * Deducciones con el subsidio aplicado contra el ISR, en orden. Las de ISR que quedan en 0 se quitan;
     * las demás se regresan tal cual.
     */
    public static List<RnGcNomSolicitudesLineasTbl> deducciones(List<RnGcNomSolicitudesLineasTbl> deducciones,
            BigDecimal subsidio) {
        List<RnGcNomSolicitudesLineasTbl> resultado = new ArrayList<>();
        if (deducciones == null) {
            return resultado;
        }
        BigDecimal porAplicar = subsidio == null ? BigDecimal.ZERO : subsidio;
        for (RnGcNomSolicitudesLineasTbl d : deducciones) {
            if (!esIsr(d) || porAplicar.signum() <= 0) {
                resultado.add(d);
                continue;
            }
            BigDecimal isr = importe(d);
            BigDecimal aplicado = isr.min(porAplicar);
            porAplicar = porAplicar.subtract(aplicado);
            BigDecimal restante = dos(isr.subtract(aplicado));
            if (restante.signum() > 0) {
                resultado.add(copia(d, restante));
            }
        }
        return resultado;
    }

    /**
     * Renglón del recibo con los otros pagos (van en el total) y el subsidio que se restó del ISR, solo
     * informativo: en el XML su importe es 0. Lo que está en cero no se imprime.
     *
     * @return el texto, o {@code null} si no hay nada que decir
     */
    public static String textoRecibo(List<RnGcNomSolicitudesLineasTbl> otrosPagos, List<RnGcNomSolicitudesLineasTbl> deducciones) {
        List<String> partes = new ArrayList<>();
        java.text.DecimalFormat pesos = new java.text.DecimalFormat("$#,##0.00", java.text.DecimalFormatSymbols.getInstance(java.util.Locale.US));
        if (otrosPagos != null) {
            for (RnGcNomSolicitudesLineasTbl o : otrosPagos) {
                if (!esSubsidio(o) && importe(o).signum() != 0) {
                    String concepto = o.getTipoConcepto() != null && !o.getTipoConcepto().trim().isEmpty() ? o.getTipoConcepto().trim()
                            : o.getTipoOtroPagoId() == null ? "" : o.getTipoOtroPagoId().getDescripcion();
                    partes.add((o.getTipoOtroPagoId() == null ? "" : o.getTipoOtroPagoId().getCveTipoOtroPago() + " ")
                            + concepto + ": " + pesos.format(dos(importe(o))));
                }
            }
        }
        String texto = partes.isEmpty() ? "" : "Otros pagos (incluidos en el total): " + String.join("; ", partes) + ".";
        BigDecimal aplicado = totalDeducciones(deducciones)
                .subtract(totalDeducciones(deducciones(deducciones, subsidioCausado(otrosPagos))));
        if (aplicado.signum() > 0) {
            texto += (texto.isEmpty() ? "" : "\n") + "Subsidio para el empleo aplicado al ISR: " + pesos.format(aplicado)
                    + " (informativo, ya restado del ISR).";
        }
        return texto.isEmpty() ? null : texto;
    }

    /** TotalDeducciones: la suma de las deducciones que van en el XML. */
    public static BigDecimal totalDeducciones(List<RnGcNomSolicitudesLineasTbl> deducciones) {
        BigDecimal total = BigDecimal.ZERO;
        if (deducciones != null) {
            for (RnGcNomSolicitudesLineasTbl d : deducciones) {
                total = total.add(importe(d));
            }
        }
        return dos(total);
    }

    private static RnGcNomSolicitudesLineasTbl copia(RnGcNomSolicitudesLineasTbl d, BigDecimal importe) {
        RnGcNomSolicitudesLineasTbl c = new RnGcNomSolicitudesLineasTbl(d.getId());
        c.setTipoRegistro(d.getTipoRegistro());
        c.setCreadoPor(d.getCreadoPor());
        c.setFechaCreacion(d.getFechaCreacion());
        c.setUltimaActualizacionPor(d.getUltimaActualizacionPor());
        c.setUltimaFechaActualizacion(d.getUltimaFechaActualizacion());
        c.setSolicitudTrabajadorId(d.getSolicitudTrabajadorId());
        c.setTotalGravado(importe);
        c.setTotalExento(d.getTotalExento());
        c.setTipoClave(d.getTipoClave());
        c.setTipoConcepto(d.getTipoConcepto());
        c.setPercepcionId(d.getPercepcionId());
        c.setDeduccionId(d.getDeduccionId());
        c.setTipoIncapacidadId(d.getTipoIncapacidadId());
        c.setTipoOtroPagoId(d.getTipoOtroPagoId());
        c.setDiasIncapacidad(d.getDiasIncapacidad());
        c.setDiasHorasExtra(d.getDiasHorasExtra());
        c.setHorasExtra(d.getHorasExtra());
        c.setTipoHorasId(d.getTipoHorasId());
        return c;
    }
}
