/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcNomTipohorasTbl;

/**
 *
 * @author LenovoZ40
 */
@Stateless
public class RnGcNomTipohorasTblFacade extends AbstractFacade<RnGcNomTipohorasTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcNomTipohorasTblFacade() {
        super(RnGcNomTipohorasTbl.class);
    }

    /** Tipo de horas por su clave del SAT (01, 02 o 03), o {@code null} si no está en el catálogo. */
    public RnGcNomTipohorasTbl obtenerXClave(String clave) {
        java.util.List<RnGcNomTipohorasTbl> tipos = em.createNamedQuery("RnGcNomTipohorasTbl.findByCveTipoHoras", RnGcNomTipohorasTbl.class)
                .setParameter("cveTipoHoras", clave)
                .setMaxResults(1)
                .getResultList();
        return tipos.isEmpty() ? null : tipos.get(0);
    }
    
}
