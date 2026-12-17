/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import javax.annotation.security.PermitAll;
import java.util.List;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import mx.com.rocketnegocios.entities.RnGcPolizaHeaderTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
///////////////Polizas//////
import mx.com.rocketnegocios.entities.RnGcPolizaLineasTbl;
import java.util.Date; 
import java.util.HashMap;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcCatalogoCuentasTbl;
import mx.com.rocketnegocios.entities.RnGcMonedasTbl;
import mx.com.rocketnegocios.entities.RnGcPeriodosTbl;
import mx.com.rocketnegocios.entities.RnGcTipoPoliza;

import javax.persistence.LockModeType;


/**
 *
 * @author Consultor
 */
@Stateless
@PermitAll
public class RnGcPolizaHeaderTblFacade extends AbstractFacade<RnGcPolizaHeaderTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcPolizaHeaderTblFacade() {
        super(RnGcPolizaHeaderTbl.class);
    }
    
    public RnGcPolizaHeaderTbl refreshFromDB(RnGcPolizaHeaderTbl poliza) {
        RnGcPolizaHeaderTbl polizaH = null;
        polizaH = em.merge(poliza);
        return polizaH;
    }
    
     public List<RnGcPolizaHeaderTbl> obtenerListaPolizas(RnGcUsuariosTbl usuarioId) {
        List<RnGcPolizaHeaderTbl> polizas = null;
        try {
            polizas = em.createNamedQuery("RnGcPolizaHeaderTbl.findByCreadoPor", RnGcPolizaHeaderTbl.class)
                    .setParameter("creadoPor", usuarioId.getId())
                    .getResultList();
            System.out.println("El tamaño de la lista de polizas es: " + polizas.size() + " para el usuario: " + usuarioId.getNombreCompleto());
        } catch (NoResultException ex) {
            System.out.println("No hay lista de polizas");
        }
        return polizas;
    }
     
    @Override
    public void create(RnGcPolizaHeaderTbl entity) {
        try {
            em.persist(entity);
            em.flush(); // fuerza el INSERT y las validaciones aquí
        } catch (ConstraintViolationException ex) {
            for (ConstraintViolation<?> cv : ex.getConstraintViolations()) {
                System.out.println("VALIDATION ERROR: " 
                    + cv.getRootBeanClass().getSimpleName() + "." 
                    + cv.getPropertyPath() + " " 
                    + cv.getMessage() + " (valor=" + cv.getInvalidValue() + ")");
            }
            throw ex;
        }
    }
    
     public Integer insertPolizaHeaderNativo(RnGcPolizaHeaderTbl header) {

        String sql = "INSERT INTO rn_gc_poliza_header_tbl ("
                + "numeroPoliza, "
                + "tipoPoliza, "
                + "fecha, "
                + "concepto, "
                + "receptor, "
                + "rfcReceptor, "
                + "estatus, "
                + "vigente, "
                + "adicional1, "
                + "adicional2, "
                + "creadoPor, "
                + "fechaCreacion, "
                + "ultimaActualizacionPor, "
                + "ultimaFechaActualizacion, "
                + "tipoCambio, "
                + "tipoMoneda, "
                + "tipoPolizaId, "
                + "periodoId, "
                + "cfdiId"
                + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        Query q = em.createNativeQuery(sql);

        q.setParameter(1,  header.getNumeroPoliza());
        q.setParameter(2,  header.getTipoPoliza());
        q.setParameter(3,  header.getFecha());
        q.setParameter(4,  header.getConcepto());
        q.setParameter(5,  header.getReceptor());
        q.setParameter(6,  header.getRfcReceptor());
        q.setParameter(7,  header.getEstatus());
        q.setParameter(8,  header.getVigente());
        q.setParameter(9,  header.getAdicional1());
        q.setParameter(10, header.getAdicional2());
        q.setParameter(11, header.getCreadoPor());
        q.setParameter(12, header.getFechaCreacion());
        q.setParameter(13, header.getUltimaActualizacionPor());
        q.setParameter(14, header.getUltimaFechaActualizacion());
        q.setParameter(15, header.getTipoCambio());
        q.setParameter(16, header.getTipoMoneda() != null ? header.getTipoMoneda().getId() : null);
        q.setParameter(17, header.getTipoPolizaId() != null ? header.getTipoPolizaId().getId() : null);
        q.setParameter(18, header.getPeriodoId() != null ? header.getPeriodoId().getId() : null);
        q.setParameter(19, header.getCfdiId() != null ? header.getCfdiId().getId() : null);

        q.executeUpdate();

        // Obtener el ID generado (MySQL)
        Integer idGenerado = ((Number) em
                .createNativeQuery("SELECT LAST_INSERT_ID()")
                .getSingleResult())
                .intValue();

        return idGenerado;
    }

    // Siguiente número de póliza: cada tipo lleva su propia cuenta y se reinicia en cada periodo
    private int siguienteNumero(int creadoPor, Integer tipoPolizaId, Integer periodoId) {
        // Bloquea el periodo hasta terminar de guardar, para que dos pólizas a la vez no tomen el mismo número
        em.find(RnGcPeriodosTbl.class, periodoId, LockModeType.PESSIMISTIC_WRITE);
        Integer ultimo = em.createQuery("SELECT MAX(p.numeroPoliza) FROM RnGcPolizaHeaderTbl p "
                + "WHERE p.creadoPor = :usuario AND p.tipoPolizaId.id = :tipo AND p.periodoId.id = :periodo", Integer.class)
                .setParameter("usuario", creadoPor)
                .setParameter("tipo", tipoPolizaId)
                .setParameter("periodo", periodoId)
                .getSingleResult();
        return ultimo == null ? 1 : ultimo + 1;
    }
    // nuevo metodo para la clasificacion de usuarios 
    public List<RnGcPolizaHeaderTbl> obtenerCreadoPorLista(List<Integer> ids){
        List<RnGcPolizaHeaderTbl> lista  = null; 
        try{
            lista = em.createQuery("SELECT r FROM RnGcPolizaHeaderTbl r WHERE r.creadoPor IN :ids", RnGcPolizaHeaderTbl.class).setParameter("ids", ids).getResultList();
        } catch (NoResultException ex){
            System.out.println("No hay polizas para ese grupo de ususarios");
        }
        return lista;
    }
    public RnGcPolizaHeaderTbl guardarConLineas(RnGcPolizaHeaderTbl header, List<RnGcPolizaLineasTbl>lineas){
        header.setNumeroPoliza(siguienteNumero(header.getCreadoPor(),
        header.getTipoPolizaId().getId(), header.getPeriodoId().getId()));
        RnGcPolizaHeaderTbl guardada = em.merge(header);
        em.flush();
        for (RnGcPolizaLineasTbl linea : lineas){
            linea.setPolizaHeaderId(guardada);
            em.merge(linea);
        }
        em.flush();
        return guardada;
    }
