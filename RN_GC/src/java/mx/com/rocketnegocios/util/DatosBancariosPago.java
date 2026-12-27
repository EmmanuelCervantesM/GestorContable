package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import org.w3c.dom.Element;

/**
 * Número de operación, cuentas y cadena de pago del nodo pago20:Pago. Son opcionales; qué admite cada forma de
 * pago y con qué patrón sale de c_FormaPago (catCFDI) y de la matriz de errores de Pagos 2.0 (CRP20221 a CRP20235).
 */
public final class DatosBancariosPago {

    private static final String EXTRANJERO = "XEXX010101000";
    private static final String TRANSFERENCIA = "03";
    private static final String CUENTA_GENERAL = "[0-9]{10,11}|[0-9]{15,16}|[0-9]{18}|[A-Z0-9_]{10,50}";
    private static final String RFC_MORAL = "[A-Z&Ñ]{3}[0-9]{2}(0[1-9]|1[012])(0[1-9]|[12][0-9]|3[01])[A-Z0-9]{2}[0-9A]";
    private static final String BASE64 = "[A-Za-z0-9+/\\s]+={0,2}";
    // Largos de rn_gc_cfdis_tbl: si no caben, el guardado fallaría con el CFDI ya timbrado
    private static final int MAX_CUENTA = 45;
    private static final int MAX_BANCO = 100;
    private static final int MAX_CADENA = 500;

    private static final Map<String, String> PATRON_ORDENANTE = new HashMap<>();
    private static final Map<String, String> PATRON_BENEFICIARIO = new HashMap<>();
    /** Formas de pago que admiten el nombre del banco ordenante. */
    private static final Set<String> CON_BANCO = new HashSet<>(Arrays.asList("02", "03", "04", "28", "29"));

    static {
        PATRON_ORDENANTE.put("02", "[0-9]{11}|[0-9]{18}");
        PATRON_ORDENANTE.put("03", "[0-9]{10}|[0-9]{16}|[0-9]{18}");
        PATRON_ORDENANTE.put("04", "[0-9]{16}");
        PATRON_ORDENANTE.put("05", CUENTA_GENERAL);
        PATRON_ORDENANTE.put("06", "[0-9]{10}");
        PATRON_ORDENANTE.put("28", "[0-9]{16}");
        PATRON_ORDENANTE.put("29", "[0-9]{15,16}");
        PATRON_BENEFICIARIO.put("02", CUENTA_GENERAL);
        PATRON_BENEFICIARIO.put("03", "[0-9]{10}|[0-9]{18}");
        PATRON_BENEFICIARIO.put("04", CUENTA_GENERAL);
        PATRON_BENEFICIARIO.put("05", CUENTA_GENERAL);
        PATRON_BENEFICIARIO.put("28", CUENTA_GENERAL);
        PATRON_BENEFICIARIO.put("29", CUENTA_GENERAL);
    }

    private DatosBancariosPago() {
    }

    /** Escribe en el nodo Pago solo los datos capturados. */
    public static void escribir(Element pago, RnGcCfdisTbl cfdi) {
        poner(pago, "NumOperacion", texto(cfdi.getNumeroOperacion()));
        poner(pago, "RfcEmisorCtaOrd", clave(cfdi.getRfcEmisorCuentaOrigen()));
        poner(pago, "NomBancoOrdExt", texto(cfdi.getNombreBanco()));
        poner(pago, "CtaOrdenante", clave(cfdi.getCuentaOrdenante()));
        poner(pago, "RfcEmisorCtaBen", clave(cfdi.getRfcEmisorCuentaBeneficiaria()));
        poner(pago, "CtaBeneficiario", clave(cfdi.getCuentaBeneficiaria()));
        poner(pago, "TipoCadPago", texto(cfdi.getTipoCadenaPago()));
        poner(pago, "CertPago", texto(cfdi.getCertificadoPago()));
        poner(pago, "CadPago", texto(cfdi.getCadenaPago()));
        poner(pago, "SelloPago", texto(cfdi.getSelloPago()));
    }

    /** Lo que rechazaría el PAC, para avisar antes de gastar el timbre; lista vacía si está bien. */
    public static List<String> errores(RnGcCfdisTbl cfdi) {
        List<String> errores = new ArrayList<>();
        String forma = cfdi.getFormaPagoP();
        String operacion = texto(cfdi.getNumeroOperacion());
        if (operacion != null && (operacion.length() > MAX_CUENTA || operacion.contains("|"))) {
            errores.add("El número de operación admite hasta " + MAX_CUENTA + " caracteres y no puede llevar «|»");
        }
        String rfcOrdenante = clave(cfdi.getRfcEmisorCuentaOrigen());
        revisarRfc(errores, "RFC emisor de cuenta origen", rfcOrdenante, forma, PATRON_ORDENANTE, true);
        revisarBanco(errores, texto(cfdi.getNombreBanco()), rfcOrdenante, forma);
        revisarCuenta(errores, "cuenta ordenante", clave(cfdi.getCuentaOrdenante()), forma, PATRON_ORDENANTE);
        revisarRfc(errores, "RFC emisor cuenta beneficiaria", clave(cfdi.getRfcEmisorCuentaBeneficiaria()), forma,
                PATRON_BENEFICIARIO, false);
        revisarCuenta(errores, "cuenta beneficiaria", clave(cfdi.getCuentaBeneficiaria()), forma, PATRON_BENEFICIARIO);
        revisarCadena(errores, cfdi, forma);
        return errores;
    }

