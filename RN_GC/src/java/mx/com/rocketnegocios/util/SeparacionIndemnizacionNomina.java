package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * CTR-15.8: nodo {@code nomina12:SeparacionIndemnizacion} para las percepciones 022, 023 y 025
 * (NOM78), con los cálculos de la guía de llenado de nómina del SAT (páginas 62 a 64) y la tabla
 * «Reglas de Indemnización» del cliente (26/11/2026). Usa el cálculo anual (art. 95 LISR).
 */
public final class SeparacionIndemnizacionNomina {

    /** Percepciones de separación o indemnización (NOM71). */
    static final List<String> INDEMNIZACION = Arrays.asList("022", "023", "025");
    /** Percepciones de jubilación, pensión o retiro (NOM72); no son sueldos (NOM70). */
    static final List<String> JUBILACION = Arrays.asList("039", "044");
    private static final String NS_NOMINA = "http://www.sat.gob.mx/nomina12";
    private static final BigDecimal NOVENTA = new BigDecimal("90");

    private SeparacionIndemnizacionNomina() {
    }

    /** Resultado del cálculo; los importes van con 2 decimales. */
    public static final class Calculo {

        private BigDecimal totalSueldos = BigDecimal.ZERO;
        private BigDecimal totalPagado = BigDecimal.ZERO;
        private BigDecimal gravado = BigDecimal.ZERO;
        private BigDecimal exento = BigDecimal.ZERO;
        private boolean indemnizacion;
        private boolean sueldos;
        private int numAnosServicio;
        private BigDecimal ultimoSueldoMensOrd = BigDecimal.ZERO;
        private BigDecimal ingresoAcumulable = BigDecimal.ZERO;
        private BigDecimal ingresoNoAcumulable = BigDecimal.ZERO;
        private String aviso;

        /** Suma de gravado y exento de las percepciones que no son 022, 023, 025, 039 ni 044 (NOM70). */
        public BigDecimal getTotalSueldos() {
            return totalSueldos;
        }

        /** Suma de gravado y exento de 022, 023 y 025: TotalSeparacionIndemnizacion y TotalPagado (NOM71). */
        public BigDecimal getTotalPagado() {
            return totalPagado;
        }

        public boolean hayIndemnizacion() {
            return indemnizacion;
        }

        /** Hay percepciones que piden TotalSueldos (NOM77). */
        public boolean haySueldos() {
            return sueldos;
        }

        public int getNumAnosServicio() {
            return numAnosServicio;
        }

        public BigDecimal getUltimoSueldoMensOrd() {
            return ultimoSueldoMensOrd;
        }

        public BigDecimal getIngresoAcumulable() {
            return ingresoAcumulable;
        }

        public BigDecimal getIngresoNoAcumulable() {
            return ingresoNoAcumulable;
        }

        /** Aviso si el exento pasa de 90 UMA por año de servicio (art. 93, fr. XIII LISR); si no, {@code null}. */
        public String getAviso() {
            return aviso;
        }
    }

    /**
     * Años de servicio (guía, página 63): una fracción de más de 6 meses cuenta como año completo; de
     * 6 meses o menos no cuenta.
     */
    public static int anosDeServicio(Date inicio, Date fin) {
        Period p = Period.between(local(inicio), local(fin));
        boolean masDeSeisMeses = p.getMonths() > 6 || (p.getMonths() == 6 && p.getDays() > 0);
        return Math.max(0, p.getYears() + (masDeSeisMeses ? 1 : 0));
    }

    /**
     * UMA diaria vigente en la fecha (INEGI, DOF del 09/01/2026): $113.14 de febrero de 2025 a enero
     * de 2026 y $117.31 de febrero de 2026 a enero de 2027. Fuera de eso regresa {@code null}: hay que
     * agregar la UMA del año.
     */
    public static BigDecimal umaDiaria(Date fecha) {
        LocalDate d = local(fecha);
        if (!d.isBefore(LocalDate.of(2025, 2, 1)) && d.isBefore(LocalDate.of(2026, 2, 1))) {
            return new BigDecimal("113.14");
        }
        if (!d.isBefore(LocalDate.of(2026, 2, 1)) && d.isBefore(LocalDate.of(2027, 2, 1))) {
            return new BigDecimal("117.31");
        }
        return null;
    }

    /**
     * Calcula los totales y el nodo. {@code fin} es la fecha de pago de la separación.
     * IngresoAcumulable es el menor entre el gravado y el último sueldo mensual ordinario;
     * IngresoNoAcumulable, el gravado menos ese sueldo, o 0 si el gravado es menor.
     */
    public static Calculo calcular(List<RnGcNomSolicitudesLineasTbl> percepciones, Date inicio, Date fin,
            BigDecimal ultimoSueldoMensOrd) {
        return calcular(percepciones, inicio, fin, ultimoSueldoMensOrd, null, null, null);
    }

