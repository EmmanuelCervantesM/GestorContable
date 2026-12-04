package mx.com.rocketnegocios.beans;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;

/** Guarda el acuse de cancelación del SAT ligado a su CFDI. */
@Stateless
public class RnGcAcusesCancelacionTblFacade extends AbstractFacade<RnGcAcusesCancelacionTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcAcusesCancelacionTblFacade() {
        super(RnGcAcusesCancelacionTbl.class);
    }

    /**
     * Guarda el acuse en su propia transacción: si falla (por ejemplo, falta la
     * tabla), la cancelación ya registrada en el CFDI no se revierte.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void guardar(RnGcCfdisTbl cfdi, String motivo, String folioSustitucion, String codigo,
            String acuseXml, int usuarioId) {
        RnGcAcusesCancelacionTbl acuse = new RnGcAcusesCancelacionTbl();
        acuse.setCfdiId(em.getReference(RnGcCfdisTbl.class, cfdi.getId()));
        acuse.setMotivo(motivo);
        acuse.setFolioSustitucion(folioSustitucion == null || folioSustitucion.isEmpty() ? null : folioSustitucion);
        acuse.setCodigo(codigo);
        acuse.setAcuseXml(acuseXml.getBytes(StandardCharsets.UTF_8));
        acuse.setCreadoPor(usuarioId);
        acuse.setFechaCreacion(new Date());
        em.persist(acuse);
        em.flush();
    }
}
