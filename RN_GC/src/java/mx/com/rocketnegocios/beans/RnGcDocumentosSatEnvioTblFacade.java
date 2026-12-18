package mx.com.rocketnegocios.beans;

import java.util.Date;
import java.util.List;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatEnvioTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

/** Acceso a la programación del envío de la Constancia y la Opinión por correo. */
@Stateless
public class RnGcDocumentosSatEnvioTblFacade extends AbstractFacade<RnGcDocumentosSatEnvioTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcDocumentosSatEnvioTblFacade() {
        super(RnGcDocumentosSatEnvioTbl.class);
    }

    /** Programación del usuario, o null si nunca la ha guardado. */
    public RnGcDocumentosSatEnvioTbl obtenerDeUsuario(Integer usuarioId) {
        List<RnGcDocumentosSatEnvioTbl> lista = em.createNamedQuery("RnGcDocumentosSatEnvioTbl.findByUsuarioId", RnGcDocumentosSatEnvioTbl.class)
                .setParameter("usuarioId", usuarioId)
                .setMaxResults(1)
                .getResultList();
        return lista.isEmpty() ? null : lista.get(0);
    }

    /** Programaciones encendidas, sin lote en curso, cuya fecha ya llegó; la más atrasada primero. */
    public List<RnGcDocumentosSatEnvioTbl> obtenerPorEnviar(Date ahora, int maximo) {
        return em.createNamedQuery("RnGcDocumentosSatEnvioTbl.findPorEnviar", RnGcDocumentosSatEnvioTbl.class)
                .setParameter("ahora", ahora)
                .setMaxResults(maximo)
                .getResultList();
    }

    /** Programaciones con documentos generándose. */
    public List<RnGcDocumentosSatEnvioTbl> obtenerEnCurso() {
        return em.createNamedQuery("RnGcDocumentosSatEnvioTbl.findEnCurso", RnGcDocumentosSatEnvioTbl.class)
                .getResultList();
    }

    /**
     * Crea o actualiza la programación con sus datos de auditoría.
     *
     * @param usuarioId dueño de la programación; también queda como autor del cambio
     */
    public RnGcDocumentosSatEnvioTbl guardar(RnGcDocumentosSatEnvioTbl envio, Integer usuarioId) {
        Date ahora = new Date();
        envio.setUltimaActualizacionPor(usuarioId);
        envio.setUltimaFechaActualizacion(ahora);
        if (envio.getId() == null) {
            envio.setUsuariosId(em.getReference(RnGcUsuariosTbl.class, usuarioId));
            envio.setCreadoPor(usuarioId);
            envio.setFechaCreacion(ahora);
            em.persist(envio);
            em.flush();
            return envio;
        }
        return em.merge(envio);
    }
}
