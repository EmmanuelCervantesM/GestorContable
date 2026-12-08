package mx.com.rocketnegocios.util;

import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Reglas de la matriz de errores del complemento de nómina 1.2, revisión E
 * ({@code docs/SAT/nomina-1.2/md/Matriz_Errores_Nomina_v12_RevE.md}), que se aplican al armar el
 * XML o antes de mandarlo al PAC.
 */
public final class ReglasNomina {

    /** RFC de persona moral (12) o física (13), según el patrón de {@code tdCFDI.xsd}. */
    static final String NS_NOMINA = "http://www.sat.gob.mx/nomina12";
    /** Percepciones de separación o indemnización (NOM71). */
    private static final List<String> INDEMNIZACION = Arrays.asList("022", "023", "025");
    /** Percepciones de jubilación, pensión o retiro (NOM79). */
    private static final List<String> JUBILACION = Arrays.asList("039", "044");
    private static final BigDecimal TOPE_SUBSIDIO = new BigDecimal("628.00");
    private static final BigDecimal FACTOR_SUBSIDIO = new BigDecimal("20.66");
    private static final BigDecimal TREINTA_Y_UNO = new BigDecimal("31");

    private static final java.util.regex.Pattern RFC = java.util.regex.Pattern.compile("[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}");

    private ReglasNomina() {
    }

    /**
     * NOM42 y NOM43: el {@code RegistroPatronal} va solo con TipoContrato del 01 al 08 (sueldos);
     * con 09, 10 o 99 no debe existir. Por NOM44, con él van también NumSeguridadSocial,
     * FechaInicioRelLaboral, Antigüedad, RiesgoPuesto y SalarioDiarioIntegrado.
     */
    public static boolean llevaRegistroPatronal(String tipoContrato) {
        if (tipoContrato == null) {
            return false;
        }
        String clave = tipoContrato.trim();
        return clave.length() == 2 && clave.compareTo("01") >= 0 && clave.compareTo("08") <= 0;
    }

