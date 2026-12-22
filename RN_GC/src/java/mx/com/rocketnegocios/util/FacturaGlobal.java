package mx.com.rocketnegocios.util;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;

/**
 * CFDI global: todo ingreso a público en general lleva el nodo InformacionGlobal (CFDI40130). Las reglas son las de la
 * guía de llenado del CFDI global y la matriz de errores del CFDI 4.0.
 */
public final class FacturaGlobal {

    public static final String CLAVE_PRODUCTO = "01010101";
    public static final String CLAVE_UNIDAD = "ACT";
    public static final String DESCRIPCION = "Venta";
    private static final String DIARIA = "01";
    private static final String BIMESTRAL = "05";
    /** Incorporación Fiscal, el único régimen que emite la global bimestral (CFDI40132). */
    private static final String REGIMEN_BIMESTRAL = "621";
    /** Años anteriores que admite el atributo Año (CFDI40136). */
    private static final int ANIOS_ANTERIORES = 5;

    private FacturaGlobal() {
    }

    public static boolean es(String tipoComprobante, String rfcReceptor) {
        return "I".equals(tipoComprobante) && RfcGenerico.esNacional(rfcReceptor);
    }

    public static boolean esBimestral(String periodicidad) {
        return BIMESTRAL.equals(periodicidad);
    }

    /** Clave de c_Meses: 01 a 12, o 13 (enero-febrero) a 18 (noviembre-diciembre) si es bimestral. */
    static String claveMeses(String periodicidad, int mes) {
        return String.format("%02d", esBimestral(periodicidad) ? 13 + (mes - 1) / 2 : mes);
    }

    /** Los meses 13 a 18 son solo de la bimestral, y los demás, del resto (CFDI40134 y CFDI40135). */
    public static boolean mesesCorresponden(String periodicidad, String meses) {
        return meses != null && meses.matches(esBimestral(periodicidad) ? "1[3-8]" : "0[1-9]|1[0-2]");
    }

    /** Propone una global diaria con el mes y el año de la factura; lo que ya se eligió no se cambia. */
    public static void proponer(RnGcCfdisTbl cfdi, LocalDate fecha) {
        if (vacio(cfdi.getPeriodicidadGlobal())) {
            cfdi.setPeriodicidadGlobal(DIARIA);
        }
        if (!mesesCorresponden(cfdi.getPeriodicidadGlobal(), cfdi.getMesesGlobal())) {
            cfdi.setMesesGlobal(claveMeses(cfdi.getPeriodicidadGlobal(), fecha.getMonthValue()));
        }
        if (cfdi.getAnioGlobal() == null) {
            cfdi.setAnioGlobal(fecha.getYear());
        }
    }

    public static List<Integer> anios(int actual) {
        List<Integer> anios = new ArrayList<>();
        for (int i = 0; i <= ANIOS_ANTERIORES; i++) {
            anios.add(actual - i);
        }
        return anios;
    }

    public static List<String> errores(RnGcCfdisTbl cfdi, List<RnGcCfdisLineasTbl> lineas, int anioActual) {
        List<String> errores = new ArrayList<>();
        String periodicidad = cfdi.getPeriodicidadGlobal();
        if (vacio(periodicidad) || vacio(cfdi.getMesesGlobal()) || cfdi.getAnioGlobal() == null) { // CFDI40130
            errores.add("La factura a público en general es global: elija periodicidad, mes y año en «Datos de la Factura»");
        } else {
            if (esBimestral(periodicidad) && !REGIMEN_BIMESTRAL.equals(cfdi.getClaveRegimenFiscal())) {
                errores.add("La periodicidad bimestral es solo para el régimen fiscal " + REGIMEN_BIMESTRAL);
            }
            if (!mesesCorresponden(periodicidad, cfdi.getMesesGlobal())) {
                errores.add("El mes de la factura global no corresponde a su periodicidad");
            }
            if (!anios(anioActual).contains(cfdi.getAnioGlobal())) {
                errores.add("El año de la factura global debe ser el actual o uno de los " + ANIOS_ANTERIORES + " anteriores");
            }
        }
        if (!"PUE".equals(cfdi.getMetodoPago())) {
            errores.add("La factura global lleva método de pago PUE");
        }
        if (cfdi.getExportacionId() != null && !"01".equals(cfdi.getExportacionId().getClave())) {
            errores.add("La factura global lleva exportación 01 (No aplica)");
        }
        for (int i = 0; i < lineas.size(); i++) {
            agregarErroresConcepto(errores, "Concepto " + (i + 1) + ": ", lineas.get(i));
        }
        return errores;
    }

    private static void agregarErroresConcepto(List<String> errores, String concepto, RnGcCfdisLineasTbl linea) {
        if (!CLAVE_PRODUCTO.equals(linea.getClaveProdServ()) || !CLAVE_UNIDAD.equals(linea.getClaveUnidad())
                || linea.getCantidad() != 1 || !DESCRIPCION.equals(linea.getDescripcion())) {
            errores.add(concepto + "en la factura global cada venta va con clave de producto " + CLAVE_PRODUCTO
                    + ", unidad " + CLAVE_UNIDAD + ", cantidad 1 y descripción «" + DESCRIPCION + "»");
        }
        if (vacio(linea.getNoIdentificacion())) {
            errores.add(concepto + "escriba en No. Identificación el folio de la nota o ticket");
        }
        if (esRetencion(linea.getTipoImpuesto()) || esRetencion(linea.getTipoImpuesto2())
                || esRetencion(linea.getTipoImpuesto3()) || esRetencion(linea.getTipoImpuesto4())) {
            errores.add(concepto + "la factura global no lleva retenciones; emita un CFDI por esa operación");
        }
        if (!Pedimento.estaVacio(linea.getNoPedimento())) {
            errores.add(concepto + "la factura global no lleva número de pedimento");
        }
    }

    private static boolean esRetencion(String tipoImpuesto) {
        return "Retención".equalsIgnoreCase(tipoImpuesto);
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.trim().isEmpty() || "-".equals(valor.trim());
    }
}
