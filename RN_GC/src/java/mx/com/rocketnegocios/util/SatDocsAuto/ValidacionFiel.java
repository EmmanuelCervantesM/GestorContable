package mx.com.rocketnegocios.util.SatDocsAuto;

import mx.com.rocketnegocios.util.SatDescargaMasiva.DescargaMasivaSatException;
import mx.com.rocketnegocios.util.SatDescargaMasiva.FielSat;

/**
 * Revisa la e.firma guardada antes de abrir el portal del SAT. Una e.firma que
 * el portal va a rechazar deja el formulario de login en pantalla y agota todos
 * los reintentos; estos casos se conocen de antemano con el certificado, la
 * llave y la contraseña registrados. Una revocación solo la conoce el SAT.
 */
public final class ValidacionFiel {

    public static final String NO_ABRE = "La e.firma (FIEL) registrada no se puede abrir con la contraseña guardada."
            + " Es necesario cargarla de nuevo en Certificados.";
    public static final String NO_VIGENTE = "La e.firma (FIEL) registrada no está vigente."
            + " Es necesario cargar una vigente en Certificados.";
    public static final String DE_PRUEBA = "La e.firma (FIEL) registrada es de prueba y el portal del SAT solo acepta la real."
            + " Es necesario cargar la real en Certificados.";

    private ValidacionFiel() {
    }

    /** @return el motivo por el que el portal la rechazaría, o {@code null} si se puede usar */
    public static String error(byte[] certificado, byte[] llave, String contrasenia) {
        FielSat fiel;
        try {
            fiel = new FielSat(certificado, llave, contrasenia);
        } catch (DescargaMasivaSatException ex) {
            return NO_ABRE;
        }
        if (!fiel.isVigente()) {
            return NO_VIGENTE;
        }
        return fiel.isDePrueba() ? DE_PRUEBA : null;
    }
}