    private static void revisarRfc(List<String> errores, String dato, String rfc, String forma,
            Map<String, String> formas, boolean admiteExtranjero) {
        if (rfc == null) {
            return;
        }
        if (!formas.containsKey(forma)) { // CRP20221 y CRP20227
            errores.add(noAdmite(dato, forma));
        } else if (!rfc.matches(RFC_MORAL) && !(admiteExtranjero && EXTRANJERO.equals(rfc))) {
            errores.add("El " + dato + " debe ser el RFC de 12 caracteres del banco"
                    + (admiteExtranjero ? ", o " + EXTRANJERO + " si es extranjero" : ""));
        }
    }

    private static void revisarBanco(List<String> errores, String banco, String rfcOrdenante, String forma) {
        boolean admite = CON_BANCO.contains(forma);
        if (!admite && PATRON_ORDENANTE.containsKey(forma) && EXTRANJERO.equals(rfcOrdenante)) {
            // Con 05 y 06, c_FormaPago no admite el nombre del banco y CRP20223 lo exige: no hay combinación válida
            errores.add("La forma de pago " + forma + " no admite un banco extranjero (" + EXTRANJERO + ") en la cuenta origen");
        } else if (banco == null) {
            if (admite && EXTRANJERO.equals(rfcOrdenante)) { // CRP20223
                errores.add("Con el RFC " + EXTRANJERO + " en la cuenta origen debe capturar el nombre de banco");
            }
        } else if (!admite) {
            errores.add(noAdmite("nombre de banco", forma));
        } else if (banco.length() > MAX_BANCO || banco.contains("|")) {
            errores.add("El nombre de banco admite hasta " + MAX_BANCO + " caracteres y no puede llevar «|»");
        }
    }

    private static void revisarCuenta(List<String> errores, String dato, String cuenta, String forma,
            Map<String, String> formas) {
        if (cuenta == null) {
            return;
        }
        if (!formas.containsKey(forma)) { // CRP20224 y CRP20228
            errores.add(noAdmite(dato, forma));
        } else if (!cuenta.matches(formas.get(forma)) || cuenta.length() > MAX_CUENTA) { // CRP20225 y CRP20226
            errores.add("La " + dato + " no tiene el formato que pide el SAT para la forma de pago " + forma
                    + ": revise el número de dígitos");
        }
    }

    /** La cadena de pago solo va con transferencia y con sus tres datos (CRP20229 a CRP20235). */
    private static void revisarCadena(List<String> errores, RnGcCfdisTbl cfdi, String forma) {
        String certificado = texto(cfdi.getCertificadoPago());
        String cadena = texto(cfdi.getCadenaPago());
        String sello = texto(cfdi.getSelloPago());
        boolean conTipo = texto(cfdi.getTipoCadenaPago()) != null;
        boolean alguno = certificado != null || cadena != null || sello != null;
        boolean todos = certificado != null && cadena != null && sello != null;
        if (conTipo && !TRANSFERENCIA.equals(forma)) {
            errores.add(noAdmite("tipo de cadena de pago", forma));
        } else if (conTipo ? !todos : alguno) {
            errores.add("El tipo de cadena, el certificado, la cadena y el sello de pago van juntos: capture los cuatro o ninguno");
        } else if (conTipo) {
            if (!certificado.matches(BASE64) || !sello.matches(BASE64)) {
                errores.add("El certificado y el sello de pago deben ir en base 64");
            }
            if (Math.max(cadena.length(), Math.max(certificado.length(), sello.length())) > MAX_CADENA) {
                errores.add("El certificado, la cadena y el sello de pago admiten hasta " + MAX_CADENA + " caracteres cada uno");
            }
        }
    }

    private static String noAdmite(String dato, String forma) {
        return "La forma de pago " + forma + " no admite " + dato + ": bórrelo o cambie la forma de pago";
    }

    private static void poner(Element pago, String atributo, String valor) {
        if (valor != null) {
            pago.setAttribute(atributo, valor);
        }
    }

    private static String clave(String valor) {
        String limpio = texto(valor);
        return limpio == null ? null : limpio.toUpperCase();
    }

    private static String texto(String valor) {
        return valor == null || valor.trim().isEmpty() ? null : valor.trim();
    }
}
