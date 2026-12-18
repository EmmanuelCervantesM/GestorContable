package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Impuestos del complemento de pago 2.0, según la guía de llenado del SAT:
 * <ul>
 * <li>Los impuestos de cada documento relacionado ({@code ImpuestosDR}) son proporcionales a lo
 * pagado: base e importe del CFDI por {@code ImpPagado / Total}.</li>
 * <li>Hay una entrada por cada combinación de impuesto, tipo de factor y tasa, incluidos la tasa
 * 0% y el exento (este solo lleva base).</li>
 * <li>Los impuestos del pago ({@code ImpuestosP}) suman los de todos los documentos divididos
 * entre su {@code EquivalenciaDR}; las retenciones se agrupan solo por impuesto.</li>
 * <li>Los {@code Totales} van en pesos: importes del pago por {@code TipoCambioP}.</li>
 * </ul>
 */
public final class ImpuestosPago20 {

    public static final String TRASLADO = "Traslado";
    public static final String RETENCION = "Retención";
    public static final String EXENTO = "Exento";

    private ImpuestosPago20() {
    }

    /** Un impuesto de un concepto del CFDI relacionado, tal como está guardado en sus líneas. */
    public static final class Linea {

        private final String tipo;
        private final String impuesto;
        private final String factor;
        private final Double tasa;
        private final double base;

        public Linea(String tipo, String impuesto, String factor, Double tasa, double base) {
            this.tipo = tipo;
            this.impuesto = impuesto;
            this.factor = factor;
            this.tasa = tasa;
            this.base = base;
        }
    }

    /** Un impuesto ya calculado para el documento relacionado o para el pago. */
    public static final class Impuesto {

        private final String tipo;
        private final String impuesto;
        private final String factor;
        private final BigDecimal tasa;
        private BigDecimal base;
        private BigDecimal importe;

        Impuesto(String tipo, String impuesto, String factor, BigDecimal tasa, BigDecimal base, BigDecimal importe) {
            this.tipo = tipo;
            this.impuesto = impuesto;
            this.factor = factor;
            this.tasa = tasa;
            this.base = base;
            this.importe = importe;
        }

        public String getTipo() {
            return tipo;
        }

        public String getImpuesto() {
            return impuesto;
        }

        public String getFactor() {
            return factor;
        }

        public BigDecimal getBase() {
            return base;
        }

        /** {@code null} si es exento. */
        public BigDecimal getImporte() {
            return importe;
        }

        public boolean esExento() {
            return EXENTO.equals(factor);
        }

        public boolean esRetencion() {
            return RETENCION.equals(tipo);
        }

        /** Tasa con seis decimales, como la pide el SAT; {@code null} si es exento o retención del pago. */
        public String tasaTexto() {
            return tasa == null || esExento() ? null : tasa.setScale(6, RoundingMode.HALF_UP).toPlainString();
        }
    }

    /**
     * Impuestos del documento relacionado, proporcionales a lo pagado. Las retenciones van primero,
     * como en el XSD, y dentro de cada grupo en el orden en que aparecen en las líneas.
     */
    public static List<Impuesto> delDocumento(List<Linea> lineas, double totalDocumento, double impPagado) {
        BigDecimal proporcion = totalDocumento == 0 ? BigDecimal.ONE
                : BigDecimal.valueOf(impPagado).divide(BigDecimal.valueOf(totalDocumento), 10, RoundingMode.HALF_UP);
        Map<String, BigDecimal[]> grupos = new LinkedHashMap<>();
        Map<String, Linea> muestra = new LinkedHashMap<>();
        for (Linea l : lineas) {
            if (l.tipo == null || l.impuesto == null || l.factor == null) {
                continue;
            }
            BigDecimal tasa = tasa(l);
            String clave = l.tipo + "|" + l.impuesto + "|" + l.factor + "|" + (tasa == null ? "" : tasa.toPlainString());
            BigDecimal[] suma = grupos.get(clave);
            if (suma == null) {
                suma = new BigDecimal[]{BigDecimal.ZERO};
                grupos.put(clave, suma);
                muestra.put(clave, l);
            }
            suma[0] = suma[0].add(BigDecimal.valueOf(l.base));
        }
        List<Impuesto> retenciones = new ArrayList<>();
        List<Impuesto> traslados = new ArrayList<>();
        for (Map.Entry<String, BigDecimal[]> e : grupos.entrySet()) {
            Linea l = muestra.get(e.getKey());
            BigDecimal tasa = tasa(l);
            BigDecimal baseCompleta = e.getValue()[0];
            BigDecimal base = dos(baseCompleta.multiply(proporcion));
            BigDecimal importe = tasa == null ? null : dos(baseCompleta.multiply(tasa).multiply(proporcion));
            Impuesto i = new Impuesto(l.tipo, l.impuesto, l.factor, tasa, base, importe);
            (i.esRetencion() ? retenciones : traslados).add(i);
        }
        retenciones.addAll(traslados);
        return retenciones;
    }

    /**
     * {@code EquivalenciaDR}: "1" si el documento y el pago están en la misma moneda; {@code null}
     * si son distintas, porque entonces hace falta el tipo de cambio acordado a la fecha del pago.
     */
    public static String equivalencia(String monedaDR, String monedaP) {
        return monedaDR != null && monedaDR.equals(monedaP) ? "1" : null;
    }

    /** Acumula los impuestos de los documentos relacionados de un pago. */
    public static final class Pago {

        private final Map<String, Impuesto> traslados = new LinkedHashMap<>();
        private final Map<String, Impuesto> retenciones = new LinkedHashMap<>();

