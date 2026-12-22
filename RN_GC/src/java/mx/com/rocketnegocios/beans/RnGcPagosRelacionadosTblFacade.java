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
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcPagosRelacionadosTbl;

/**
 *
 * @author Developer1
 */
@Stateless
public class RnGcPagosRelacionadosTblFacade extends AbstractFacade<RnGcPagosRelacionadosTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcPagosRelacionadosTblFacade() {
        super(RnGcPagosRelacionadosTbl.class);
    }
    
    public List<RnGcPagosRelacionadosTbl> obtenerPagosRelacionado(RnGcCfdisTbl cfdisId) {
        List<RnGcPagosRelacionadosTbl> listaPagosRelacionados = null;
        try {
            listaPagosRelacionados = em.createNamedQuery("RnGcPagosRelacionadosTbl.findByCfdisId", RnGcPagosRelacionadosTbl.class)
                    .setParameter("cfdisId", cfdisId)
                    .getResultList();
        } catch(NoResultException ex) {
            System.out.println("No hay pagos relacionados: " + ex.getMessage());
        }
        return listaPagosRelacionados;
    }
    
/**
     * Si otro pago sustituye a {@code uuidPago} y también cubre esa factura. Al timbrar el sustituto el saldo
     * ya se calculó sin el pago anterior, así que al cancelarlo no se regresa otra vez.
     */
    public boolean saldoTomadoPorSustituto(String uuidPago, String uuidFactura) {
        return em.createQuery("SELECT COUNT(p) FROM RnGcPagosRelacionadosTbl p, RnGcDocumentosRelacionadosTbl d"
                + " WHERE d.cfdisId = p.cfdisId AND d.idDocumento = :pago AND p.idDocumento = :factura"
                + " AND p.cfdisId.tipoComprobante = 'P' AND (p.cfdisId.uuid IS NOT NULL OR p.cfdisId.estatus = :sinRespuesta)", Long.class)
                .setParameter("sinRespuesta", mx.com.rocketnegocios.util.TimbradoUtil.SIN_RESPUESTA)
                .setParameter("pago", uuidPago)
                .setParameter("factura", uuidFactura)
                .getSingleResult() > 0;
    }
}
