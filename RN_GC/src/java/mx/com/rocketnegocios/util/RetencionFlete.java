package mx.com.rocketnegocios.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;

/**
 * Retenciones sugeridas al facturar un flete (producto marcado «Es flete»).
 *
 * <ul>
 * <li>IVA 4%: lo retiene la persona moral que recibe el servicio de autotransporte terrestre de bienes,
 * lo preste una persona física o una moral (art. 1-A, fr. II, inc. c) LIVA). Entre personas físicas no
 * hay retención. Tampoco con RFC genérico: al facturarle a un residente en el extranjero no se retiene, y el
 * público en general no es una persona moral identificada.</li>
 * <li>ISR 1.25%: además, cuando el transportista es persona física del RESICO (régimen 626 con RFC de 13
 * caracteres) y paga una persona moral (art. 113-J LISR). El 626 también existe para personas morales.</li>
 * </ul>
 *
 * <p>Solo se sugiere: el usuario puede quitar la retención o ponerla en 0, y nunca frena el timbrado.
 * Con ObjetoImp distinto de 02 el concepto no declara la retención de IVA (06, 07 y 08 solo la de ISR;
 * 01 ninguna).</p>
 */
public final class RetencionFlete {

    /** Valor de tipoImpuesto para retenciones (catálogo rn_gc_tipoimpuesto_tbl). */
    public static final String RETENCION = "Retención";
    public static final String ISR = "001";
    public static final String IVA = "002";
    public static final double TASA_IVA = 0.04;
    public static final double TASA_ISR_RESICO = 0.0125;
    private static final String REGIMEN_RESICO_PF = "626";

    private RetencionFlete() {
    }

    /** Una retención sugerida: impuesto (001 ISR, 002 IVA) y tasa como fracción. */
    public static final class Sugerencia {

        private final String impuesto;
        private final double tasa;

        Sugerencia(String impuesto, double tasa) {
            this.impuesto = impuesto;
            this.tasa = tasa;
        }

        public String getImpuesto() {
            return impuesto;
        }

        public double getTasa() {
            return tasa;
        }
    }

    /**
     * Retenciones que se sugieren para un concepto.
     *
     * @param esFlete si el producto está marcado como flete
     * @param tipoPersonaReceptor "Fisica" o "Moral" del cliente que paga; si falta, se deduce del RFC
     * @param rfcReceptor RFC del cliente (12 caracteres = persona moral)
     * @param regimenEmisor clave del régimen fiscal del emisor
     * @param rfcEmisor RFC del emisor (13 caracteres = persona física)
     * @param objetoImp clave de ObjetoImp del concepto; null se toma como 02
     */
    public static List<Sugerencia> sugerir(boolean esFlete, String tipoPersonaReceptor, String rfcReceptor,
            String regimenEmisor, String rfcEmisor, String objetoImp) {
        if (!esFlete || RfcGenerico.es(rfcReceptor) || !esPersonaMoral(tipoPersonaReceptor, rfcReceptor)) {
            return Collections.emptyList();
        }
        String objeto = objetoImp == null || objetoImp.trim().isEmpty() ? "02" : objetoImp.trim();
        List<Sugerencia> sugerencias = new ArrayList<>();
        if ("02".equals(objeto)) {
            sugerencias.add(new Sugerencia(IVA, TASA_IVA));
        }
        boolean declaraIsr = "02".equals(objeto) || "06".equals(objeto) || "07".equals(objeto) || "08".equals(objeto);
        boolean emisorPersonaFisica = rfcEmisor != null && rfcEmisor.trim().length() == 13;
        if (declaraIsr && emisorPersonaFisica
                && REGIMEN_RESICO_PF.equals(regimenEmisor == null ? null : regimenEmisor.trim())) {
            sugerencias.add(new Sugerencia(ISR, TASA_ISR_RESICO));
        }
        return sugerencias;
    }

