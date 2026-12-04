/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import java.util.List;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomTrabajadorCfdisTbl;

/**
 *
 * @author LenovoZ40
 */
@Stateless
public class RnGcNomTrabajadorCfdisTblFacade extends AbstractFacade<RnGcNomTrabajadorCfdisTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcNomTrabajadorCfdisTblFacade() {
        super(RnGcNomTrabajadorCfdisTbl.class);
    }

    public RnGcNomTrabajadorCfdisTbl refreshFromDB(RnGcNomTrabajadorCfdisTbl trabajadorCfdi) {
        RnGcNomTrabajadorCfdisTbl trabajadorCfdiLocal = null;
        trabajadorCfdiLocal = em.merge(trabajadorCfdi);
        return trabajadorCfdiLocal;
    }

    public RnGcNomTrabajadorCfdisTbl obtenerXSoliTrabajdor(RnGcNomSolicitudTrabajadorTbl soliTrabajador) {
        RnGcNomTrabajadorCfdisTbl trabajadorCfdi = new RnGcNomTrabajadorCfdisTbl();
        try {
            trabajadorCfdi = em.createNamedQuery("RnGcNomTrabajadorCfdisTbl.findBysolicitudTrabajdorId", RnGcNomTrabajadorCfdisTbl.class)
                    .setParameter("solicitudTrabajdorId", soliTrabajador)
                    .getSingleResult();
        } catch (NoResultException ex) {
            System.out.println("No se encontraron cfdi del trabajador");
        }
        return trabajadorCfdi;
    }

    /**
     * CFDI más reciente del recibo, buscado por el id del recibo. La consulta compara el id (no la
     * entidad): la consulta con nombre espera el recibo completo y fallaba con un {@code int}.
     */
    public RnGcNomTrabajadorCfdisTbl obtenerXSoliTrabajdorId(int soliTrabajadorID) {
        try {
            List<RnGcNomTrabajadorCfdisTbl> ligas = ligasPorIdRecibo(em, soliTrabajadorID).getResultList();
            if (ligas.isEmpty()) {
                System.out.println("No se encontraron CFDI para la solicitud: " + soliTrabajadorID);
                return null;
            }
            return ligas.get(0);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Consulta de {@link #obtenerXSoliTrabajdorId}; su parámetro {@code id} es el id del recibo. */
    static final String JPQL_LIGA_POR_ID_RECIBO
            = "SELECT r FROM RnGcNomTrabajadorCfdisTbl r WHERE r.solicitudTrabajdorId.id = :id ORDER BY r.id DESC";

    /** La liga más reciente del recibo con ese id. */
    static TypedQuery<RnGcNomTrabajadorCfdisTbl> ligasPorIdRecibo(EntityManager em, int idRecibo) {
        return em.createQuery(JPQL_LIGA_POR_ID_RECIBO, RnGcNomTrabajadorCfdisTbl.class)
                .setParameter("id", idRecibo)
                .setMaxResults(1);
    }

}
