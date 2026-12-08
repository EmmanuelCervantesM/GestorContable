package mx.com.rocketnegocios.util;

import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

/**
 * Leyendas fijas del recibo de nómina (horas extras y adeudo). Cada cuenta puede cambiar su texto o
 * apagarlas en Usuarios > Editar. Mientras no capture texto, sale el sugerido; si la apaga, no sale.
 */
public final class LeyendasRecibo {

    /** Texto sugerido de la leyenda de horas extras. */
    public static final String SUGERIDA_HORAS_EXTRAS = "HORAS EXTRAS TRABAJADAS EN EL PERIODO: NINGUNA.";
    /** Texto sugerido de la leyenda de adeudo. */
    public static final String SUGERIDA_ADEUDO = "NO SE ME ADEUDAN HORAS EXTRAS, NI ALGÚN OTRA CANTIDAD POR CONCEPTO DE INGRESOS.";

    private LeyendasRecibo() {
    }

    /** Leyenda de horas extras que imprime la cuenta, o {@code null} si la apagó. */
    public static String horasExtras(RnGcUsuariosTbl cuenta) {
        if (cuenta == null) {
            return SUGERIDA_HORAS_EXTRAS;
        }
        return leyenda(cuenta.getMostrarLeyendaHorasExtras(), cuenta.getLeyendaHorasExtras(), SUGERIDA_HORAS_EXTRAS);
    }

    /** Leyenda de adeudo que imprime la cuenta, o {@code null} si la apagó. */
    public static String adeudo(RnGcUsuariosTbl cuenta) {
        if (cuenta == null) {
            return SUGERIDA_ADEUDO;
        }
        return leyenda(cuenta.getMostrarLeyendaAdeudo(), cuenta.getLeyendaAdeudo(), SUGERIDA_ADEUDO);
    }

    /** Texto que muestra el formulario: el capturado o, si no hay, el sugerido. */
    public static String textoParaEditar(String capturado, String sugerido) {
        return capturado == null || capturado.trim().isEmpty() ? sugerido : capturado;
    }

    private static String leyenda(Boolean mostrar, String texto, String sugerida) {
        if (Boolean.FALSE.equals(mostrar)) {
            return null;
        }
        return texto == null || texto.trim().isEmpty() ? sugerida : texto.trim();
    }
}
