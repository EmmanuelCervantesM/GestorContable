package mx.com.rocketnegocios.util.listanegra;

import java.text.Normalizer;

/**
 * CTR-12: semáforo, igual para las tres listas:
 * Rojo = Definitivo, Ambar = Presunto, Verde = Desvirtuado, Gris = Sentencia Favorable.
 * En el artículo 69 la situación es el supuesto: «FIRMES», «EXIGIBLES», «NO LOCALIZADOS» y
 * «SENTENCIAS» (condenatorias) son rojo; «Sentencia Favorable» del 69-B sigue en gris.
 */
public final class SemaforoListaNegra {

    public static final String ROJO = "rojo";
    public static final String AMBAR = "ambar";
    public static final String VERDE = "verde";
    public static final String GRIS = "gris";
    /** Supuestos del artículo 69 (normalizados): todos son alerta vigente. */
    private static final java.util.List<String> SUPUESTOS_69 =
            java.util.Arrays.asList("firmes", "exigibles", "no localizados", "sentencias");

    private SemaforoListaNegra() {
    }

    /** Color para un valor de "situacionContribuyente"; null si el valor no se reconoce. */
    public static String color(String situacion) {
        String s = normalizar(situacion);
        if (s.startsWith("definitiv") || SUPUESTOS_69.contains(s)) {
            return ROJO;
        }
        if (s.startsWith("presunt")) {
            return AMBAR;
        }
        if (s.startsWith("desvirtu")) {
            return VERDE;
        }
        if (s.startsWith("sentencia")) {
            return GRIS;
        }
        return null;
    }

    /** True mientras el contribuyente sigue en la lista (rojo o ámbar). */
    public static boolean vigente(String situacion) {
        String c = color(situacion);
        return ROJO.equals(c) || AMBAR.equals(c);
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinAcentos.trim().replaceAll("\\s+", " ").toLowerCase();
    }
}
