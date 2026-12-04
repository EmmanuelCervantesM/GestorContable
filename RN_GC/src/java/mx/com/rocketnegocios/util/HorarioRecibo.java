package mx.com.rocketnegocios.util;

import java.util.Arrays;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

/**
 * Horario de trabajo que se imprime en el recibo de nómina como «HORARIO DE TRABAJO: …». Lo captura
 * cada cuenta, uno para sueldos y otro para asimilados, porque cambia de un patrón a otro. Si no se
 * capturó, la línea no se imprime.
 */
public final class HorarioRecibo {

    /** Tipo de régimen del SAT (c_TipoRegimen) de sueldos y salarios. */
    private static final String SUELDOS = "02";
    /** Tipos de régimen del SAT de asimilados a salarios. */
    private static final List<String> ASIMILADOS = Arrays.asList("05", "06", "07", "08", "09", "10", "11");

    private HorarioRecibo() {
    }

    /** El horario de la cuenta que le toca al trabajador, o {@code null} si no lleva. */
    public static String de(RnGcUsuariosTbl cuenta, RnGcTrabajadoresTbl trabajador) {
        if (cuenta == null || trabajador == null || trabajador.getTipoPersona() == null) {
            return null;
        }
        String regimen = trabajador.getTipoPersona().trim();
        if (SUELDOS.equals(regimen)) {
            return limpio(cuenta.getHorarioSueldos());
        }
        if (ASIMILADOS.contains(regimen)) {
            return limpio(cuenta.getHorarioAsimilados());
        }
        return null;
    }

    private static String limpio(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        return texto.trim();
    }
}
