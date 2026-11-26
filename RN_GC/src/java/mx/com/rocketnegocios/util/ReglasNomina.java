package mx.com.rocketnegocios.util;

/**
 * Reglas de la matriz de errores del complemento de nómina 1.2, revisión E
 * ({@code docs/SAT/nomina-1.2/md/Matriz_Errores_Nomina_v12_RevE.md}), que se aplican al armar el
 * XML o antes de mandarlo al PAC.
 */
public final class ReglasNomina {

    /** RFC de persona moral (12) o física (13), según el patrón de {@code tdCFDI.xsd}. */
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
     * Indica si el texto tiene forma de RFC. Sirve para rechazar la plantilla de nómina cuando en
     * D2 («REGISTRO PATRONAL», el del IMSS, como {@code F1318728103}) se capturó el RFC.
     */
    public static boolean pareceRfc(String texto) {
        return texto != null && RFC.matcher(texto.trim().toUpperCase()).matches();
    }
}
