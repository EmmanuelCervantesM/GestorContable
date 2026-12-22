/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosLocalesTbl;
import mx.com.rocketnegocios.entities.RnGcTipofactorTbl;
import mx.com.rocketnegocios.entities.RnGcTipoimpuestoTbl;

/**
 *
 * @author Developer1
 */
@Stateless
public class RnGcImpuestosCfdisTblFacade extends AbstractFacade<RnGcImpuestosCfdisTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcImpuestosCfdisTblFacade() {
        super(RnGcImpuestosCfdisTbl.class);
    }
    
    public RnGcImpuestosCfdisTbl refreshFromDB(RnGcImpuestosCfdisTbl impuestoCfdis) {
        RnGcImpuestosCfdisTbl impCfdis = null;
        impCfdis = em.merge(impuestoCfdis);
        System.out.println("impCfdis: " + impCfdis);
        return impCfdis;
    }
    
    public List<RnGcImpuestosCfdisTbl> listaImpuestosCfdis(RnGcCfdisLineasTbl lineaId) {
        System.out.println("lineaId: " + lineaId);
        List<RnGcImpuestosCfdisTbl> listaImpuestos = null;
        try {
            listaImpuestos = em.createNamedQuery("RnGcImpuestosCfdisTbl.findByCfdiLinea", RnGcImpuestosCfdisTbl.class)
                    .setParameter("cfdisLineasId", lineaId)
                    .getResultList();
            System.out.println("");
        } catch (NoResultException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
        return listaImpuestos;
    }

    /** Impuestos locales de todos los conceptos del CFDI. */
    public List<RnGcImpuestosCfdisTbl> deCfdi(RnGcCfdisTbl cfdi) {
        List<RnGcImpuestosCfdisTbl> impuestos = em.createQuery("SELECT r FROM RnGcImpuestosCfdisTbl r"
                + " WHERE r.cfdisLineasId.cfdisId = :cfdi ORDER BY r.id", RnGcImpuestosCfdisTbl.class)
                .setParameter("cfdi", cfdi)
                .getResultList();
        for (RnGcImpuestosCfdisTbl impuesto : impuestos) {
            impuesto.ligarA(impuesto.getCfdisLineasId());
        }
        return impuestos;
    }

    /**
     * Deja guardados con el CFDI solo los impuestos capturados; sus conceptos ya deben estar guardados. Se
     * guardan copias, para que un reintento tras un fallo parta de la misma captura.
     */
    public void reemplazar(RnGcCfdisTbl cfdi, List<RnGcImpuestosCfdisTbl> capturados, int usuario) {
        for (RnGcImpuestosCfdisTbl anterior : deCfdi(cfdi)) {
            em.remove(anterior);
        }
        for (RnGcImpuestosCfdisTbl capturado : capturados) {
            RnGcImpuestosCfdisTbl nuevo = new RnGcImpuestosCfdisTbl(null, usuario, new Date(), usuario, new Date());
            nuevo.setImporte(capturado.getImporte());
            nuevo.setCfdisLineasId(em.find(RnGcCfdisLineasTbl.class, capturado.getCfdisLineasId().getId()));
            nuevo.setImpuestosLocalesId(delCatalogo(capturado.getImpuestosLocalesId(), usuario));
            em.persist(nuevo);
        }
    }

    /** El impuesto del catálogo del usuario con esos datos. Si no está, se agrega: el de otro CFDI no se modifica. */
    private RnGcImpuestosLocalesTbl delCatalogo(RnGcImpuestosLocalesTbl capturado, int usuario) {
        RnGcImpuestosLocalesTbl elegido = capturado.getId() == null ? null : em.find(RnGcImpuestosLocalesTbl.class, capturado.getId());
        if (elegido != null && mismosDatos(elegido, capturado)) {
            return elegido;
        }
        for (RnGcImpuestosLocalesTbl propio : em.createNamedQuery("RnGcImpuestosLocalesTbl.findByCreadoPor", RnGcImpuestosLocalesTbl.class)
                .setParameter("creadoPor", usuario).getResultList()) {
            if (mismosDatos(propio, capturado)) {
                return propio;
            }
        }
        RnGcImpuestosLocalesTbl nuevo = new RnGcImpuestosLocalesTbl(null, usuario, new Date(), usuario, new Date());
        nuevo.setNombreImpuesto(capturado.getNombreImpuesto());
        nuevo.setTasaCuota(capturado.getTasaCuota());
        nuevo.setTipoimpuestoId(em.find(RnGcTipoimpuestoTbl.class, capturado.getTipoimpuestoId().getId()));
        nuevo.setTipofactorId(em.find(RnGcTipofactorTbl.class, capturado.getTipofactorId().getId()));
        em.persist(nuevo);
        return nuevo;
    }

    static boolean mismosDatos(RnGcImpuestosLocalesTbl a, RnGcImpuestosLocalesTbl b) {
        return Objects.equals(a.getNombreImpuesto(), b.getNombreImpuesto())
                && Objects.equals(a.getTasaCuota(), b.getTasaCuota())
                && Objects.equals(a.getTipoimpuestoId(), b.getTipoimpuestoId())
                && Objects.equals(a.getTipofactorId(), b.getTipofactorId());
    }

    /**
     * Completa un impuesto leído de un XML: el del catálogo con el mismo nombre, tipo y tasa o, si no está, uno
     * nuevo que se guarda junto con la factura.
     */
    public RnGcImpuestosLocalesTbl completar(RnGcImpuestosLocalesTbl leido, String tasaXml, int usuario) {
        String tipo = leido.getTipoimpuestoId().getTipoImpuesto();
        for (RnGcImpuestosLocalesTbl propio : em.createNamedQuery("RnGcImpuestosLocalesTbl.findByCreadoPor", RnGcImpuestosLocalesTbl.class)
                .setParameter("creadoPor", usuario).getResultList()) {
            if (leido.getNombreImpuesto().equals(propio.getNombreImpuesto()) && tipo.equals(propio.getTipoimpuestoId().getTipoImpuesto())
                    && tasaXml.equals(RnGcImpuestosLocalesTbl.tasaEnPorcentaje(propio.getTasaCuota()))) {
                return propio;
            }
        }
        leido.setTipoimpuestoId(em.createQuery("SELECT t FROM RnGcTipoimpuestoTbl t WHERE t.tipoImpuesto = :tipo ORDER BY t.id",
                RnGcTipoimpuestoTbl.class).setParameter("tipo", tipo).setMaxResults(1).getSingleResult());
        leido.setTipofactorId(em.createQuery("SELECT f FROM RnGcTipofactorTbl f WHERE f.ctipoFactor = 'Tasa' ORDER BY f.id",
                RnGcTipofactorTbl.class).setMaxResults(1).getSingleResult());
        return leido;
    }
    
}