    /**
     * Igual que {@link #calcular(List, Date, Date, BigDecimal)}, pero NumAñosServicio, IngresoAcumulable e
     * IngresoNoAcumulable capturados en el recibo reemplazan a los calculados. Ninguna regla de la matriz
     * de errores los compara con otro dato; las fórmulas son las de la guía de llenado. {@code null} = se
     * usa el cálculo. El aviso de 90 UMA usa los años que van en el XML.
     */
    public static Calculo calcular(List<RnGcNomSolicitudesLineasTbl> percepciones, Date inicio, Date fin,
            BigDecimal ultimoSueldoMensOrd, Integer anosCapturados, BigDecimal acumulableCapturado,
            BigDecimal noAcumulableCapturado) {
        Calculo c = new Calculo();
        if (percepciones != null) {
            for (RnGcNomSolicitudesLineasTbl linea : percepciones) {
                if (linea == null || linea.getPercepcionId() == null) {
                    continue;
                }
                String clave = linea.getPercepcionId().getCveTipoPercepcion();
                BigDecimal gravado = linea.getTotalGravado() == null ? BigDecimal.ZERO : linea.getTotalGravado();
                BigDecimal exento = linea.getTotalExento() == null ? BigDecimal.ZERO : linea.getTotalExento();
                if (INDEMNIZACION.contains(clave)) {
                    c.indemnizacion = true;
                    c.gravado = c.gravado.add(gravado);
                    c.exento = c.exento.add(exento);
                } else if (!JUBILACION.contains(clave)) {
                    c.sueldos = true;
                    c.totalSueldos = c.totalSueldos.add(gravado).add(exento);
                }
            }
        }
        c.totalSueldos = dos(c.totalSueldos);
        c.totalPagado = dos(c.gravado.add(c.exento));
        if (!c.indemnizacion) {
            return c;
        }
        c.numAnosServicio = anosCapturados != null ? anosCapturados
                : inicio == null || fin == null ? 0 : anosDeServicio(inicio, fin);
        c.ultimoSueldoMensOrd = dos(ultimoSueldoMensOrd == null ? BigDecimal.ZERO : ultimoSueldoMensOrd);
        c.ingresoAcumulable = dos(acumulableCapturado != null ? acumulableCapturado : c.gravado.min(c.ultimoSueldoMensOrd));
        c.ingresoNoAcumulable = dos(noAcumulableCapturado != null ? noAcumulableCapturado
                : c.gravado.subtract(c.ultimoSueldoMensOrd).max(BigDecimal.ZERO));
        BigDecimal uma = fin == null ? null : umaDiaria(fin);
        if (uma == null && fin != null && c.exento.signum() > 0) {
            c.aviso = "el sistema no tiene la UMA vigente en la fecha de pago, así que no revisó si el exento de la indemnización ("
                    + dos(c.exento).toPlainString() + ") pasa de 90 UMA por año de servicio (art. 93, fr. XIII LISR). Revíselo a mano.";
        }
        if (uma != null) {
            BigDecimal maximo = dos(NOVENTA.multiply(uma).multiply(new BigDecimal(c.numAnosServicio)));
            if (c.exento.compareTo(maximo) > 0) {
                c.aviso = "el exento de la indemnización (" + dos(c.exento).toPlainString() + ") pasa de 90 UMA por año de servicio ("
                        + c.numAnosServicio + " años × 90 × " + uma.toPlainString() + " = " + maximo.toPlainString()
                        + "; art. 93, fr. XIII LISR). Revise el gravado y el ISR de la plantilla.";
            }
        }
        return c;
    }

    /**
     * UltimoSueldoMensOrd (art. 95 LISR): el capturado en el recibo si es mayor que 0; si no, el salario
     * base diario × 30. No se fija un factor: se puede usar 30, 30.4 o el sueldo real del último mes.
     * Con 2 decimales; 0.00 si el salario no es un número.
     */
    public static BigDecimal ultimoSueldoMensOrd(BigDecimal capturado, String salarioBaseDiario) {
        if (capturado != null && capturado.signum() > 0) {
            return capturado.setScale(2, RoundingMode.HALF_UP);
        }
        try {
            return new BigDecimal(salarioBaseDiario.trim()).multiply(new BigDecimal("30")).setScale(2, RoundingMode.HALF_UP);
        } catch (RuntimeException e) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
    }

    /**
     * Nomina.TotalPercepciones (NOM37): gravado más exento de todas las percepciones, que es la suma
     * de TotalSueldos, TotalSeparacionIndemnizacion y TotalJubilacionPensionRetiro. Con 2 decimales.
     */
    public static BigDecimal totalPercepciones(List<RnGcNomSolicitudesLineasTbl> percepciones) {
        BigDecimal total = BigDecimal.ZERO;
        if (percepciones != null) {
            for (RnGcNomSolicitudesLineasTbl linea : percepciones) {
                if (linea == null) {
                    continue;
                }
                total = total.add(linea.getTotalGravado() == null ? BigDecimal.ZERO : linea.getTotalGravado())
                        .add(linea.getTotalExento() == null ? BigDecimal.ZERO : linea.getTotalExento());
            }
        }
        return dos(total);
    }

    /** Agrega el nodo al final de {@code percepciones} (después de los nodos Percepcion, como pide el XSD). */
    public static void agregar(Document doc, Element percepciones, Calculo c) {
        if (c == null || !c.indemnizacion) {
            return;
        }
        Element nodo = percepciones.getNamespaceURI() == null
                ? doc.createElement("nomina12:SeparacionIndemnizacion")
                : doc.createElementNS(NS_NOMINA, "nomina12:SeparacionIndemnizacion");
        nodo.setAttribute("TotalPagado", c.totalPagado.toPlainString());
        nodo.setAttribute("NumAñosServicio", String.valueOf(c.numAnosServicio));
        nodo.setAttribute("UltimoSueldoMensOrd", c.ultimoSueldoMensOrd.toPlainString());
        nodo.setAttribute("IngresoAcumulable", c.ingresoAcumulable.toPlainString());
        nodo.setAttribute("IngresoNoAcumulable", c.ingresoNoAcumulable.toPlainString());
        percepciones.appendChild(nodo);
    }

    private static BigDecimal dos(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDate local(Date fecha) {
        return fecha instanceof java.sql.Date ? ((java.sql.Date) fecha).toLocalDate()
                : fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
