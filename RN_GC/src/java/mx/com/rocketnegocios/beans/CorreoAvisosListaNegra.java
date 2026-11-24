package mx.com.rocketnegocios.beans;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.Asynchronous;
import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcListaNegraAvisoTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;

/**
 * CTR-12: al terminar una revisión (carga del CSV, DOF o cruce con CFDI) manda un solo correo
 * resumen a cada usuario que recibió avisos nuevos. Los avisos ya van al contribuyente que
 * tiene al cliente o proveedor (el que factura) y a su despacho, cada uno con su renglón, así
 * que a cada uno le llega su propio resumen. No se guarda bitácora del envío (v2.36 preg. 7):
 * si un correo falla solo se registra en el log del servidor; los avisos siguen en pantalla.
 */
@Stateless
public class CorreoAvisosListaNegra {

    private static final Logger LOG = Logger.getLogger(CorreoAvisosListaNegra.class.getName());

    /** JVM option con la dirección base de la aplicación, p. ej. https://servidor/RN_GC. */
    public static final String PROPIEDAD_URL_BASE = "rn.gc.url.base";
    static final String RUTA_COMPARACION = "/faces/serv/rnGcListaNegraTbl/Comparacion.xhtml";
    static final String ASUNTO = "Avisos de listas negras del SAT";

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @EJB
    private ServicioCorreo servicioCorreo;

    /**
     * Manda los resúmenes de los avisos creados desde esa fecha. Corre en segundo plano y nunca
     * lanza excepción: un correo que no sale no debe tumbar la revisión que ya se guardó.
     */
    @Asynchronous
    public void enviarResumenes(Date desde) {
        try {
            List<RnGcListaNegraAvisoTbl> avisos = em.createQuery(
                    "SELECT a FROM RnGcListaNegraAvisoTbl a WHERE a.fechaAviso >= :desde ORDER BY a.idUsuario, a.fechaAviso, a.id",
                    RnGcListaNegraAvisoTbl.class).setParameter("desde", alSegundo(desde)).getResultList();
            Map<Integer, List<RnGcListaNegraAvisoTbl>> porUsuario = new LinkedHashMap<>();
            for (RnGcListaNegraAvisoTbl a : avisos) {
                porUsuario.computeIfAbsent(a.getIdUsuario(), k -> new ArrayList<>()).add(a);
            }
            if (porUsuario.isEmpty()) {
                return;
            }
            Map<Integer, String> correos = new HashMap<>();
            for (Object[] u : em.createQuery("SELECT u.id, u.email FROM RnGcUsuariosTbl u WHERE u.id IN :ids", Object[].class)
                    .setParameter("ids", new ArrayList<>(porUsuario.keySet())).getResultList()) {
                correos.put((Integer) u[0], (String) u[1]);
            }
            String liga = ligaComparacion(System.getProperty(PROPIEDAD_URL_BASE));
            for (Map.Entry<Integer, List<RnGcListaNegraAvisoTbl>> e : porUsuario.entrySet()) {
                String correo = correos.get(e.getKey());
                if (correo == null || correo.trim().isEmpty()) {
                    LOG.log(Level.INFO, "CTR-12: el usuario {0} no tiene correo; sus avisos quedan solo en pantalla.", e.getKey());
                    continue;
                }
                try {
                    servicioCorreo.enviar(correo.trim(), ASUNTO, armarResumen(e.getValue(), liga));
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "CTR-12: no se pudo mandar el resumen de avisos al usuario " + e.getKey(), ex);
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "CTR-12: no se pudieron armar los resúmenes de avisos", ex);
        }
    }

    /**
     * Correo a los administradores (perfil ADMINISTRADOR vigente) cuando una revisión
     * automática falló {@link ActualizadorListasNegras#MAX_INTENTOS} veces seguidas.
     */
    @Asynchronous
    public void avisarFalloAdministradores(RnGcListaNegraRevisionTbl r) {
        try {
            List<String> correos = em.createQuery("SELECT DISTINCT up.usuariosId.email FROM RnGcUsuariosPerfilesTbl up"
                    + " WHERE up.perfilesId.perfilNombre = 'ADMINISTRADOR' AND (up.fechaFinal IS NULL OR up.fechaFinal >= :hoy)"
                    + " AND up.usuariosId.email IS NOT NULL", String.class).setParameter("hoy", new Date()).getResultList();
            String texto = textoFallo(r);
            for (String correo : correos) {
                if (correo.trim().isEmpty()) {
                    continue;
                }
                try {
                    servicioCorreo.enviar(correo.trim(), ASUNTO_FALLO, texto);
                } catch (Exception ex) {
                    LOG.log(Level.WARNING, "CTR-12: no se pudo avisar del fallo a " + correo, ex);
                }
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "CTR-12: no se pudo avisar del fallo de " + r.getFuente(), ex);
        }
    }

