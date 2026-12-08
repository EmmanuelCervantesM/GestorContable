package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimenTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimencontratacionTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

/**
 * Datos del trabajador según su tipo, Salariado o Asimilado. La tabla de obligatorios del cliente
 * («Información nómina 12092026») pide al salariado NSS, fecha de inicio laboral, salario base,
 * SDI, riesgo del puesto, puesto, tipo de jornada y sindicalizado; al asimilado, ninguno de ellos.
 * El XML de ejemplo de asimilados del cliente tampoco los trae.
 *
 * <p>El régimen de contratación usa el mismo catálogo c_TipoRegimen, así que se limita al tipo igual
 * que el régimen. El tipo de contrato se limita al régimen según la Matriz de errores de nómina 1.2:
 * NOM57, con contrato 01 a 08 el TipoRegimen debe ser 02, 03 o 04; NOM58, con contrato 09 o mayor
 * debe estar entre 05 y 99. Sin régimen elegido, al asimilado (05 a 11 y 99) solo le tocan 09 o más.
 */
public final class TipoTrabajador {

    public static final String SALARIADO = "Salariado";
    public static final String ASIMILADO = "Asimilado";

    private TipoTrabajador() {
    }

    public static boolean esAsimilado(String tipoEmpleado) {
        return tipoEmpleado != null && ASIMILADO.equalsIgnoreCase(tipoEmpleado.trim());
    }

    /**
     * Deja vacíos los datos de sueldos si el trabajador es asimilado, para que no lleguen al XML
     * ni al PDF del recibo. Al salariado no le cambia nada.
     */
    public static void quitarDatosQueNoLleva(RnGcTrabajadoresTbl t) {
        if (t == null || !esAsimilado(t.getTipoEmpleado())) {
            return;
        }
        t.setNss(null);
        t.setFechaInicio(null);
        t.setSalarioBase(null);
        t.setSdi(null);
        t.setRiesgoPuestoTblId(null);
        t.setPuesto(null);
        t.setTipoJornadaTblId(null);
        t.setSindicalizado(null);
    }

    /** Los regímenes que corresponden al tipo; sin tipo elegido, todos. */
    public static List<RnGcNomTiporegimenTbl> regimenesDelTipo(List<RnGcNomTiporegimenTbl> regimenes, String tipoEmpleado) {
        List<RnGcNomTiporegimenTbl> delTipo = new ArrayList<>();
        for (RnGcNomTiporegimenTbl r : regimenes) {
            if (regimenCorresponde(tipoEmpleado, r.getCveTipoRegimen())) {
                delTipo.add(r);
            }
        }
        return delTipo;
    }

    /**
     * Indica si la clave de régimen es del tipo de trabajador. Sin tipo o sin régimen no hay nada
     * que revisar.
     */
    public static boolean regimenCorresponde(String tipoEmpleado, String claveRegimen) {
        if (tipoEmpleado == null || tipoEmpleado.trim().isEmpty() || claveRegimen == null) {
            return true;
        }
        return tipoEmpleado.trim().equalsIgnoreCase(ReglasNomina.tipoTrabajadorPorRegimen(claveRegimen));
    }

    /** Regímenes de contratación del tipo; el catálogo guarda la clave sin cero («2»). Sin tipo, todos. */
    public static List<RnGcNomTiporegimencontratacionTbl> regimenesContratacionDelTipo(
            List<RnGcNomTiporegimencontratacionTbl> regimenes, String tipoEmpleado) {
        List<RnGcNomTiporegimencontratacionTbl> delTipo = new ArrayList<>();
        for (RnGcNomTiporegimencontratacionTbl r : regimenes) {
            if (regimenContratacionCorresponde(tipoEmpleado, r.getCveTipoRegimenContratacion())) {
                delTipo.add(r);
            }
        }
        return delTipo;
    }

    /** Indica si la clave de régimen de contratación es del tipo. Sin tipo o sin clave, sí. */
    public static boolean regimenContratacionCorresponde(String tipoEmpleado, String claveRegimenContratacion) {
        return regimenCorresponde(tipoEmpleado, dosDigitos(claveRegimenContratacion));
    }

    /** Mensaje si el régimen de contratación no es del tipo; {@code null} si está bien. */
    public static String errorRegimenContratacion(String tipoEmpleado, String claveRegimenContratacion) {
        if (regimenContratacionCorresponde(tipoEmpleado, claveRegimenContratacion)) {
            return null;
        }
        return "El régimen de contratación " + claveRegimenContratacion.trim() + " no corresponde a un trabajador "
                + tipoEmpleado.trim() + ".";
    }

    /** Tipos de contrato que van con el régimen (o, sin régimen, con el tipo de trabajador). */
    public static List<RnGcNomTipocontratoTbl> contratosPermitidos(List<RnGcNomTipocontratoTbl> contratos,
            String tipoEmpleado, String claveRegimen) {
        List<RnGcNomTipocontratoTbl> permitidos = new ArrayList<>();
        for (RnGcNomTipocontratoTbl c : contratos) {
            if (errorContrato(tipoEmpleado, claveRegimen, c.getCveTipoContrato()) == null) {
                permitidos.add(c);
            }
        }
        return permitidos;
    }

    /**
     * Mensaje si el tipo de contrato no va con el régimen (NOM57 o NOM58); {@code null} si va o si
     * falta el contrato. Sin régimen, se revisa con el tipo: el asimilado no lleva contrato 01 a 08.
     */
    public static String errorContrato(String tipoEmpleado, String claveRegimen, String claveContrato) {
        if (claveContrato == null || claveContrato.trim().isEmpty()) {
            return null;
        }
        String contrato = claveContrato.trim();
        boolean laboral = ReglasNomina.llevaRegistroPatronal(contrato);
        String regimen = dosDigitos(claveRegimen);
        if (regimen == null) {
            if (laboral && esAsimilado(tipoEmpleado)) {
                return "NOM57: el contrato " + contrato + " es de relación de trabajo; un trabajador Asimilado lleva contrato 09, 10 o 99.";
            }
            return null;
        }
        boolean sueldos = "02".equals(regimen) || "03".equals(regimen) || "04".equals(regimen);
        if (laboral && !sueldos) {
            return "NOM57: con el contrato " + contrato + " el régimen debe ser 02, 03 o 04 (es " + regimen + ").";
        }
        if (!laboral && regimen.compareTo("05") < 0) {
            return "NOM58: con el contrato " + contrato + " el régimen debe estar entre 05 y 99 (es " + regimen + ").";
        }
        return null;
    }

    /** «2» → «02»; vacío o {@code null} → {@code null}. */
    private static String dosDigitos(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return null;
        }
        String c = clave.trim();
        return c.length() == 1 ? "0" + c : c;
    }
}
