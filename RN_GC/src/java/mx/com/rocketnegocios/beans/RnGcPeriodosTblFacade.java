/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TemporalType;
import mx.com.rocketnegocios.entities.RnGcPeriodosTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

import mx.com.rocketnegocios.entities.RnGcPolizaHeaderTbl;

/**
 *
 * @author Developer1
 */
@Stateless
public class RnGcPeriodosTblFacade extends AbstractFacade<RnGcPeriodosTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() { 
        return em; 
    }

    public RnGcPeriodosTblFacade() { 
        super(RnGcPeriodosTbl.class); 
    }
    
    @Override
    public void create(RnGcPeriodosTbl entity) {
        em.persist(entity);    
    }

    public void flush() { em.flush(); }

    public List<RnGcPeriodosTbl> obtenerPeriodoIdDesc(RnGcUsuariosTbl usuario){
        return em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p " +
                "WHERE p.usuariosId = :usuario " + 
                "ORDER BY p.periodoId DESC", 
                RnGcPeriodosTbl.class)
            .setParameter("usuario", usuario)
            .setMaxResults(1)
            .getResultList();
    }
    
    public RnGcPeriodosTbl findActivo(RnGcUsuariosTbl usuario) {
        List<RnGcPeriodosTbl> l = em.createNamedQuery(
                "RnGcPeriodosTbl.findActivoByUsuario", RnGcPeriodosTbl.class)
            .setParameter("usuario", usuario)
            .setMaxResults(1)
            .getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    public RnGcPeriodosTbl findAnterior(RnGcPeriodosTbl periodoActual,
                                        RnGcUsuariosTbl usuario) {
        if (periodoActual == null) {
            return null;
        }

        List<RnGcPeriodosTbl> lista = em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p " +
                "WHERE p.usuariosId = :usr " +
                "  AND p.fechaInicioPeriodo < :fi " +
                "ORDER BY p.fechaInicioPeriodo DESC",
                RnGcPeriodosTbl.class)
            .setParameter("usr", usuario)
            .setParameter("fi", periodoActual.getFechaInicioPeriodo())
            .setMaxResults(1)
            .getResultList();

        return lista.isEmpty() ? null : lista.get(0);
    }

    public int siguienteConsecutivoPeriodo(RnGcUsuariosTbl usuario) {
        Integer ultimo = null;
        try {
            ultimo = em.createQuery(
                    "SELECT MAX(p.periodoId) FROM RnGcPeriodosTbl p " +
                    "WHERE p.usuariosId = :usuario",   // <-- ajusta este nombre
                    Integer.class)
                .setParameter("usuario", usuario)
                .getSingleResult();
        } catch (NoResultException ignore) {}
        return (ultimo == null ? 1 : ultimo + 1);
    }
    
    public RnGcPeriodosTbl obtenerPeriodoActivo(RnGcUsuariosTbl usuario) {
        List<RnGcPeriodosTbl> l = em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p " +
                "WHERE p.usuariosId = :usuario AND p.estatus = 'A' " +
                "ORDER BY p.periodoId DESC", RnGcPeriodosTbl.class)
            .setParameter("usuario", usuario)  // <-- ajusta el nombre del campo si difiere
            .setMaxResults(1)
            .getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    public boolean existeSolapadoActivo(RnGcUsuariosTbl usuario, Date ini, Date fin) {
        Long c = em.createQuery(
                "SELECT COUNT(p) FROM RnGcPeriodosTbl p " +
                "WHERE p.usuariosId = :usuario AND p.estatus = 'A' " +
                "AND p.fechaInicioPeriodo <= :fin AND p.fechaFinPeriodo >= :ini", Long.class)
            .setParameter("usuario", usuario)
            .setParameter("ini", ini)
            .setParameter("fin", fin)
            .getSingleResult();
        return c != null && c > 0;
    }

    public void forceFlushWithQuery() {
        em.createQuery("SELECT COUNT(p) FROM RnGcPeriodosTbl p", Long.class)
          .getSingleResult();
    }

    /**
     * Si prefieres flush directo.
     */
    public void flushSafely() {
        em.flush();
    }
    
    public boolean existeAbierto(RnGcUsuariosTbl u) {
        Long c = em.createQuery(
            "select count(p) from RnGcPeriodosTbl p where p.usuariosId = :u and p.estatus = 'A'", Long.class)
            .setParameter("u", u)
            .getSingleResult();
        return c != null && c > 0;
    }
    