        public void agregar(List<Impuesto> delDocumento, BigDecimal equivalencia) {
            for (Impuesto dr : delDocumento) {
                BigDecimal importe = dr.importe == null ? null : dr.importe.divide(equivalencia, 10, RoundingMode.HALF_UP);
                if (dr.esRetencion()) {
                    Impuesto p = retenciones.get(dr.impuesto);
                    if (p == null) {
                        retenciones.put(dr.impuesto, new Impuesto(RETENCION, dr.impuesto, null, null, null, importe));
                    } else {
                        p.importe = p.importe.add(importe);
                    }
                    continue;
                }
                BigDecimal base = dr.base.divide(equivalencia, 10, RoundingMode.HALF_UP);
                String clave = dr.impuesto + "|" + dr.factor + "|" + (dr.tasa == null ? "" : dr.tasa.toPlainString());
                Impuesto p = traslados.get(clave);
                if (p == null) {
                    traslados.put(clave, new Impuesto(TRASLADO, dr.impuesto, dr.factor, dr.tasa, base, importe));
                } else {
                    p.base = p.base.add(base);
                    p.importe = importe == null ? null : p.importe.add(importe);
                }
            }
        }

        public List<Impuesto> traslados() {
            List<Impuesto> lista = new ArrayList<>();
            for (Impuesto t : traslados.values()) {
                lista.add(new Impuesto(t.tipo, t.impuesto, t.factor, t.tasa, dos(t.base), t.importe == null ? null : dos(t.importe)));
            }
            return lista;
        }

        public List<Impuesto> retenciones() {
            List<Impuesto> lista = new ArrayList<>();
            for (Impuesto r : retenciones.values()) {
                lista.add(new Impuesto(r.tipo, r.impuesto, null, null, null, dos(r.importe)));
            }
            return lista;
        }

        /** Atributos de {@code pago20:Totales} en pesos, con su nombre del XSD. */
        public Map<String, String> totales(double monto, BigDecimal tipoCambioP) {
            Map<String, String> t = new LinkedHashMap<>();
            for (Impuesto r : retenciones()) {
                String nombre = "001".equals(r.impuesto) ? "TotalRetencionesISR"
                        : "002".equals(r.impuesto) ? "TotalRetencionesIVA"
                        : "003".equals(r.impuesto) ? "TotalRetencionesIEPS" : null;
                if (nombre != null) {
                    t.put(nombre, pesos(r.importe, tipoCambioP));
                }
            }
            for (Impuesto tr : traslados()) {
                if (!"002".equals(tr.impuesto)) {
                    continue; // los Totales solo desglosan el IVA
                }
                if (tr.esExento()) {
                    t.put("TotalTrasladosBaseIVAExento", pesos(tr.base, tipoCambioP));
                    continue;
                }
                String sufijo = sufijoIva(tr.tasa);
                if (sufijo != null) {
                    t.put("TotalTrasladosBaseIVA" + sufijo, pesos(tr.base, tipoCambioP));
                    t.put("TotalTrasladosImpuestoIVA" + sufijo, pesos(tr.importe, tipoCambioP));
                }
            }
            t.put("MontoTotalPagos", pesos(BigDecimal.valueOf(monto), tipoCambioP));
            return t;
        }
    }

    /**
     * Columnas de la tabla de impuestos del PDF del pago (base, impuesto, tipo de factor, tasa e
     * importe), un renglón por cada impuesto del pago separado por salto de línea: primero los
     * traslados, luego las retenciones. Cada columna es {@code null} si el pago no tiene impuestos.
     */
    public static String[] columnasPdf(Pago pago) {
        List<Impuesto> filas = new ArrayList<>(pago.traslados());
        filas.addAll(pago.retenciones());
        String[] columnas = new String[5];
        if (filas.isEmpty()) {
            return columnas;
        }
        StringBuilder[] c = {new StringBuilder(), new StringBuilder(), new StringBuilder(), new StringBuilder(), new StringBuilder()};
        for (int i = 0; i < filas.size(); i++) {
            Impuesto f = filas.get(i);
            if (i > 0) {
                for (StringBuilder sb : c) {
                    sb.append('\n');
                }
            }
            c[0].append(f.base == null ? "" : f.base.toPlainString());
            c[1].append(nombreImpuesto(f.impuesto)).append(f.esRetencion() ? " retenido" : "");
            c[2].append(f.factor == null ? "" : f.factor);
            c[3].append(f.tasaTexto() == null ? "" : f.tasaTexto());
            c[4].append(f.importe == null ? "" : f.importe.toPlainString());
        }
        for (int i = 0; i < columnas.length; i++) {
            columnas[i] = c[i].toString();
        }
        return columnas;
    }

    private static String nombreImpuesto(String clave) {
        return "001".equals(clave) ? "ISR" : "002".equals(clave) ? "IVA" : "003".equals(clave) ? "IEPS" : clave;
    }

    private static String sufijoIva(BigDecimal tasa) {
        if (tasa == null) {
            return null;
        }
        if (tasa.compareTo(new BigDecimal("0.16")) == 0) {
            return "16";
        }
        if (tasa.compareTo(new BigDecimal("0.08")) == 0) {
            return "8";
        }
        return tasa.signum() == 0 ? "0" : null;
    }

    /** Tasa como fracción (las líneas viejas la guardan en porcentaje); {@code null} si es exento. */
    private static BigDecimal tasa(Linea l) {
        if (EXENTO.equals(l.factor)) {
            return null;
        }
        double valor = l.tasa == null ? 0 : l.tasa;
        if (valor > 1) {
            valor = valor / 100;
        }
        return BigDecimal.valueOf(valor).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static BigDecimal dos(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private static String pesos(BigDecimal valor, BigDecimal tipoCambio) {
        return dos(valor.multiply(tipoCambio)).toPlainString();
    }
}