    /**
     * Tipo de trabajador que corresponde al TipoRegimen, según el cliente («Información nómina
     * 12092026»): del 02 al 04, 12 y 13, los datos obligatorios son los de sueldos y salarios
     * ({@code "Salariado"}); del 05 al 11 y 99, los de asimilados ({@code "Asimilado"}). Regresa
     * {@code null} si la clave no es una de esas. Son los datos del alta del trabajador; el XML sigue
     * las reglas del SAT (NOM43 y NOM58).
     */
    public static String tipoTrabajadorPorRegimen(String claveRegimen) {
        int clave;
        try {
            clave = claveRegimen == null ? -1 : Integer.parseInt(claveRegimen.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if ((clave >= 2 && clave <= 4) || clave == 12 || clave == 13) {
            return "Salariado";
        }
        if ((clave >= 5 && clave <= 11) || clave == 99) {
            return "Asimilado";
        }
        return null;
    }

    /**
     * Revisa que el tipo de trabajador (Salariado o Asimilado) corresponda al régimen, para que se
     * pidan los datos obligatorios que dice el cliente. Regresa el mensaje de error o {@code null}.
     */
    public static String revisarTipoTrabajador(String tipoEmpleado, String claveRegimen) {
        String esperado = tipoTrabajadorPorRegimen(claveRegimen);
        if (esperado == null || esperado.equalsIgnoreCase(tipoEmpleado == null ? "" : tipoEmpleado.trim())) {
            return null;
        }
        return "Con el régimen " + claveRegimen.trim() + " el trabajador debe ser «" + esperado
                + "»: del 02 al 04, 12 y 13 se piden los datos de sueldos y salarios; del 05 al 11 y 99, los de asimilados.";
    }

    /**
     * Indica si el texto tiene forma de RFC. Sirve para rechazar la plantilla de nómina cuando en
     * D2 («REGISTRO PATRONAL», el del IMSS, como {@code F1318728103}) se capturó el RFC.
     */
    public static boolean pareceRfc(String texto) {
        return texto != null && RFC.matcher(texto.trim().toUpperCase()).matches();
    }

    /**
     * CTR-15.7: revisa el XML del recibo contra las reglas de la matriz rev. E que el XSD no cubre,
     * para no gastar un timbre en un rechazo seguro. Regresa un mensaje por regla incumplida, que
     * empieza con el número de regla; lista vacía si cumple. Un XML mal formado regresa lista
     * vacía: ese error ya lo reporta {@link ValidadorXsd}.
     */
    public static List<String> revisar(String xml) {
        Document doc = leer(xml);
        if (doc == null) {
            return Collections.emptyList();
        }
        List<String> errores = new ArrayList<>();
        Element comprobante = doc.getDocumentElement();
        if (comprobante.hasAttribute("CondicionesDePago")) {
            errores.add("CondicionesDePago: en el CFDI de nómina este atributo no debe existir (guía de llenado).");
        }
        NodeList nominas = doc.getElementsByTagNameNS(NS_NOMINA, "Nomina");
        for (int i = 0; i < nominas.getLength(); i++) {
            revisarNomina((Element) nominas.item(i), errores);
        }
        return errores;
    }

    /** NOM48 a NOM50: el MontoRecursoPropio solo con IM y menor que TotalPercepciones + TotalOtrosPagos. */
    private static void revisarEntidadSncf(Element nomina, Element emisor, List<String> errores) {
        Element entidad = emisor == null ? null : hijo(emisor, "EntidadSNCF");
        if (entidad == null) {
            return;
        }
        boolean mixtos = EntidadSncfNomina.MIXTOS.equals(entidad.getAttribute("OrigenRecurso"));
        boolean conMonto = entidad.hasAttribute("MontoRecursoPropio");
        if (mixtos && !conMonto) {
            errores.add("NOM48: con OrigenRecurso IM debe existir MontoRecursoPropio.");
        } else if (!mixtos && conMonto) {
            errores.add("NOM49: MontoRecursoPropio solo va con OrigenRecurso IM.");
        } else if (conMonto) {
            BigDecimal percepciones = numero(nomina.getAttribute("TotalPercepciones"));
            BigDecimal otrosPagos = numero(nomina.getAttribute("TotalOtrosPagos"));
            BigDecimal monto = numero(entidad.getAttribute("MontoRecursoPropio"));
            BigDecimal tope = (percepciones == null ? BigDecimal.ZERO : percepciones).add(otrosPagos == null ? BigDecimal.ZERO : otrosPagos);
            if (monto == null || monto.compareTo(tope) >= 0) {
                errores.add("NOM50: MontoRecursoPropio (" + entidad.getAttribute("MontoRecursoPropio")
                        + ") debe ser menor que TotalPercepciones + TotalOtrosPagos (" + tope.toPlainString() + ").");
            }
        }
    }

    private static void revisarNomina(Element nomina, List<String> errores) {
        Element emisor = hijo(nomina, "Emisor");
        Element receptor = hijo(nomina, "Receptor");
        if (receptor == null) {
            return;
        }
        String tipoNomina = nomina.getAttribute("TipoNomina");
        String periodicidad = receptor.getAttribute("PeriodicidadPago");
        if ("O".equals(tipoNomina) && "99".equals(periodicidad)) {
            errores.add("NOM33: en la nómina ordinaria (O) la periodicidad de pago no puede ser 99.");
        } else if ("E".equals(tipoNomina) && !"99".equals(periodicidad)) {
            errores.add("NOM34: en la nómina extraordinaria (E) la periodicidad de pago debe ser 99 (Otra periodicidad).");
        }

        String contrato = receptor.getAttribute("TipoContrato");
        String regimen = receptor.getAttribute("TipoRegimen");
        boolean conRegistro = emisor != null && emisor.hasAttribute("RegistroPatronal");
        if (llevaRegistroPatronal(contrato)) {
            if (!conRegistro) {
                errores.add("NOM42: con TipoContrato " + contrato + " se debe registrar el RegistroPatronal.");
            } else {
                List<String> faltan = new ArrayList<>();
                for (String a : new String[]{"NumSeguridadSocial", "FechaInicioRelLaboral", "Antigüedad", "RiesgoPuesto", "SalarioDiarioIntegrado"}) {
                    if (!receptor.hasAttribute(a)) {
                        faltan.add(a);
                    }
                }
                if (!faltan.isEmpty()) {
                    errores.add("NOM44: con RegistroPatronal deben existir " + String.join(", ", faltan) + ".");
                }
            }
            if (!Arrays.asList("02", "03", "04").contains(regimen)) {
                errores.add("NOM57: con TipoContrato " + contrato + " el TipoRegimen debe ser 02, 03 o 04 (es " + regimen + ").");
            }
        } else if (!contrato.isEmpty()) {
            if (conRegistro) {
                errores.add("NOM43: con TipoContrato " + contrato + " no se debe registrar el RegistroPatronal.");
            }
            if (regimen.length() != 2 || regimen.compareTo("05") < 0) {
                errores.add("NOM58: con TipoContrato " + contrato + " el TipoRegimen debe estar entre 05 y 99 (es " + regimen + ").");
            }
        }

        revisarCuenta(receptor, errores);
        revisarEntidadSncf(nomina, emisor, errores);

        boolean indemnizacion = false;
        boolean jubilacion = false;
        boolean incapacidad = false;
        BigDecimal suma014 = BigDecimal.ZERO;
        List<String> otrasQueIndemnizacion = new ArrayList<>();
        NodeList percepciones = nomina.getElementsByTagNameNS(NS_NOMINA, "Percepcion");
        for (int i = 0; i < percepciones.getLength(); i++) {
            Element p = (Element) percepciones.item(i);
            String tipo = p.getAttribute("TipoPercepcion");
            BigDecimal gravado = numero(p.getAttribute("ImporteGravado"));
            BigDecimal exento = numero(p.getAttribute("ImporteExento"));
            indemnizacion |= INDEMNIZACION.contains(tipo);
            if (!INDEMNIZACION.contains(tipo) && !otrasQueIndemnizacion.contains(tipo)) {
                otrasQueIndemnizacion.add(tipo);
            }
            jubilacion |= JUBILACION.contains(tipo);
            if (gravado != null && exento != null && gravado.signum() == 0 && exento.signum() == 0) {
                errores.add("NOM75/NOM110: la percepción " + tipo + " tiene ImporteGravado e ImporteExento en cero.");
            }
            if ("038".equals(tipo) && exento != null && exento.signum() != 0) {
                errores.add("NOM109: la percepción 038 debe llevar ImporteExento en cero.");
            }
            revisarNodoDePercepcion(p, tipo, "019", "HorasExtra", "NOM84", "NOM85", errores);
            revisarNodoDePercepcion(p, tipo, "045", "AccionesOTitulos", "NOM82", "NOM83", errores);
            if ("014".equals(tipo)) {
                incapacidad = true;
                suma014 = suma014.add(gravado == null ? BigDecimal.ZERO : gravado).add(exento == null ? BigDecimal.ZERO : exento);
            }
        }
        revisarNodosEspeciales(nomina, indemnizacion, jubilacion, errores);
        revisarIncapacidades(nomina, incapacidad, suma014, errores);
        revisarCompensacion(nomina, errores);
        // Guía de llenado de nómina (c_TipoRegimen): 022, 023 y 025 solo con régimen 13
        if (indemnizacion && !"13".equals(regimen)) {
            errores.add("Régimen 13: las percepciones 022, 023 y 025 (separación o indemnización) van con TipoRegimen 13, en su propio recibo.");
        }
        // El régimen 13 lleva solo esas percepciones y va en nómina E (reglas de indemnización del cliente).
        if ("13".equals(regimen)) {
            if (!otrasQueIndemnizacion.isEmpty() || !indemnizacion) {
                errores.add("Régimen 13: con TipoRegimen 13 solo van las percepciones 022, 023 o 025 (hay "
                        + (otrasQueIndemnizacion.isEmpty() ? "ninguna" : String.join(", ", otrasQueIndemnizacion))
                        + "); el sueldo u otras percepciones van en otro recibo.");
            }
            if (!"E".equals(tipoNomina)) {
                errores.add("Régimen 13: con TipoRegimen 13 la nómina debe ser extraordinaria (TipoNomina E).");
            }
        }

        BigDecimal dias = numero(nomina.getAttribute("NumDiasPagados"));
        NodeList subsidios = nomina.getElementsByTagNameNS(NS_NOMINA, "SubsidioAlEmpleo");
        for (int i = 0; i < subsidios.getLength() && dias != null; i++) {
            BigDecimal causado = numero(((Element) subsidios.item(i)).getAttribute("SubsidioCausado"));
            if (causado == null) {
                continue;
            }
            if (dias.compareTo(TREINTA_Y_UNO) <= 0) {
                if (causado.compareTo(TOPE_SUBSIDIO) > 0) {
                    errores.add("NOM101: el SubsidioCausado (" + causado + ") no puede pasar de 628.00 con 31 días pagados o menos.");
                }
            } else if (causado.compareTo(FACTOR_SUBSIDIO.multiply(dias)) > 0) {
                errores.add("NOM108: el SubsidioCausado (" + causado + ") no puede pasar de 20.66 por día pagado (" + FACTOR_SUBSIDIO.multiply(dias) + ").");
            }
        }
    }

    /**
     * NOM78 y NOM79: las percepciones 022, 023 y 025 piden TotalSeparacionIndemnizacion y el nodo
     * SeparacionIndemnizacion; la 039 y la 044 piden TotalJubilacionPensionRetiro y el nodo
     * JubilacionPensionRetiro, que sin ellas no deben existir. Hoy el sistema no arma esos nodos
     * (CTR-15.8), así que estos recibos se frenan antes del PAC.
     */
    private static void revisarNodosEspeciales(Element nomina, boolean indemnizacion, boolean jubilacion, List<String> errores) {
        Element percepciones = hijo(nomina, "Percepciones");
        boolean conIndemnizacion = percepciones != null && percepciones.hasAttribute("TotalSeparacionIndemnizacion")
                && hijo(percepciones, "SeparacionIndemnizacion") != null;
        if (indemnizacion && !conIndemnizacion) {
            errores.add("NOM78: con las percepciones 022, 023 o 025 deben existir TotalSeparacionIndemnizacion y el nodo SeparacionIndemnizacion (revise que la plantilla traiga la fecha de inicio y el salario base del trabajador).");
        }
        boolean totalJubilacion = percepciones != null && percepciones.hasAttribute("TotalJubilacionPensionRetiro");
        boolean nodoJubilacion = percepciones != null && hijo(percepciones, "JubilacionPensionRetiro") != null;
        if (jubilacion && !(totalJubilacion && nodoJubilacion)) {
            errores.add("NOM79: con las percepciones 039 o 044 deben existir TotalJubilacionPensionRetiro y el nodo JubilacionPensionRetiro; el sistema todavía no los genera (CTR-15.8).");
        } else if (!jubilacion && (totalJubilacion || nodoJubilacion)) {
            errores.add("NOM79: TotalJubilacionPensionRetiro y el nodo JubilacionPensionRetiro solo van con las percepciones 039 o 044.");
        }
    }

    /**
     * NOM82 a NOM85: la percepción {@code clave} lleva el nodo {@code nodo} (HorasExtra con 019,
     * AccionesOTitulos con 045) y ninguna otra percepción lo lleva. El sistema todavía no arma esos
     * nodos, así que esos recibos se frenan antes del PAC.
     */
    private static void revisarNodoDePercepcion(Element percepcion, String tipo, String clave, String nodo,
            String reglaFalta, String reglaSobra, List<String> errores) {
        boolean conNodo = hijo(percepcion, nodo) != null;
        if (clave.equals(tipo) && !conNodo) {
            errores.add(reglaFalta + ": la percepción " + clave + " debe llevar el nodo " + nodo + ".");
        } else if (!clave.equals(tipo) && conNodo) {
            errores.add(reglaSobra + ": el nodo " + nodo + " solo va con la percepción " + clave + " (está en la " + tipo + ").");
        }
    }

    /**
     * NOM86 y NOM94: con la percepción 014 o la deducción 006 debe existir el nodo Incapacidades.
     * Si existe, NOM87: la suma de ImporteMonetario es igual al gravado más el exento de la 014
     * (también lo pide el cliente), y NOM95: el importe de la deducción 006 es igual a esa suma.
     */
    private static void revisarIncapacidades(Element nomina, boolean percepcion014, BigDecimal suma014, List<String> errores) {
        Element deduccion006 = null;
        NodeList deducciones = nomina.getElementsByTagNameNS(NS_NOMINA, "Deduccion");
        for (int i = 0; i < deducciones.getLength() && deduccion006 == null; i++) {
            if ("006".equals(((Element) deducciones.item(i)).getAttribute("TipoDeduccion"))) {
                deduccion006 = (Element) deducciones.item(i);
            }
        }
        if (hijo(nomina, "Incapacidades") == null) {
            if (percepcion014) {
                errores.add("NOM86: con la percepción 014 (incapacidad) debe existir el nodo Incapacidades.");
            }
            if (deduccion006 != null) {
                errores.add("NOM94: con la deducción 006 (descuento por incapacidad) debe existir el nodo Incapacidades.");
            }
            return;
        }
        BigDecimal sumaIncapacidades = BigDecimal.ZERO;
        NodeList incapacidades = nomina.getElementsByTagNameNS(NS_NOMINA, "Incapacidad");
        for (int i = 0; i < incapacidades.getLength(); i++) {
            BigDecimal importe = numero(((Element) incapacidades.item(i)).getAttribute("ImporteMonetario"));
            if (importe != null) {
                sumaIncapacidades = sumaIncapacidades.add(importe);
            }
        }
        String suma = sumaIncapacidades.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        if (percepcion014 && sumaIncapacidades.compareTo(suma014) != 0) {
            errores.add("NOM87: la suma de ImporteMonetario de las incapacidades (" + suma
                    + ") debe ser igual al ImporteGravado más el ImporteExento de la percepción 014 ("
                    + suma014.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString() + ").");
        }
        BigDecimal importe006 = deduccion006 == null ? null : numero(deduccion006.getAttribute("Importe"));
        if (importe006 != null && importe006.compareTo(sumaIncapacidades) != 0) {
            errores.add("NOM95: el importe de la deducción 006 (" + importe006.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                    + ") debe ser igual a la suma de ImporteMonetario de las incapacidades (" + suma + ").");
        }
    }

    /** NOM98: el otro pago 004 lleva el nodo CompensacionSaldosAFavor, que el sistema todavía no arma. */
    private static void revisarCompensacion(Element nomina, List<String> errores) {
        NodeList otrosPagos = nomina.getElementsByTagNameNS(NS_NOMINA, "OtroPago");
        for (int i = 0; i < otrosPagos.getLength(); i++) {
            Element otroPago = (Element) otrosPagos.item(i);
            if ("004".equals(otroPago.getAttribute("TipoOtroPago")) && hijo(otroPago, "CompensacionSaldosAFavor") == null) {
                errores.add("NOM98: el otro pago 004 (compensación de saldos a favor) debe llevar el nodo CompensacionSaldosAFavor.");
            }
        }
    }

    /** NOM63 y NOM65: una CLABE (18) va sin Banco; tarjeta (16), cuenta (11) o celular (10), con Banco. */
    private static void revisarCuenta(Element receptor, List<String> errores) {
        String cuenta = receptor.getAttribute("CuentaBancaria");
        boolean banco = receptor.hasAttribute("Banco");
        if (cuenta.length() == 18 && banco) {
            errores.add("NOM63: con una CLABE (18 dígitos) no se debe registrar el Banco.");
        } else if ((cuenta.length() == 16 || cuenta.length() == 11 || cuenta.length() == 10) && !banco) {
            errores.add("NOM65: con una cuenta de " + cuenta.length() + " dígitos se debe registrar el Banco.");
        }
    }

    /** Une los errores de {@link #revisar} en un texto de a lo más {@code max} caracteres. */
    public static String resumen(List<String> errores, int max) {
        String texto = "El recibo no cumple las reglas del SAT: " + String.join(" | ", errores);
        return texto.length() <= max ? texto : texto.substring(0, Math.max(0, max - 3)) + "...";
    }

    /** NOM63: el atributo Banco se emite solo si la cuenta no es una CLABE de 18 dígitos. */
    public static boolean llevaBanco(String cuentaBancaria) {
        return cuentaBancaria == null || cuentaBancaria.trim().length() != 18;
    }

    private static Element hijo(Element padre, String nombre) {
        NodeList hijos = padre.getElementsByTagNameNS(NS_NOMINA, nombre);
        return hijos.getLength() == 0 ? null : (Element) hijos.item(0);
    }

    private static BigDecimal numero(String texto) {
        try {
            return texto == null || texto.isEmpty() ? null : new BigDecimal(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Document leer(String xml) {
        if (xml == null) {
            return null;
        }
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            String limpio = xml.startsWith("\uFEFF") ? xml.substring(1) : xml;
            javax.xml.parsers.DocumentBuilder builder = f.newDocumentBuilder();
            builder.setErrorHandler(null);
            return builder.parse(new InputSource(new StringReader(limpio)));
        } catch (Exception e) {
            return null;
        }
    }
}
