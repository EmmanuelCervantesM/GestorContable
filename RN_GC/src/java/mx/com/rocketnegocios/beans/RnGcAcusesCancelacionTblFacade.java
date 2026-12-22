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

    /** El acuse más reciente del CFDI, o {@code null} si no tiene. */
    public RnGcAcusesCancelacionTbl obtenerPorCfdi(RnGcCfdisTbl cfdi) {
        if (cfdi == null || cfdi.getId() == null) {
            return null;
        }
        java.util.List<RnGcAcusesCancelacionTbl> acuses = em.createQuery(
                "SELECT a FROM RnGcAcusesCancelacionTbl a WHERE a.cfdiId.id = :cfdi ORDER BY a.fechaCreacion DESC, a.id DESC",
                RnGcAcusesCancelacionTbl.class)
                .setParameter("cfdi", cfdi.getId())
                .setMaxResults(1)
                .getResultList();
        return acuses.isEmpty() ? null : acuses.get(0);
    }

    /**
     * Guarda la solicitud de cancelación y su acuse en su propia transacción: si falla (por ejemplo, falta
     * la tabla), la cancelación ya registrada en el CFDI no se revierte. Si el SAT todavía no entrega el
     * acuse, {@code acuseXml} va en {@code null}: así no se pierden el motivo ni el folio, que el XML no
     * trae. Cuando llega, completa esa misma fila.
     */
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void guardar(RnGcCfdisTbl cfdi, String motivo, String folioSustitucion, String codigo,
            String numeroCertificado, String acuseXml, int usuarioId) {
        RnGcAcusesCancelacionTbl acuse = obtenerPorCfdi(cfdi);
        if (acuse == null || acuse.getAcuseXml() != null) {
            acuse = new RnGcAcusesCancelacionTbl();
            acuse.setCfdiId(em.getReference(RnGcCfdisTbl.class, cfdi.getId()));
            acuse.setMotivo("");
            acuse.setCreadoPor(usuarioId);
        }
        completar(acuse, motivo, folioSustitucion, codigo, numeroCertificado, acuseXml);
        acuse.setFechaCreacion(new Date());
        if (acuse.getId() == null) {
            em.persist(acuse);
        }
        em.flush();
    }

    /** Pasa los datos a la fila. Sin motivo es un acuse recuperado después: se conservan los de la solicitud. */
    static void completar(RnGcAcusesCancelacionTbl acuse, String motivo, String folioSustitucion, String codigo,
            String numeroCertificado, String acuseXml) {
        if (motivo != null && !motivo.isEmpty()) {
            acuse.setMotivo(motivo);
            acuse.setFolioSustitucion(folioSustitucion == null || folioSustitucion.isEmpty() ? null : folioSustitucion);
            acuse.setNumeroCertificado(numeroCertificado);
        }
        if (codigo != null) {
            acuse.setCodigo(codigo);
        }
        if (acuseXml != null) {
            acuse.setAcuseXml(acuseXml.getBytes(StandardCharsets.UTF_8));
        }
    }
}