public RnGcPeriodosTbl buscarUltimoPeriodoPorUsuario(RnGcUsuariosTbl usuario){
    List<RnGcPeriodosTbl> res = em.createQuery(
        "SELECT r FROM RnGcPeriodosTbl r " +
        "WHERE r.usuariosId = :u " +
        "ORDER BY r.fechaFinPeriodo DESC", RnGcPeriodosTbl.class)
        .setParameter("u", usuario)
        .setMaxResults(1)
        .getResultList();
    return res.isEmpty() ? null : res.get(0);
}

    public List<RnGcPeriodosTbl> findByUsuario(RnGcUsuariosTbl user) {
        return em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p WHERE p.usuariosId = :u",
                RnGcPeriodosTbl.class)
            .setParameter("u", user)
            .getResultList();
    }

    public RnGcPeriodosTbl obtenerPeriodoActivo(Integer idUsuario) {
        List<RnGcPeriodosTbl> l = em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p WHERE p.usuariosId.id = :id AND p.estatus = 'A' ORDER BY p.periodoId DESC",
                RnGcPeriodosTbl.class)
            .setParameter("id", idUsuario)
            .setMaxResults(1)
            .getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * Cambio de mes automático (CTR17). Si el periodo abierto ya terminó, lo cierra y abre el del mes actual,
     * creándolo si no existe. Se hace una sola vez por mes: si después el usuario reabre un mes anterior, se respeta.
     * Devuelve el periodo que se abrió, o null si no había nada que cambiar.
     */
    public RnGcPeriodosTbl avanzarAlMesActual(RnGcUsuariosTbl usuario, LocalDate hoy) {
        // Se bloquean los abiertos para que dos pestañas no creen el mismo mes
        List<RnGcPeriodosTbl> abiertos = em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p WHERE p.usuariosId = :usuario AND p.estatus = 'A' "
                + "ORDER BY p.fechaInicioPeriodo DESC", RnGcPeriodosTbl.class)
                .setParameter("usuario", usuario)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint("javax.persistence.cache.storeMode", "REFRESH")
                .getResultList();
        if (abiertos.isEmpty()) {
            return null; // el usuario cerró todo: no se abre nada por él
        }
        LocalDate mesActual = hoy.withDayOfMonth(1);
        LocalDate mesAbierto = aFecha(abiertos.get(0).getFechaInicioPeriodo()).withDayOfMonth(1);
        if (!mesAbierto.isBefore(mesActual)) {
            return null;
        }
        RnGcPeriodosTbl actual = buscarPorMes(usuario, mesActual);
        if (actual != null && !aFecha(actual.getUltimaFechaActualizacion()).isBefore(mesActual)) {
            return null; // ya se abrió este mes y el usuario regresó a uno anterior
        }

        Date ahora = new Date();
        for (RnGcPeriodosTbl p : abiertos) {
            p.setEstatus("C");
            p.setUltimaActualizacionPor(usuario.getId());
            p.setUltimaFechaActualizacion(ahora);
        }
        // Meses intermedios que falten: se crean cerrados para no dejar huecos
        int consecutivo = siguienteConsecutivoPeriodo(usuario);
        for (LocalDate mes = mesAbierto.plusMonths(1); mes.isBefore(mesActual); mes = mes.plusMonths(1)) {
            if (buscarPorMes(usuario, mes) == null) {
                em.persist(nuevoPeriodo(usuario, mes, "C", consecutivo++, ahora));
            }
        }
        if (actual == null) {
            actual = nuevoPeriodo(usuario, mesActual, "A", consecutivo, ahora);
            em.persist(actual);
        } else {
            actual.setEstatus("A");
            actual.setUltimaActualizacionPor(usuario.getId());
            actual.setUltimaFechaActualizacion(ahora);
        }
        em.flush();
        return actual;
    }

    private RnGcPeriodosTbl buscarPorMes(RnGcUsuariosTbl usuario, LocalDate mes) {
        List<RnGcPeriodosTbl> l = em.createQuery(
                "SELECT p FROM RnGcPeriodosTbl p WHERE p.usuariosId = :usuario "
                + "AND p.fechaInicioPeriodo BETWEEN :ini AND :fin ORDER BY p.id", RnGcPeriodosTbl.class)
                .setParameter("usuario", usuario)
                .setParameter("ini", java.sql.Date.valueOf(mes), TemporalType.DATE)
                .setParameter("fin", java.sql.Date.valueOf(mes.withDayOfMonth(mes.lengthOfMonth())), TemporalType.DATE)
                .setHint("javax.persistence.cache.storeMode", "REFRESH")
                .setMaxResults(1)
                .getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    private RnGcPeriodosTbl nuevoPeriodo(RnGcUsuariosTbl usuario, LocalDate mes, String estatus, int consecutivo, Date ahora) {
        RnGcPeriodosTbl p = new RnGcPeriodosTbl();
        p.setUsuariosId(usuario);
        p.setPeriodoId(consecutivo);
        p.setAnio(mes.getYear());
        p.setMes(String.valueOf(mes.getMonthValue()));
        p.setFechaInicioPeriodo(java.sql.Date.valueOf(mes));
        p.setFechaFinPeriodo(java.sql.Date.valueOf(mes.withDayOfMonth(mes.lengthOfMonth())));
        p.setTipoPeriodo("MENSUAL");
        p.setEstatus(estatus);
        p.setCreadoPor(usuario.getId());
        p.setFechaCreacion(ahora);
        p.setUltimaActualizacionPor(usuario.getId());
        p.setUltimaFechaActualizacion(ahora);
        return p;
    }

    private static LocalDate aFecha(Date fecha) {
        return new java.sql.Date(fecha.getTime()).toLocalDate();
    }
    
    // Polizas que pertenecen al periodo tambien las canceladas
    public List<RnGcPolizaHeaderTbl> obtenerPolizas(Integer periodoId) {
        return em.createQuery("SELECT p FROM RnGcPolizaHeaderTbl p WHERE p.periodoId.id = :id "
                + "ORDER BY p.tipoPoliza, p.numeroPoliza", RnGcPolizaHeaderTbl.class)
                .setParameter("id", periodoId)
                .getResultList();
    }

    //elimina el periodo solo si esta cerrado y no tiene polizas
    public void eliminarVacio(Integer periodoId) {
        //mismo bloqueo que usa la numeracion nadie puede agregar una poliza mientras se elimina
        RnGcPeriodosTbl periodo = em.find(RnGcPeriodosTbl.class, periodoId, LockModeType.PESSIMISTIC_WRITE);
        if (periodo == null) {
            throw new IllegalStateException("El periodo ya no existe.");
        }
        if ("A".equalsIgnoreCase(periodo.getEstatus())) {
            throw new IllegalStateException("No puedes eliminar un periodo abierto. Ciérralo primero.");
        }
        Long polizas = em.createQuery("SELECT COUNT(p) FROM RnGcPolizaHeaderTbl p WHERE p.periodoId.id = :id", Long.class)
                .setParameter("id", periodoId)
                .getSingleResult();
        if (polizas > 0) {
            throw new IllegalStateException("No se puede eliminar: el periodo tiene " + polizas + " póliza(s).");
        }
        em.remove(periodo);
    }
}
