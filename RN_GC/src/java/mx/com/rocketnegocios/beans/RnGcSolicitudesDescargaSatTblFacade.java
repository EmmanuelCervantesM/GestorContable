package mx.com.rocketnegocios.beans;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcSolicitudesDescargaSatTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

/**
 * CTR-06: acceso a las solicitudes de Descarga Masiva SAT.
 */
@Stateless
public class RnGcSolicitudesDescargaSatTblFacade extends AbstractFacade<RnGcSolicitudesDescargaSatTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcSolicitudesDescargaSatTblFacade() {
        super(RnGcSolicitudesDescargaSatTbl.class);
    }

    /**
     * Solicitudes visibles del usuario: las vencidas no se muestran, y las
     * Rechazadas o con Error dejan de mostrarse pasado el mismo plazo (E2).
     */
    public List<RnGcSolicitudesDescargaSatTbl> obtenerSolicitudesDeUsuario(RnGcUsuariosTbl usuario) {
        marcarVencidas(usuario);
        return filtrarVisibles(em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.findByUsuarioId", RnGcSolicitudesDescargaSatTbl.class)
                .setParameter("usuariosId", usuario)
                .getResultList(), new Date());
    }

    /**
     * E2: una solicitud Rechazada (5) o con Error (4) se sigue mostrando como
     * tal y deja de mostrarse cuando su fecha de solicitud supera
     * {@link RnGcSolicitudesDescargaSatTbl#HORAS_VIGENCIA_PAQUETES}, el mismo
     * plazo y la misma fecha que usa {@link #marcarVencidas} para las
     * Terminadas. No se cambia su estado ni se borra: el registro queda en la
     * BD como historial. Los demas estados no se filtran aqui.
     */
    static List<RnGcSolicitudesDescargaSatTbl> filtrarVisibles(List<RnGcSolicitudesDescargaSatTbl> solicitudes, Date ahora) {
        List<RnGcSolicitudesDescargaSatTbl> visibles = new ArrayList<>();
        if (solicitudes == null) {
            return visibles;
        }
        long limite = ahora.getTime() - RnGcSolicitudesDescargaSatTbl.HORAS_VIGENCIA_PAQUETES * 3600_000L;
        for (RnGcSolicitudesDescargaSatTbl solicitud : solicitudes) {
            Integer estado = solicitud.getEstadoSolicitud();
            boolean rechazadaOError = estado != null
                    && (estado == RnGcSolicitudesDescargaSatTbl.ESTADO_RECHAZADA || estado == RnGcSolicitudesDescargaSatTbl.ESTADO_ERROR);
            if (rechazadaOError && solicitud.getFechaSolicitud() != null && solicitud.getFechaSolicitud().getTime() < limite) {
                continue;
            }
            visibles.add(solicitud);
        }
        return visibles;
    }

    /** Solicitudes Aceptadas/En proceso que aun hay que verificar con el SAT. */
    public List<RnGcSolicitudesDescargaSatTbl> obtenerPendientesDeUsuario(RnGcUsuariosTbl usuario) {
        return em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.findPendientesByUsuarioId", RnGcSolicitudesDescargaSatTbl.class)
                .setParameter("usuariosId", usuario)
                .getResultList();
    }

    /** Solicitudes en estado final cuyo aviso aun no ha visto el usuario (banner CTR-03). */
    public List<RnGcSolicitudesDescargaSatTbl> obtenerAvisosDeUsuario(RnGcUsuariosTbl usuario) {
        // Una descarga ya vencida no debe avisarse como "lista".
        marcarVencidas(usuario);
        return em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.findAvisosByUsuarioId", RnGcSolicitudesDescargaSatTbl.class)
                .setParameter("usuariosId", usuario)
                .getResultList();
    }

    public int marcarAvisosVistos(RnGcUsuariosTbl usuario) {
        int actualizados = em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.marcarAvisosVistos")
                .setParameter("usuariosId", usuario)
                .executeUpdate();
        // El UPDATE masivo no pasa por la cache L2 de EclipseLink.
        em.getEntityManagerFactory().getCache().evict(RnGcSolicitudesDescargaSatTbl.class);
        return actualizados;
    }

    /** true si el usuario tiene solicitudes por verificar o avisos sin ver (aviso global en templateRN). */
    public boolean tienePendientesOAvisos(Integer usuarioId) {
        Long total = em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.countPendientesOAvisosByUsuarioId", Long.class)
                .setParameter("usuarioId", usuarioId)
                .getSingleResult();
        return total != null && total > 0;
    }

    /** true si el usuario tiene solicitudes Aceptadas/En proceso. */
    public boolean tienePendientes(Integer usuarioId) {
        Long total = em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.countPendientesByUsuarioId", Long.class)
                .setParameter("usuarioId", usuarioId)
                .getSingleResult();
        return total != null && total > 0;
    }

    /** Marca como vistos solo los avisos ya mostrados al usuario. */
    public int marcarAvisosVistos(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int actualizados = em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.marcarAvisosVistosPorId")
                .setParameter("ids", ids)
                .executeUpdate();
        // El UPDATE masivo no pasa por la cache L2 de EclipseLink.
        em.getEntityManagerFactory().getCache().evict(RnGcSolicitudesDescargaSatTbl.class);
        return actualizados;
    }

    /**
     * Pasa a Vencida (y da por visto su aviso) toda solicitud Terminada cuya
     * fecha de solicitud supera {@link RnGcSolicitudesDescargaSatTbl#HORAS_VIGENCIA_PAQUETES}.
     */
    public int marcarVencidas(RnGcUsuariosTbl usuario) {
        long ahora = System.currentTimeMillis();
        int actualizados = em.createNamedQuery("RnGcSolicitudesDescargaSatTbl.marcarVencidas")
                .setParameter("usuariosId", usuario)
                .setParameter("ahora", new Date(ahora))
                .setParameter("limite", new Date(ahora - RnGcSolicitudesDescargaSatTbl.HORAS_VIGENCIA_PAQUETES * 3600_000L))
                .executeUpdate();
        if (actualizados > 0) {
            // El UPDATE masivo no pasa por la cache L2 de EclipseLink.
            em.getEntityManagerFactory().getCache().evict(RnGcSolicitudesDescargaSatTbl.class);
        }
        return actualizados;
    }
}