// Polizas 
// Guarda los cambios de una poliza en una sola transaccion, conserva su número, actualiza los asientos que siguen, borra los que quitaron y agrega los nuevos 
public int actualizarConLineas(RnGcPolizaHeaderTbl cambios, List<RnGcPolizaLineasTbl> lineas, int usuario){
    RnGcPolizaHeaderTbl poliza = em.createQuery("SELECT p FROM RnGcPolizaHeaderTbl p WHERE p.id = :id", RnGcPolizaHeaderTbl.class)
         .setParameter("id", cambios.getId())
         .setHint("javax.persistence.cache.storeMode", "REFRESH")
         .getResultList().stream().findFirst().orElse(null);
    if (poliza == null){
        throw new IllegalStateException("La póliza ya no existe.");
    }
    if ("C".equals(poliza.getEstatus())){
        throw new IllegalStateException("La póliza ya está cancelada y no se puede editar :(");
    }
    Map<Integer, RnGcPolizaLineasTbl> guardadas = new HashMap <>();
    for (RnGcPolizaLineasTbl l : em.createNamedQuery("RnGcPolizaLineasTbl.findByPolizaHeaderId", RnGcPolizaLineasTbl.class)
        .setParameter("polizaHeaderId", poliza)
        .setHint("javax.persistence.cache.storeMode", "REFRESH")
        .getResultList()){
            guardadas.put(l.getId(), l);
        }
    Date ahora = new Date();
    Integer tipoNuevo = cambios.getTipoPolizaId().getId();
    Integer periodoNuevo = cambios.getPeriodoId().getId();
    // Si cambia de tipo o de periodo, toma el siguiente número de ese tipo
    if (poliza.getTipoPolizaId() == null || !tipoNuevo.equals(poliza.getTipoPolizaId().getId()) || poliza.getPeriodoId() == null || !periodoNuevo.equals(poliza.getPeriodoId().getId())) {
        poliza.setNumeroPoliza(siguienteNumero(poliza.getCreadoPor(), tipoNuevo, periodoNuevo));
    }
    poliza.setTipoPolizaId(em.getReference(RnGcTipoPoliza.class, cambios.getTipoPolizaId().getId()));
    poliza.setTipoPoliza(cambios.getTipoPoliza());
    poliza.setTipoCambio(cambios.getTipoCambio());
    poliza.setTipoMoneda(em.getReference(RnGcMonedasTbl.class, cambios.getTipoMoneda().getId()));
    poliza.setPeriodoId(em.getReference(RnGcPeriodosTbl.class, cambios.getPeriodoId().getId()));
    poliza.setFecha(cambios.getFecha());
    poliza.setConcepto(cambios.getConcepto());
    poliza.setEstatus(cambios.getEstatus());
    poliza.setEstatus(cambios.getEstatus());
    poliza.setUltimaActualizacionPor(usuario);
    poliza.setUltimaFechaActualizacion(ahora);

    for (RnGcPolizaLineasTbl l : lineas){
        if (l.getId() != null){
            RnGcPolizaLineasTbl guardada = guardadas.remove(l.getId());
            if (guardada == null){
                throw new IllegalStateException("Alguien más cambio los asientos de esta póliza. Ciérrala y vuelve a abrirla.");
            }
            copiarAsiento(l, guardada,usuario,ahora);
        }
    }
    for (RnGcPolizaLineasTbl quitada : guardadas.values()){
        if (poliza.getRnGcPolizaLineasTblCollection() !=null){
            poliza.getRnGcPolizaLineasTblCollection().remove(quitada);
        }
        em.remove(quitada);
    }
    em.flush();

    for (RnGcPolizaLineasTbl l : lineas){
        if (l.getId() ==null){
            RnGcPolizaLineasTbl nueva = new RnGcPolizaLineasTbl(); 
            nueva.setPolizaHeaderId(poliza);
            nueva.setSucursal("-");
            nueva. setCreadoPor(poliza.getCreadoPor());
            nueva.setFechaCreacion(ahora);
            copiarAsiento(l,nueva,usuario,ahora);
            em.persist(nueva);
            em.flush();
        }
    }
    return poliza.getNumeroPoliza();
}
    // Cancela la poliza no se borra conserva su numero y sus asientos, pero deja de sumar en los reporte
    public int cancelar(Integer id, int usuario, String motivo) {
        RnGcPolizaHeaderTbl poliza = em.createQuery("SELECT p FROM RnGcPolizaHeaderTbl p WHERE p.id = :id", RnGcPolizaHeaderTbl.class)
                .setParameter("id", id)
                .setHint("javax.persistence.cache.storeMode", "REFRESH")
                .getResultList().stream().findFirst().orElse(null);
        if (poliza == null) {
            throw new IllegalStateException("La póliza ya no existe.");
        }
        if ("C".equals(poliza.getEstatus())) {
            throw new IllegalStateException("La póliza " + poliza.getNumeroPoliza() + " ya está cancelada.");
        }
        poliza.setEstatus("C");
        poliza.setAdicional1(motivo);
        poliza.setUltimaActualizacionPor(usuario);
        poliza.setUltimaFechaActualizacion(new Date());
        return poliza.getNumeroPoliza();
    }

    private void copiarAsiento(RnGcPolizaLineasTbl origen, RnGcPolizaLineasTbl destino, int usuario, Date ahora){
        destino.setCatalogoCuentasId(em.getReference(RnGcCatalogoCuentasTbl.class, origen.getCatalogoCuentasId().getId()));
        destino.setConcepto(origen.getConcepto());
        destino.setCargo(origen.getCargo());
        destino.setAbono(origen.getAbono());
        destino.setUltimaActualizacionPor(usuario);
        destino.setUltimaFechaActualizacion(ahora);
    }
}
