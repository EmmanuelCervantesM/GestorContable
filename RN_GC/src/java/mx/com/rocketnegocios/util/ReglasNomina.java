package mx.com.rocketnegocios.util;

/**
 * Reglas de la matriz de errores del complemento de nómina 1.2, revisión E
 * ({@code docs/SAT/nomina-1.2/md/Matriz_Errores_Nomina_v12_RevE.md}), que se aplican al armar el
 * XML o antes de mandarlo al PAC.
 */
public final class ReglasNomina {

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
}
