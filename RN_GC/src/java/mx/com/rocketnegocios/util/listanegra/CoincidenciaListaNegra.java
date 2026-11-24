package mx.com.rocketnegocios.util.listanegra;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;

/**
 * CTR-12: un RFC encontrado en una lista negra, listo para mostrar: semáforo, lista,
 * estado y las referencias del DOF de cuándo entró y cuándo salió.
 */
public class CoincidenciaListaNegra implements Serializable {

    private static final long serialVersionUID = 1L;

    private final RnGcListaNegraTbl registro;
    private final EnlaceDof entrada;
    private final EnlaceDof salida;
    private Integer idPersona;
    private String tipoPersona;
    private String nombrePersona;

    public CoincidenciaListaNegra(RnGcListaNegraTbl registro, EnlaceDof entrada, EnlaceDof salida) {
        this.registro = registro;
        this.entrada = entrada;
        this.salida = salida;
    }

    public RnGcListaNegraTbl getRegistro() {
        return registro;
    }

    public String getRfc() {
        return registro.getRfc();
    }

    public String getNombreContribuyente() {
        return registro.getNombreContribuyente();
    }

    public String getLista() {
        return registro.getIdTipoLista() != null ? registro.getIdTipoLista().getTipoLista() : null;
    }

    public String getSituacion() {
        return registro.getSituacionContribuyente();
    }

    /** rojo, ambar, verde o gris. */
    public String getColor() {
        String c = SemaforoListaNegra.color(registro.getSituacionContribuyente());
        return c == null ? SemaforoListaNegra.GRIS : c;
    }

    /**
     * "No aparece en el listado del SAT desde dd/mm/aaaa" si el RFC dejó de venir en el
     * listado completo del SAT; null si sí aparece. Sigue vigente para el cruce y el bloqueo.
     */
    public String getNoAparece() {
        return textoNoAparece(registro.getNoApareceDesde());
    }

    /** Texto de la marca "no aparece" para esa fecha (hora de la Ciudad de México); null sin fecha. */
    public static String textoNoAparece(Date desde) {
        if (desde == null) {
            return null;
        }
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy");
        f.setTimeZone(TimeZone.getTimeZone("America/Mexico_City"));
        return "No aparece en el listado del SAT desde " + f.format(desde);
    }

    public boolean isVigente() {
        return SemaforoListaNegra.vigente(registro.getSituacionContribuyente());
    }

    public EnlaceDof getEntrada() {
        return entrada;
    }

    public EnlaceDof getSalida() {
        return salida;
    }

    /**
     * Cuando la entrada aún no sale en el DOF: "Presunción: publicado por el SAT el 05/10/2026,
     * oficio 500-05-...; pendiente en el DOF". Null si no hay publicación del SAT.
     */
    public String getEntradaSat() {
        String etapa = "Presunción";
        String oficio = registro.getNumeroFechaOficioGlobalPresuncionSAT();
        String fecha = registro.getPublicacionSATpresuntos();
        if (oficio == null || oficio.trim().isEmpty()) {
            etapa = "Definitivo";
            oficio = registro.getNumeroFechaOficioGlobalDefinitivoSAT();
            fecha = registro.getPublicacionSATdefinitivos();
        }
        if (oficio == null || oficio.trim().isEmpty()) {
            return null;
        }
        String numero = DofParser.numeroOficio(oficio);
        return etapa + ": publicado por el SAT" + (fecha == null || fecha.trim().isEmpty() ? "" : " el " + fecha.trim())
                + (numero.isEmpty() ? "" : ", oficio " + numero) + "; pendiente en el DOF";
    }

    public Integer getIdPersona() {
        return idPersona;
    }

    public String getTipoPersona() {
        return tipoPersona;
    }

    public String getNombrePersona() {
        return nombrePersona;
    }

    public CoincidenciaListaNegra conPersona(Integer idPersona, String tipoPersona, String nombrePersona) {
        this.idPersona = idPersona;
        this.tipoPersona = tipoPersona;
        this.nombrePersona = nombrePersona;
        return this;
    }
}