    private static boolean esPersonaMoral(String tipoPersona, String rfc) {
        if (tipoPersona != null && !tipoPersona.trim().isEmpty()) {
            return "Moral".equalsIgnoreCase(tipoPersona.trim());
        }
        return rfc != null && rfc.trim().length() == 12;
    }

    /**
     * Pone las sugerencias en los slots de impuesto 2 a 4 que estén libres, sin tocar los ocupados ni
     * repetir una retención del mismo impuesto que el concepto ya traiga. El importe lo calcula la
     * pantalla con la base del concepto.
     *
     * @return cuántas sugerencias no cupieron
     */
    public static int aplicar(RnGcCfdisLineasTbl linea, List<Sugerencia> sugerencias) {
        int sinLugar = 0;
        for (Sugerencia s : sugerencias) {
            if (yaTieneRetencion(linea, s.getImpuesto())) {
                continue;
            }
            if (linea.getTipoImpuesto2() == null) {
                linea.setTipoImpuesto2(RETENCION);
                linea.setImpuesto2(s.getImpuesto());
                linea.setTipoFactor2("Tasa");
                linea.setTipoTasa2(s.getTasa());
            } else if (linea.getTipoImpuesto3() == null) {
                linea.setTipoImpuesto3(RETENCION);
                linea.setImpuesto3(s.getImpuesto());
                linea.setTipoFactor3("Tasa");
                linea.setTipoTasa3(s.getTasa());
            } else if (linea.getTipoImpuesto4() == null) {
                linea.setTipoImpuesto4(RETENCION);
                linea.setImpuesto4(s.getImpuesto());
                linea.setTipoFactor4("Tasa");
                linea.setTipoTasa4(s.getTasa());
            } else {
                sinLugar++;
            }
        }
        return sinLugar;
    }

    /**
     * Quita de los slots 2 a 4 las retenciones que coinciden con una sugerencia (Retención, Tasa, IVA 4% o
     * ISR 1.25%), para que no se queden al cambiar de producto en el mismo concepto.
     */
    public static void quitarSugeridas(RnGcCfdisLineasTbl l) {
        if (esSugerida(l.getTipoImpuesto2(), l.getImpuesto2(), l.getTipoFactor2(), l.getTipoTasa2())) {
            l.setTipoImpuesto2(null);
            l.setImpuesto2(null);
            l.setTipoFactor2(null);
            l.setTipoTasa2(null);
            l.setImporteImpuesto2(null);
        }
        if (esSugerida(l.getTipoImpuesto3(), l.getImpuesto3(), l.getTipoFactor3(), l.getTipoTasa3())) {
            l.setTipoImpuesto3(null);
            l.setImpuesto3(null);
            l.setTipoFactor3(null);
            l.setTipoTasa3(null);
            l.setImporteImpuesto3(null);
        }
        if (esSugerida(l.getTipoImpuesto4(), l.getImpuesto4(), l.getTipoFactor4(), l.getTipoTasa4())) {
            l.setTipoImpuesto4(null);
            l.setImpuesto4(null);
            l.setTipoFactor4(null);
            l.setTipoTasa4(null);
            l.setImporteImpuesto4(null);
        }
    }

    private static boolean esSugerida(String tipo, String impuesto, String factor, Double tasa) {
        if (!RETENCION.equals(tipo) || !"Tasa".equals(factor) || tasa == null) {
            return false;
        }
        return (IVA.equals(impuesto) && tasa == TASA_IVA) || (ISR.equals(impuesto) && tasa == TASA_ISR_RESICO);
    }

    private static boolean yaTieneRetencion(RnGcCfdisLineasTbl l, String impuesto) {
        return (RETENCION.equals(l.getTipoImpuesto()) && impuesto.equals(l.getImpuesto()))
                || (RETENCION.equals(l.getTipoImpuesto2()) && impuesto.equals(l.getImpuesto2()))
                || (RETENCION.equals(l.getTipoImpuesto3()) && impuesto.equals(l.getImpuesto3()))
                || (RETENCION.equals(l.getTipoImpuesto4()) && impuesto.equals(l.getImpuesto4()));
    }
}