    static final String ASUNTO_FALLO = "Falla en la actualización automática de listas negras";

    static String textoFallo(RnGcListaNegraRevisionTbl r) {
        return "La revisión automática de " + r.getFuente()
                + (r.getFecha() != null ? " del " + new SimpleDateFormat("dd/MM/yyyy").format(r.getFecha()) : "")
                + " falló " + r.getIntentos() + " veces seguidas y ya no se reintenta sola.\n\n"
                + "Último error: " + r.getMensaje() + "\n\n"
                + "Revísela en Catálogos > Listas Negras (administrar) > Actualización automática; el botón \"Revisar ahora\" la vuelve a intentar.";
    }

    /** fechaAviso es DATETIME (sin milisegundos): se compara desde el inicio del segundo. */
    static Date alSegundo(Date d) {
        return new Date(d.getTime() / 1000 * 1000);
    }

    /** Liga a la pantalla Comparación, o null si no se configuró la dirección base. */
    static String ligaComparacion(String base) {
        if (base == null || base.trim().isEmpty()) {
            return null;
        }
        String b = base.trim();
        while (b.endsWith("/")) {
            b = b.substring(0, b.length() - 1);
        }
        return b + RUTA_COMPARACION;
    }

    /** Texto del resumen de los avisos de un usuario: cambios en las listas y CFDI involucrados. */
    static String armarResumen(List<RnGcListaNegraAvisoTbl> avisos, String liga) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy");
        StringBuilder cambios = new StringBuilder();
        StringBuilder cfdi = new StringBuilder();
        for (RnGcListaNegraAvisoTbl a : avisos) {
            String quien = "- " + a.getRfc() + (a.getNombre() != null && !a.getNombre().trim().isEmpty() ? " " + a.getNombre().trim() : "");
            if (a.getIdCfdi() == null) {
                cambios.append(quien).append(" (").append(a.getTipoLista()).append("): ").append(cambio(a)).append('\n');
            } else {
                cfdi.append(quien).append(" (").append(a.getTipoLista()).append(", ").append(a.getEstadoNuevo()).append("): CFDI ")
                        .append("Emitido".equals(a.getRolCfdi()) ? "emitido" : "recibido")
                        .append(' ').append(a.getUuid());
                if (a.getFechaCfdi() != null) {
                    cfdi.append(" del ").append(f.format(a.getFechaCfdi()));
                }
                if ("En proceso".equals(a.getEstatusCfdi())) {
                    cfdi.append(", en proceso");
                }
                if ("ANTES".equals(a.getMomento())) {
                    cfdi.append(", hecho antes de la publicación");
                } else if ("DURANTE".equals(a.getMomento())) {
                    cfdi.append(", hecho cuando ya estaba publicado en la lista");
                }
                cfdi.append(".\n");
            }
        }
        StringBuilder t = new StringBuilder();
        t.append("Hay ").append(avisos.size()).append(avisos.size() == 1 ? " aviso nuevo" : " avisos nuevos")
                .append(" de las listas negras del SAT (69-B, 69-B Bis y 49 Bis fracción X) sobre sus clientes, proveedores o CFDI.\n");
        if (cambios.length() > 0) {
            t.append("\nCambios en las listas:\n").append(cambios);
        }
        if (cfdi.length() > 0) {
            t.append("\nCFDI con contribuyentes que están en una lista:\n").append(cfdi);
        }
        t.append(liga != null ? "\nRevíselos en: " + liga : "\nRevíselos en el sistema, en Listas negras > Comparación.");
        return t.toString();
    }

    private static String cambio(RnGcListaNegraAvisoTbl a) {
        boolean antes = a.getEstadoAnterior() != null && !a.getEstadoAnterior().trim().isEmpty();
        boolean despues = a.getEstadoNuevo() != null && !a.getEstadoNuevo().trim().isEmpty();
        if (!antes && despues) {
            return "entró a la lista como " + a.getEstadoNuevo() + ".";
        }
        if (antes && !despues) {
            return "ya no aparece en el listado del SAT (estaba como " + a.getEstadoAnterior() + ").";
        }
        return a.getEstadoAnterior() + " → " + a.getEstadoNuevo() + ".";
    }
}
