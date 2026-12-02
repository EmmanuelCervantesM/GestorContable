package mx.com.rocketnegocios.util.listanegra;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;

/**
 * CTR-12.2: otro episodio del mismo RFC en el listado 69-B que sigue en Presunto o Definitivo
 * (sin desvirtuación ni sentencia). Se guarda como texto en
 * {@link RnGcListaNegraTbl#getEpisodiosAbiertos()}: un renglón por episodio con el número del
 * renglón en el CSV («No»), la situación, la etapa, el oficio del SAT y el oficio y la fecha del
 * DOF de esa etapa, separados por tabulador. Con el oficio y la fecha del DOF se arma la liga
 * ({@code ListaNegraService.enlace}).
 */
public final class EpisodioAbierto implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final String SEPARADOR = "\t";

    private final String no;
    private final String situacion;
    private final String etapa;
    private final String oficioSat;
    private final String oficioDof;
    private final String fechaDof;

    public EpisodioAbierto(String no, String situacion, String etapa, String oficioSat, String oficioDof, String fechaDof) {
        this.no = limpio(no);
        this.situacion = limpio(situacion);
        this.etapa = limpio(etapa);
        this.oficioSat = limpio(oficioSat);
        this.oficioDof = limpio(oficioDof);
        this.fechaDof = limpio(fechaDof);
    }

    /**
     * El episodio abierto de un renglón del CSV, o {@code null} si ya no está abierto (su
     * situación no es Presunto ni Definitivo). Un Definitivo toma los datos de su etapa
     * definitiva; un Presunto, los de la presunción.
     */
    public static EpisodioAbierto de(String no, RnGcListaNegraTbl ln) {
        String situacion = ln.getSituacionContribuyente();
        String color = SemaforoListaNegra.color(situacion);
        if (SemaforoListaNegra.ROJO.equals(color)) {
            return new EpisodioAbierto(no, situacion, "Definitivo", ln.getNumeroFechaOficioGlobalDefinitivoSAT(),
                    ln.getNumeroFechaOficioGlobalDefinitivoDOF(), ln.getPublicacionDOFdefinitivos());
        }
        if (SemaforoListaNegra.AMBAR.equals(color)) {
            return new EpisodioAbierto(no, situacion, "Presunción", ln.getNumeroFechaOficioGlobalPresuncionSAT(),
                    ln.getNumeroFechaOficioGlobalPresuncionDOF(), ln.getPublicacionDOFpresuntos());
        }
        return null;
    }

    /** Texto para guardar en la columna; {@code null} si no hay episodios. */
    public static String aTexto(List<EpisodioAbierto> episodios) {
        if (episodios == null || episodios.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (EpisodioAbierto e : episodios) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(String.join(SEPARADOR, e.no, e.situacion, e.etapa, e.oficioSat, e.oficioDof, e.fechaDof));
        }
        return sb.toString();
    }

    /** Lee el texto guardado; lista vacía si es {@code null} o está vacío. */
    public static List<EpisodioAbierto> deTexto(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<EpisodioAbierto> episodios = new ArrayList<>();
        for (String renglon : texto.split("\n")) {
            if (renglon.trim().isEmpty()) {
                continue;
            }
            String[] c = renglon.split(SEPARADOR, -1);
            episodios.add(new EpisodioAbierto(campo(c, 0), campo(c, 1), campo(c, 2), campo(c, 3), campo(c, 4), campo(c, 5)));
        }
        return episodios;
    }

    /**
     * El aviso que se muestra junto al registro: «Tiene 2 episodios abiertos: Definitivo (oficio
     * 500-05-2022-5921) y Presunto (oficio 500-05-2021-26189)». Vacío si no hay.
     */
    public static String aviso(List<EpisodioAbierto> episodios) {
        if (episodios == null || episodios.isEmpty()) {
            return "";
        }
        List<String> partes = new ArrayList<>();
        for (EpisodioAbierto e : episodios) {
            partes.add(e.situacion + (e.getOficio().isEmpty() ? "" : " (oficio " + e.getOficio() + ")"));
        }
        String lista;
        if (partes.size() == 1) {
            lista = partes.get(0);
        } else {
            lista = String.join(", ", partes.subList(0, partes.size() - 1)) + " y " + partes.get(partes.size() - 1);
        }
        return episodios.size() == 1
                ? "Tiene 1 episodio abierto: " + lista
                : "Tiene " + episodios.size() + " episodios abiertos: " + lista;
    }

    /** Número del renglón en el CSV del SAT (columna «No»). */
    public String getNo() {
        return no;
    }

    public String getSituacion() {
        return situacion;
    }

    /** Etapa de la liga al DOF: «Definitivo» o «Presunción». */
    public String getEtapa() {
        return etapa;
    }

    /** Número del oficio del SAT de la etapa, sin la fecha («500-05-2022-5921»). */
    public String getOficio() {
        String n = DofParser.numeroOficio(oficioSat.isEmpty() ? oficioDof : oficioSat);
        return n == null ? "" : n;
    }

    /** Campo del oficio publicado en el DOF, tal como viene en el CSV. */
    public String getOficioDof() {
        return oficioDof;
    }

    /** Fecha de publicación en el DOF (dd/mm/aaaa); vacía si no se publicó. */
    public String getFechaDof() {
        return fechaDof;
    }

    private static String campo(String[] c, int i) {
        return i < c.length ? c[i] : "";
    }

    private static String limpio(String x) {
        return x == null ? "" : x.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }
}
