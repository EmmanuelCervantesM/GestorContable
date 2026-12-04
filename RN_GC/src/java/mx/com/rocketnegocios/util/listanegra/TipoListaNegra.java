package mx.com.rocketnegocios.util.listanegra;

/**
 * CTR-12: las listas negras que maneja el sistema. La etiqueta es lo que se guarda en
 * rn_gc_tipoListaNegra_tbl.tipoLista.
 */
public enum TipoListaNegra {

    LISTA_69B("69-B", 20, 1, true,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGAFF/Listado_completo_69-B.csv"),
    LISTA_69B_BIS("69-B Bis", 12, 1, true,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGGC/Listado_69_B_Bis_Completo.csv"),
    LISTA_49BIS_X("49 Bis X", 0, 1, true, null),
    /**
     * Artículo 69 del CFF, supuesto de créditos fiscales firmes. Es una alerta: al timbrar a mano
     * solo avisa, aunque sea el RFC de la cuenta; el proceso automático sí bloquea.
     */
    LISTA_69_FIRMES("69 Créditos firmes", 6, 0, false,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/Firmes.csv"),
    /** Artículo 69 del CFF, créditos exigibles; mismo formato y regla que créditos firmes. */
    LISTA_69_EXIGIBLES("69 Créditos exigibles", 6, 0, false,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/Exigibles.csv"),
    /** Artículo 69 del CFF, no localizados; mismo formato y regla que créditos firmes. */
    LISTA_69_NO_LOCALIZADOS("69 No localizados", 6, 0, false,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/No_localizados.csv"),
    /** Artículo 69 del CFF, sentencias condenatorias por delito fiscal; mismo formato y regla que créditos firmes. */
    LISTA_69_SENTENCIAS("69 Sentencias", 6, 0, false,
            "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/Sentencias.csv");

    private final String etiqueta;
    private final int columnasCsv;
    private final int columnaRfc;
    private final boolean bloqueaCuentaEnManual;
    private final String urlCsv;

    TipoListaNegra(String etiqueta, int columnasCsv, int columnaRfc, boolean bloqueaCuentaEnManual, String urlCsv) {
        this.etiqueta = etiqueta;
        this.columnasCsv = columnasCsv;
        this.columnaRfc = columnaRfc;
        this.bloqueaCuentaEnManual = bloqueaCuentaEnManual;
        this.urlCsv = urlCsv;
    }

    /** Columna del CSV del SAT que trae el RFC (los del 69-B traen antes la columna «No»). */
    public int getColumnaRfc() {
        return columnaRfc;
    }

    /**
     * True si el RFC de la cuenta en esta lista (vigente) impide timbrar también a mano. Las del
     * artículo 69 son alertas: a mano solo avisan.
     */
    public boolean isBloqueaCuentaEnManual() {
        return bloqueaCuentaEnManual;
    }

    /** Liga fija del listado completo que publica el SAT en datos abiertos (null = no tiene CSV). */
    public String getUrlCsv() {
        return urlCsv;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Número de columnas del CSV del SAT de esta lista (0 = no tiene CSV). */
    public int getColumnasCsv() {
        return columnasCsv;
    }

    public static TipoListaNegra porEtiqueta(String etiqueta) {
        if (etiqueta == null) {
            return null;
        }
        for (TipoListaNegra t : values()) {
            if (t.etiqueta.equalsIgnoreCase(etiqueta.trim())) {
                return t;
            }
        }
        return null;
    }
}
