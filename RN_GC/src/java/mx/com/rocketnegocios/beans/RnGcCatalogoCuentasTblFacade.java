/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import javax.annotation.security.PermitAll;
import java.math.BigDecimal;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.persistence.TemporalType;
import static jdk.nashorn.internal.runtime.JSType.toInteger;
import mx.com.rocketnegocios.entities.AuxiliarCuentasRow;
import mx.com.rocketnegocios.entities.BalanceGeneralRow;
import mx.com.rocketnegocios.entities.EstadoResultadoRow;
import mx.com.rocketnegocios.entities.LibroDiarioRow;
import mx.com.rocketnegocios.entities.LibroMayorRow;
import mx.com.rocketnegocios.entities.RnGcCatalogoCuentasTbl;
import mx.com.rocketnegocios.entities.RnGcCodigoAgrupadorSatTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.primefaces.model.DefaultStreamedContent;

/**
 *
 * @author Consultor
 */
@Stateless
@PermitAll
public class RnGcCatalogoCuentasTblFacade extends AbstractFacade<RnGcCatalogoCuentasTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcCatalogoCuentasTblFacade() {
        super(RnGcCatalogoCuentasTbl.class);
    }
    
    private DefaultStreamedContent reporteExcel;

    public DefaultStreamedContent getReporteExcel() {
        return reporteExcel;
    }

    public List<RnGcCatalogoCuentasTbl> obtenerListaCatalogoCuentas(String rfc) {
        List<RnGcCatalogoCuentasTbl> listaCatalogoCuentas = null;

        try {
            listaCatalogoCuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByRfc", RnGcCatalogoCuentasTbl.class)
                    .setParameter("rfc", rfc)
                    .getResultList();
        } catch (NoResultException ex) {
            System.out.println("No hay cuentas");
        }

        return listaCatalogoCuentas;
    }

    public List<RnGcCatalogoCuentasTbl> obtenerListaCuentas(RnGcUsuariosTbl usuarioId) {
        List<RnGcCatalogoCuentasTbl> cuentas = null;
        try {
            cuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByCreadoPor", RnGcCatalogoCuentasTbl.class)
                    .setParameter("creadoPor", usuarioId.getId())
                    .getResultList();
            //System.out.println("El tamaño de la lista de cuentas es: " + cuentas.size() + " para el usuario: " + usuarioId.getNombreCompleto());
        } catch (NoResultException ex) {
            System.out.println("No hay lista de cuentas");
        }
        return cuentas;
    }

    public List<RnGcCatalogoCuentasTbl> obtenerListadeNumerosCuentas(String numeroCuenta, RnGcUsuariosTbl usuarioId) {
        List<RnGcCatalogoCuentasTbl> listaCatalogoCuentas = null;

        try {
            listaCatalogoCuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByNumeroCuenta2", RnGcCatalogoCuentasTbl.class)
                    .setParameter("numeroCuenta", numeroCuenta)
                    .setParameter("creadoPor", usuarioId.getId())
                    .getResultList();
        } catch (NoResultException ex) {
            System.out.println("No hay cuentas");
        }

        return listaCatalogoCuentas;
    }

    public List<RnGcCatalogoCuentasTbl> obtenerCuentasCreadoPor(Integer usuarioId) {
        if (usuarioId == null) {
            return new ArrayList<>();
        }

        List<RnGcCatalogoCuentasTbl> cuentas = new ArrayList<>();

        try {
            String sql =
                "SELECT c.* " +
                "FROM rn_gc_catalogo_cuentas_tbl c " +
                "JOIN ( " +
                "   SELECT p.periodoId " +
                "   FROM rn_gc_periodos_tbl p " +
                "   WHERE p.creadoPor = ? " +
                "   ORDER BY p.fechaInicioPeriodo DESC " +
                "   LIMIT 2 " +
                ") ultimos ON c.id_periodo = ultimos.periodoId " +
                "WHERE c.creadoPor = ?";

            cuentas = em.createNativeQuery(sql, RnGcCatalogoCuentasTbl.class)
                    .setParameter(1, usuarioId)
                    .setParameter(2, usuarioId)
                    .getResultList();

        } catch (NoResultException ex) {
            System.out.println("No hay lista de cuentas");
        }

        return cuentas;
    }

    public List<RnGcCatalogoCuentasTbl> obtenerCuentasCreadoPorCodigoAgrupador(Integer usuarioId, RnGcCodigoAgrupadorSatTbl codigiAgrupador) {
        List<RnGcCatalogoCuentasTbl> cuentas = null;
        try {
            cuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByCreadoPorCodigoAgrupador", RnGcCatalogoCuentasTbl.class)
                    .setParameter("creadoPor", usuarioId)
                    .setParameter("codigoAgrupador", codigiAgrupador)
                    .getResultList();
        } catch (NoResultException ex) {
            System.out.println("No hay lista de cuentas");
        }
        return cuentas;
    }
    
    public List<RnGcCatalogoCuentasTbl> obtenerListadeCuentasDescripcion(String desCuenta, RnGcUsuariosTbl usuarioId) {
        List<RnGcCatalogoCuentasTbl> listaCatalogoCuentas = null;

        try {
            listaCatalogoCuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByDesCuenta", RnGcCatalogoCuentasTbl.class)
                    .setParameter("descripcionCuenta", desCuenta)
                    .setParameter("creadoPor", usuarioId.getId())
                    .getResultList();
        } catch (NoResultException ex) {
            System.out.println("No hay cuentas");
        }

        return listaCatalogoCuentas;
    }
    
    public List<RnGcCatalogoCuentasTbl> obtenerListadeCuentasRFC(String rfc, RnGcUsuariosTbl usuarioId, boolean diot) {
        List<RnGcCatalogoCuentasTbl> listaCatalogoCuentas = null;

        try {
            listaCatalogoCuentas = em.createNamedQuery("RnGcCatalogoCuentasTbl.findByRfcUser", RnGcCatalogoCuentasTbl.class)
                    .setParameter("rfc", rfc)
                    .setParameter("creadoPor", usuarioId.getId())
                    .setParameter("diot", diot)
                    .getResultList();
        } catch (NoResultException ex) {
            System.out.println("No hay cuentas");
        }

        return listaCatalogoCuentas;
    }
    
    public boolean existeRfcEnCatalogo(String rfc) {
        if (rfc == null || rfc.trim().isEmpty()) {
            return false;
        }
        String r = rfc.trim().toUpperCase();
        Long count = em.createQuery(
                "SELECT COUNT(c) FROM RnGcCatalogoCuentasTbl c " +
                "WHERE UPPER(c.rfc) = :rfc", Long.class)
            .setParameter("rfc", r)
            .getSingleResult();
        return count != null && count > 0;
    }
    
    public void aplicarMovimientoCuenta(Integer idCuenta,
                                            BigDecimal cargo,
                                            BigDecimal abono) {

            if (idCuenta == null) {
                return;
            }

            RnGcCatalogoCuentasTbl cuenta = em.find(RnGcCatalogoCuentasTbl.class, idCuenta);
            if (cuenta == null) {
                return;
            }

            BigDecimal saldoActual = cuenta.getSaldoActual();
            if (saldoActual == null) {
                saldoActual = BigDecimal.ZERO;
            }

            BigDecimal cargoBD = (cargo != null) ? cargo : BigDecimal.ZERO;
            BigDecimal abonoBD = (abono != null) ? abono : BigDecimal.ZERO;

            // Regla que tú definiste:
            //  - cargo RESTA
            //  - abono SUMA
            BigDecimal nuevoSaldo = saldoActual
                    .subtract(cargoBD)
                    .add(abonoBD);

            cuenta.setSaldoActual(nuevoSaldo);
            em.merge(cuenta);
        }

    @PermitAll
    public List<EstadoResultadoRow> reporteEstadoResultadoPadre(Date fechaDesde, Date fechaHasta, Integer idUsuario) {
        if (fechaDesde == null || fechaHasta == null || idUsuario == null) {
            return new ArrayList<>();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaHasta);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date fechaHastaMasUno = cal.getTime();

        String sql =
                "WITH mov_periodo AS ( " +
                "    SELECT " +
                "        pl.catalogoCuentasId AS cuentaId, " +
                "        SUM(COALESCE(pl.cargo, 0)) AS totalCargo, " +
                "        SUM(COALESCE(pl.abono, 0)) AS totalAbono " +
                "    FROM rn_gc_db_test.rn_gc_poliza_lineas_tbl pl " +
                "    INNER JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph " +
                "        ON ph.id = pl.polizaHeaderId " +
                "    WHERE ph.fecha >= ? " +
                "      AND ph.fecha < ? " +
                "      AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
                "      AND pl.creadoPor = ? " +
                "    GROUP BY pl.catalogoCuentasId " +
                "), " +

                "cuentas AS ( " +
                "    SELECT " +
                "        ct.id, " +
                "        TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) AS numeroCuenta, " +
                "        ct.descripcionCuenta, " +
                "        COALESCE(mp.totalCargo, 0) AS totalCargo, " +
                "        COALESCE(mp.totalAbono, 0) AS totalAbono, " +
                "        COALESCE(mp.totalAbono - mp.totalCargo, 0) AS importe " +
                "    FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
                "    LEFT JOIN mov_periodo mp " +
                "        ON mp.cuentaId = ct.id " +
                "    WHERE ct.creadoPor = ? " +
                "      AND ( " +
                "             TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) LIKE '4%' " +
                "          OR TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) LIKE '5%' " +
                "          OR TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) LIKE '6%' " +
                "          OR TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) LIKE '7%' " +
                "      ) " +
                "), " +

                "padres_fijos AS ( " +
                "    SELECT '400' AS numeroCuenta, 'INGRESOS' AS descripcionDefault, '4' AS prefijo " +
                "    UNION ALL " +
                "    SELECT '500' AS numeroCuenta, 'COSTOS' AS descripcionDefault, '5' AS prefijo " +
                "    UNION ALL " +
                "    SELECT '600' AS numeroCuenta, 'GASTOS' AS descripcionDefault, '6' AS prefijo " +
                "), " +

                "padres AS ( " +
                "    SELECT " +
                "        MAX(c.id) AS id, " +
                "        pf.numeroCuenta, " +
                "        COALESCE(MAX(c.descripcionCuenta), pf.descripcionDefault) AS descripcionCuenta, " +
                "        pf.prefijo " +
                "    FROM padres_fijos pf " +
                "    LEFT JOIN cuentas c " +
                "        ON c.numeroCuenta = pf.numeroCuenta " +
                "    GROUP BY pf.numeroCuenta, pf.descripcionDefault, pf.prefijo " +
                "), " +

                "filas_padre AS ( " +
                "    SELECT " +
                "        p.id, " +
                "        p.numeroCuenta AS cuentaOrden, " +
                "        0 AS ordenFila, " +
                "        p.numeroCuenta, " +
                "        p.descripcionCuenta, " +
                "        CAST(0 AS DECIMAL(18,2)) AS cargo, " +
                "        CAST(0 AS DECIMAL(18,2)) AS abono, " +
                "        COALESCE(SUM(c.importe), 0) AS importeEstadoResultado " +
                "    FROM padres p " +
                "    LEFT JOIN cuentas c " +
                "        ON c.numeroCuenta LIKE CONCAT(p.prefijo, '%') " +
                "    GROUP BY p.id, p.numeroCuenta, p.descripcionCuenta " +
                "), " +

                "filas_hijas AS ( " +
                "    SELECT " +
                "        c.id, " +
                "        p.numeroCuenta AS cuentaOrden, " +
                "        1 AS ordenFila, " +
                "        c.numeroCuenta, " +
                "        CONCAT('   ', c.descripcionCuenta) AS descripcionCuenta, " +
                "        c.totalCargo AS cargo, " +
                "        c.totalAbono AS abono, " +
                "        c.importe AS importeEstadoResultado " +
                "    FROM padres p " +
                "    INNER JOIN cuentas c " +
                "        ON c.numeroCuenta LIKE CONCAT(p.prefijo, '%') " +
                "       AND c.numeroCuenta <> p.numeroCuenta " +
                "), " +

                "formulas AS ( " +
                "    SELECT " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '401%' THEN importe ELSE 0 END)), 0) AS total401, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '501%' THEN importe ELSE 0 END)), 0) AS total501, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '601%' THEN importe ELSE 0 END)), 0) AS total601, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '602%' THEN importe ELSE 0 END)), 0) AS total602, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '405%' THEN importe ELSE 0 END)), 0) AS otrosIngresos, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '508%' THEN importe ELSE 0 END)), 0) AS otrosGastos, " +
                "        COALESCE(ABS(SUM(CASE WHEN numeroCuenta LIKE '701%' THEN importe ELSE 0 END)), 0) AS isr " +
                "    FROM cuentas " +
                "), " +

                "calculos AS ( " +
                "    SELECT " +
                "        (total401 - total501) AS utilidadBruta, " +
                "        ((total401 - total501) - (total601 + total602)) AS utilidadOperativa, " +
                "        ((((total401 - total501) - (total601 + total602)) + otrosIngresos - otrosGastos) - isr) AS utilidadNeta " +
                "    FROM formulas " +
                ") " +

                "SELECT " +
                "    t.id, " +
                "    t.numeroCuenta, " +
                "    t.descripcionCuenta, " +
                "    t.cargo, " +
                "    t.abono, " +
                "    t.importeEstadoResultado " +
                "FROM ( " +

                "    SELECT " +
                "        id, cuentaOrden, ordenFila, numeroCuenta, descripcionCuenta, cargo, abono, importeEstadoResultado " +
                "    FROM filas_padre " +

                "    UNION ALL " +

                "    SELECT " +
                "        id, cuentaOrden, ordenFila, numeroCuenta, descripcionCuenta, cargo, abono, importeEstadoResultado " +
                "    FROM filas_hijas " +

                "    UNION ALL " +

                "    SELECT " +
                "        CAST(NULL AS SIGNED) AS id, " +
                "        'ZZ01' AS cuentaOrden, " +
                "        0 AS ordenFila, " +
                "        '' AS numeroCuenta, " +
                "        'UTILIDAD BRUTA' AS descripcionCuenta, " +
                "        CAST(0 AS DECIMAL(18,2)) AS cargo, " +
                "        CAST(0 AS DECIMAL(18,2)) AS abono, " +
                "        utilidadBruta AS importeEstadoResultado " +
                "    FROM calculos " +

                "    UNION ALL " +

                "    SELECT " +
                "        CAST(NULL AS SIGNED) AS id, " +
                "        'ZZ02' AS cuentaOrden, " +
                "        0 AS ordenFila, " +
                "        '' AS numeroCuenta, " +
                "        'UTILIDAD DE OPERACIÓN' AS descripcionCuenta, " +
                "        CAST(0 AS DECIMAL(18,2)) AS cargo, " +
                "        CAST(0 AS DECIMAL(18,2)) AS abono, " +
                "        utilidadOperativa AS importeEstadoResultado " +
                "    FROM calculos " +

                "    UNION ALL " +

                "    SELECT " +
                "        CAST(NULL AS SIGNED) AS id, " +
                "        'ZZ03' AS cuentaOrden, " +
                "        0 AS ordenFila, " +
                "        '' AS numeroCuenta, " +
                "        'UTILIDAD NETA O PERDIDA' AS descripcionCuenta, " +
                "        CAST(0 AS DECIMAL(18,2)) AS cargo, " +
                "        CAST(0 AS DECIMAL(18,2)) AS abono, " +
                "        utilidadNeta AS importeEstadoResultado " +
                "    FROM calculos " +

                ") t " +
                "ORDER BY t.cuentaOrden, t.ordenFila, t.numeroCuenta";

        Query q = em.createNativeQuery(sql);

        int idx = 1;
        q.setParameter(idx++, fechaDesde, TemporalType.TIMESTAMP);
        q.setParameter(idx++, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario); // ph.creadoPor
        q.setParameter(idx++, idUsuario); // pl.creadoPor
        q.setParameter(idx++, idUsuario); // ct.creadoPor en cuentas

        @SuppressWarnings("unchecked")
        List<Object[]> result = q.getResultList();

        List<EstadoResultadoRow> out = new ArrayList<>();

        for (Object[] r : result) {
            Integer id = (r[0] == null) ? null : ((Number) r[0]).intValue();
            String cuenta = r[1] != null ? RnGcCatalogoCuentasTbl.sinCeros(r[1].toString()) : "";
            String desc = r[2] != null ? r[2].toString() : "";
            BigDecimal cargo = toBigDecimal(r[3]);
            BigDecimal abono = toBigDecimal(r[4]);
            BigDecimal importeEstadoResultado = toBigDecimal(r[5]);

            out.add(new EstadoResultadoRow(
                id,
                cuenta,
                desc,
                cargo,
                abono,
                importeEstadoResultado
            ));
        }

        return out;
    }
   
    @PermitAll
    public List<BalanceGeneralRow> reporteBalanceGeneralPadreHijos(Date fechaDesde, Date fechaHasta, Integer idUsuario) {
        return reporteBalanceGeneralPadreHijos(fechaDesde, fechaHasta, idUsuario, false, false);
    }

    // soloMayor: solo cuentas de nivel 1 (acumuladas). soloConSaldo: quita las cuentas en cero. Los títulos y totales siempre salen.
    @PermitAll
    public List<BalanceGeneralRow> reporteBalanceGeneralPadreHijos(Date fechaDesde, Date fechaHasta, Integer idUsuario,
            boolean soloMayor, boolean soloConSaldo) {

        if (fechaDesde == null || fechaHasta == null || idUsuario == null) {
            return new ArrayList<>();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaHasta);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date fechaHastaMasUno = cal.getTime();

        // El ejercicio es el año de la fecha final
        cal.setTime(fechaHasta);
        int anio = cal.get(Calendar.YEAR);
        cal.clear();
        cal.set(anio, Calendar.JANUARY, 1);
        Date inicioEjercicio = cal.getTime();

        // Saldo final: cuenta todas las pólizas hasta la fecha final, no solo las del rango
        Query q = em.createNativeQuery(
            "SELECT ct.id, ct.numeroCuenta, ct.descripcionCuenta, " +
            "       SUM(CASE WHEN ph.id IS NOT NULL THEN COALESCE(pl.cargo, 0) - COALESCE(pl.abono, 0) ELSE 0 END), " +
            "       SUM(CASE WHEN ph.fecha < ? THEN COALESCE(pl.cargo, 0) - COALESCE(pl.abono, 0) ELSE 0 END), " +
            "       COUNT(CASE WHEN ph.fecha < ? THEN 1 END) " +
            "FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
            "LEFT JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl ON pl.catalogoCuentasId = ct.id " +
            "LEFT JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph ON ph.id = pl.polizaHeaderId " +
            "      AND ph.fecha < ? AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
            "WHERE ct.creadoPor = ? " +
            "GROUP BY ct.id, ct.numeroCuenta, ct.descripcionCuenta");
        q.setParameter(1, inicioEjercicio, TemporalType.TIMESTAMP);
        q.setParameter(2, inicioEjercicio, TemporalType.TIMESTAMP);
        q.setParameter(3, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(4, idUsuario);
        q.setParameter(5, idUsuario);

        @SuppressWarnings("unchecked")
        List<Object[]> cuentas = q.getResultList();
        cuentas.sort(Comparator.comparing(r -> claveOrden(r[1])));

        Map<Integer, BigDecimal> iniciales = saldosIniciales(idUsuario);

        boolean hayEjerciciosAnteriores = false;
        for (Object[] r : cuentas) {
            hayEjerciciosAnteriores |= ((Number) r[5]).intValue() > 0;
        }

        // Saldo de cada cuenta (cargo - abono) y acumulado de cada cuenta padre con sus subcuentas
        Map<String, BigDecimal> acumulados = new HashMap<>();
        BigDecimal[] saldos = new BigDecimal[cuentas.size()];
        BigDecimal resultado = BigDecimal.ZERO;
        BigDecimal resultadoAnterior = BigDecimal.ZERO;

        for (int i = 0; i < saldos.length; i++) {
            Object[] r = cuentas.get(i);
            BigDecimal inicial = iniciales.getOrDefault(((Number) r[0]).intValue(), BigDecimal.ZERO);
            saldos[i] = toBigDecimal(r[3]).add(inicial);

            String cuenta = cuentaVisible(r[1]);
            for (String c = cuenta; c != null; c = cuentaPadre(c)) {
                acumulados.merge(c, saldos[i], BigDecimal::add);
            }

            // Ingresos, costos, gastos y resultado financiero (4 a 7). Las de orden (8) no entran al balance.
            if (cuenta.matches("[4-7].*")) {
                BigDecimal anterior = toBigDecimal(r[4]).add(hayEjerciciosAnteriores ? inicial : BigDecimal.ZERO);
                resultadoAnterior = resultadoAnterior.subtract(anterior);
                resultado = resultado.subtract(saldos[i].subtract(anterior));
            }
        }
        resultado = aCentavos(resultado);
        resultadoAnterior = aCentavos(resultadoAnterior);

        List<Object[]> activos = new ArrayList<>();
        agregarSeccionBalance(activos, "100", "ACTIVO", "1.*", false, cuentas, saldos, acumulados, BigDecimal.ZERO, false);
        agregarSeccionBalance(activos, "100.01", "ACTIVO CORTO PLAZO", "1([0-4]\\d|50)(-.*)?", false, cuentas, saldos, acumulados, BigDecimal.ZERO, true);
        agregarSeccionBalance(activos, "100.02", "ACTIVO LARGO PLAZO", "1(?!([0-4]\\d|50)(-|$)).*", false, cuentas, saldos, acumulados, BigDecimal.ZERO, true);

        List<Object[]> pasivoCapital = new ArrayList<>();
        agregarSeccionBalance(pasivoCapital, "200", "PASIVO", "2.*", true, cuentas, saldos, acumulados, BigDecimal.ZERO, false);
        agregarSeccionBalance(pasivoCapital, "200.01", "PASIVO CORTO PLAZO", "2([0-4]\\d|50)(-.*)?", true, cuentas, saldos, acumulados, BigDecimal.ZERO, true);
        agregarSeccionBalance(pasivoCapital, "200.02", "PASIVO LARGO PLAZO", "2(?!([0-4]\\d|50)(-|$)).*", true, cuentas, saldos, acumulados, BigDecimal.ZERO, true);
        agregarSeccionBalance(pasivoCapital, "300", "CAPITAL CONTABLE", "3.*", true, cuentas, saldos, acumulados, resultado.add(resultadoAnterior), true);

        if (resultadoAnterior.signum() != 0) {
            pasivoCapital.add(new Object[]{"300.01", "   RESULTADO DE EJERCICIOS ANTERIORES", resultadoAnterior});
        }
        pasivoCapital.add(new Object[]{"300.02", resultado.signum() < 0 ? "   PÉRDIDA DEL EJERCICIO" : "   UTILIDAD DEL EJERCICIO", resultado});

        // Se filtra antes de juntar las dos columnas, para que no queden huecos
        java.util.function.Predicate<Object[]> quitar = f -> !((String) f[0]).matches("[123]00(\\.\\d+)?")
                && ((soloMayor && ((String) f[0]).contains("-")) || (soloConSaldo && ((BigDecimal) f[2]).signum() == 0));
        activos.removeIf(quitar);
        pasivoCapital.removeIf(quitar);

        List<BalanceGeneralRow> out = new ArrayList<>();
        for (int i = 0; i < Math.max(activos.size(), pasivoCapital.size()); i++) {
            BalanceGeneralRow row = new BalanceGeneralRow();
            if (i < activos.size()) {
                row.setCuentaActivo((String) activos.get(i)[0]);
                row.setDescripcionActivo((String) activos.get(i)[1]);
                row.setSaldoActivo((BigDecimal) activos.get(i)[2]);
            }
            if (i < pasivoCapital.size()) {
                row.setCuentaPasivo((String) pasivoCapital.get(i)[0]);
                row.setDescripcionPasivo((String) pasivoCapital.get(i)[1]);
                row.setSaldoPasivo((BigDecimal) pasivoCapital.get(i)[2]);
            }
            out.add(row);
        }
        return out;
    }

    // Título de la sección con su total y, si se pide, debajo sus cuentas
    private void agregarSeccionBalance(List<Object[]> filas, String clave, String titulo, String patron, boolean acreedora,
            List<Object[]> cuentas, BigDecimal[] saldos, Map<String, BigDecimal> acumulados, BigDecimal extra, boolean conCuentas) {
        BigDecimal total = BigDecimal.ZERO;
        List<Object[]> detalle = new ArrayList<>();
        for (int i = 0; i < saldos.length; i++) {
            String cuenta = cuentaVisible(cuentas.get(i)[1]);
            if (!cuenta.matches(patron)) {
                continue;
            }
            total = total.add(saldos[i]);
            // 100, 200 y 300 ya salen como título de sección
            if (conCuentas && !cuenta.matches("[123]00")) {
                // Si dos cuentas se ven igual (102-1 y 102-001), cada una muestra solo lo suyo
                boolean repetida = (i > 0 && cuenta.equals(cuentaVisible(cuentas.get(i - 1)[1])))
                        || (i + 1 < saldos.length && cuenta.equals(cuentaVisible(cuentas.get(i + 1)[1])));
                BigDecimal saldo = aCentavos(repetida ? saldos[i] : acumulados.get(cuenta));
                StringBuilder sangria = new StringBuilder("   ");
                for (int n = cuenta.split("-").length; n > 1; n--) {
                    sangria.append("  ");
                }
                detalle.add(new Object[]{cuenta, sangria + (cuentas.get(i)[2] == null ? "" : cuentas.get(i)[2].toString()),
                    acreedora ? saldo.negate() : saldo});
            }
        }
        total = aCentavos(total);
        filas.add(new Object[]{clave, titulo, (acreedora ? total.negate() : total).add(extra)});
        filas.addAll(detalle);
    }

    // Saldo inicial de cada cuenta como cargo - abono. A un padre se le resta lo de sus subcuentas para no sumarlo dos veces.
    private Map<Integer, BigDecimal> saldosIniciales(Integer idUsuario) {
        @SuppressWarnings("unchecked")
        List<Object[]> cuentas = em.createNativeQuery(
                "SELECT id, numeroCuenta, naturaleza, saldoInicial FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl WHERE creadoPor = ?")
                .setParameter(1, idUsuario).getResultList();

        Set<String> existentes = new HashSet<>();
        for (Object[] r : cuentas) {
            existentes.add(cuentaVisible(r[1]));
        }
        // Primero las subcuentas, después sus padres
        cuentas.sort((a, b) -> cuentaVisible(b[1]).split("-").length - cuentaVisible(a[1]).split("-").length);

        Map<String, BigDecimal> deSubcuentas = new HashMap<>();
        Map<Integer, BigDecimal> out = new HashMap<>();
        for (Object[] r : cuentas) {
            String cuenta = cuentaVisible(r[1]);
            BigDecimal saldo = toBigDecimal(r[3]);
            BigDecimal hijos = deSubcuentas.containsKey(cuenta) ? deSubcuentas.remove(cuenta) : BigDecimal.ZERO;
            if (saldo.signum() == 0) {
                saldo = hijos;
            }
            String padre = cuentaPadre(cuenta);
            while (padre != null && !existentes.contains(padre)) {
                padre = cuentaPadre(padre);
            }
            if (padre != null) {
                deSubcuentas.merge(padre, saldo, BigDecimal::add);
            }
            String naturaleza = r[2] == null ? "" : r[2].toString().trim();
            boolean deudora = naturaleza.isEmpty() ? esCuentaDeudoraLibroMayor(cuenta) : "D".equalsIgnoreCase(naturaleza);
            BigDecimal propio = saldo.subtract(hijos);
            out.put(((Number) r[0]).intValue(), deudora ? propio : propio.negate());
        }
        return out;
    }

    //balanza de comprobación del mes para el XML del SAT cada fila numero de cuenta como está guardado, saldo incial, debe, haber, saldo final
    // Los saldos vean según la naturaleza de la cuenta y cadapadre suma sus subucnetas
    @PermitAll
    public List<Object[]> balanzaComprobacion(int anio, int mes, Integer idUsuario) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes - 1, 1);
        Date inicioMes = cal.getTime();
        cal.add(Calendar.MONTH, 1);
        Date inicioSiguiente = cal.getTime();

        Query q = em.createNativeQuery(
            "SELECT ct.id, ct.numeroCuenta, ct.naturaleza, " +
            "       SUM(CASE WHEN ph.fecha < ? THEN COALESCE(pl.cargo, 0) - COALESCE(pl.abono, 0) ELSE 0 END), " +
            "       SUM(CASE WHEN ph.fecha >= ? THEN COALESCE(pl.cargo, 0) ELSE 0 END), " +
            "       SUM(CASE WHEN ph.fecha >= ? THEN COALESCE(pl.abono, 0) ELSE 0 END) " +
            "FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
            "LEFT JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl ON pl.catalogoCuentasId = ct.id " +
            "LEFT JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph ON ph.id = pl.polizaHeaderId " +
            "      AND ph.fecha < ? AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
            "WHERE ct.creadoPor = ? " +
            "GROUP BY ct.id, ct.numeroCuenta, ct.naturaleza");
        q.setParameter(1, inicioMes, TemporalType.TIMESTAMP);
        q.setParameter(2, inicioMes, TemporalType.TIMESTAMP);
        q.setParameter(3, inicioMes, TemporalType.TIMESTAMP);
        q.setParameter(4, inicioSiguiente, TemporalType.TIMESTAMP);
        q.setParameter(5, idUsuario);
        q.setParameter(6, idUsuario);

        @SuppressWarnings("unchecked")
        List<Object[]> cuentas = q.getResultList();
        cuentas.sort(Comparator.comparing(r -> claveOrden(r[1])));
        Map<Integer, BigDecimal> iniciales = saldosIniciales(idUsuario);

        // Cuántas cuentas se ven igual sin ceros (102-1 y 102-001): esas muestran solo lo suyo
        Map<String, Integer> repetidas = new HashMap<>();
        for (Object[] r : cuentas) {
            repetidas.merge(cuentaVisible(r[1]), 1, Integer::sum);
        }
        Set<String> existentes = repetidas.keySet();
        List<BigDecimal[]> propios = new ArrayList<>();
        // Por cuenta: {saldo inicial como cargo - abono, debe, haber}, sumando lo de sus subcuentas
        Map<String, BigDecimal[]> acumulados = new HashMap<>();
        for (Object[] r : cuentas) {
            BigDecimal[] propio = {
                toBigDecimal(r[3]).add(iniciales.getOrDefault(((Number) r[0]).intValue(), BigDecimal.ZERO)),
                toBigDecimal(r[4]),
                toBigDecimal(r[5])};
            propios.add(propio);
            for (String c = cuentaVisible(r[1]); c != null; c = cuentaPadre(c)) {
                if (existentes.contains(c)) {
                    BigDecimal[] a = acumulados.computeIfAbsent(c, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
                    for (int k = 0; k < 3; k++) {
                        a[k] = a[k].add(propio[k]);
                    }
                }
            }
        }

        List<Object[]> out = new ArrayList<>();
        for (int i = 0; i < cuentas.size(); i++) {
            Object[] r = cuentas.get(i);
            String cuenta = cuentaVisible(r[1]);
            BigDecimal[] a = repetidas.get(cuenta) > 1 ? propios.get(i) : acumulados.get(cuenta);
            BigDecimal debe = aCentavos(a[1]);
            BigDecimal haber = aCentavos(a[2]);
            BigDecimal neto = aCentavos(a[0]);
            // Sin saldo ni movimientos no se reporta
            if (neto.signum() == 0 && debe.signum() == 0 && haber.signum() == 0) {
                continue;
            }
            String naturaleza = r[2] == null ? "" : r[2].toString().trim();
            boolean deudora = naturaleza.isEmpty() ? esCuentaDeudoraLibroMayor(cuenta) : "D".equalsIgnoreCase(naturaleza);
            BigDecimal inicial = deudora ? neto : neto.negate();
            BigDecimal fin = deudora ? inicial.add(debe).subtract(haber) : inicial.add(haber).subtract(debe);
            out.add(new Object[]{r[1].toString().trim(), inicial, debe, haber, fin});
        }
        return out;
    }

    private static String cuentaVisible(Object numero) {
        return numero == null ? "" : RnGcCatalogoCuentasTbl.sinCeros(numero.toString());
    }

    private static String cuentaPadre(String cuenta) {
        int guion = cuenta.lastIndexOf('-');
        return guion == -1 ? null : cuenta.substring(0, guion);
    }

    // Para que 102-2 salga antes que 102-10 aunque la cuenta se haya guardado sin ceros
    private static String claveOrden(Object numero) {
        StringBuilder clave = new StringBuilder();
        for (String bloque : cuentaVisible(numero).split("-")) {
            clave.append(String.format("%7s", bloque)).append('-');
        }
        return clave.toString();
    }

    private static BigDecimal aCentavos(BigDecimal importe) {
        return importe.setScale(2, java.math.RoundingMode.HALF_UP);
    }
    
    @PermitAll
    public List<AuxiliarCuentasRow> reporteAuxiliarCuentasPadreHijos(Date fechaDesde, Date fechaHasta, Integer idUsuario) {

        if (fechaDesde == null || fechaHasta == null || idUsuario == null) {
            return new ArrayList<>();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaHasta);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date fechaHastaMasUno = cal.getTime();

        String sql =
                "WITH movimientos AS ( " +
                "    SELECT " +
                "        ct.id, " +
                "        MAX(CASE WHEN ph.id IS NOT NULL THEN pl.fechaCreacion END) AS fechaCreacion, " +

                "        CASE " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN DATE_FORMAT(ph.fecha, '%Y%m') END) = 1 " +
                "                THEN MAX(CASE WHEN ph.id IS NOT NULL THEN DATE_FORMAT(ph.fecha, '%Y%m') END) " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN DATE_FORMAT(ph.fecha, '%Y%m') END) > 1 " +
                "                THEN 'VARIOS' " +
                "            ELSE '' " +
                "        END AS periodo, " +

                "        CASE " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN tp.id END) = 1 " +
                "                THEN MAX(CASE WHEN ph.id IS NOT NULL THEN tp.descripcion END) " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN tp.id END) > 1 " +
                "                THEN 'VARIOS' " +
                "            ELSE '' " +
                "        END AS tipoPoliza, " +

                "        CASE " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN ph.id END) = 1 " +
                "                THEN CAST(MAX(CASE WHEN ph.id IS NOT NULL THEN ph.numeroPoliza END) AS CHAR) " +
                "            WHEN COUNT(DISTINCT CASE WHEN ph.id IS NOT NULL THEN ph.id END) > 1 " +
                "                THEN 'VARIAS' " +
                "            ELSE '' " +
                "        END AS numeroPoliza, " +

                "        ct.numeroCuenta, " +
                "        ct.descripcionCuenta, " +
                "        COALESCE(SUM(CASE WHEN ph.id IS NOT NULL THEN COALESCE(pl.cargo, 0) ELSE 0 END), 0) AS totalCargo, " +
                "        COALESCE(SUM(CASE WHEN ph.id IS NOT NULL THEN COALESCE(pl.abono, 0) ELSE 0 END), 0) AS totalAbono " +
                "    FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
                "    LEFT JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl " +
                "        ON pl.catalogoCuentasId = ct.id " +
                "    LEFT JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph " +
                "        ON ph.id = pl.polizaHeaderId " +
                "       AND ph.fecha >= ? " +
                "       AND ph.fecha < ? " +
                "       AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
                "    LEFT JOIN rn_gc_db_test.rn_gc_tipo_poliza tp " +
                "        ON tp.id = ph.tipoPolizaId " +
                "    WHERE ct.creadoPor = ? " +
                "    GROUP BY " +
                "        ct.id, " +
                "        ct.numeroCuenta, " +
                "        ct.descripcionCuenta " +
                "), " +

                "padres AS ( " +
                "    SELECT " +
                "        ct.id, " +
                "        ct.numeroCuenta, " +
                "        ct.descripcionCuenta " +
                "    FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
                "    WHERE ct.creadoPor = ? " +
                "      AND ct.numeroCuenta NOT LIKE '%-%' " +
                "      AND EXISTS ( " +
                "          SELECT 1 " +
                "          FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl h " +
                "          WHERE h.creadoPor = ? " +
                "            AND h.numeroCuenta LIKE CONCAT(ct.numeroCuenta, '-%') " +
                "      ) " +
                ") " +

                "SELECT " +
                "    t.id, " +
                "    DATE_FORMAT(t.fechaCreacion, '%d-%m-%Y') AS fechaCreacion, " +
                "    t.periodo, " +
                "    t.tipoPoliza, " +
                "    t.numeroPoliza, " +
                "    t.numeroCuenta, " +
                "    t.descripcionCuenta, " +
                "    t.cargo, " +
                "    t.abono, " +
                "    t.importeEstadoResultado " +
                "FROM ( " +

                "    SELECT " +
                "        p.id, " +
                "        p.numeroCuenta AS cuentaOrden, " +
                "        0 AS ordenFila, " +
                "        NULL AS fechaCreacion, " +
                "        '' AS periodo, " +
                "        '' AS tipoPoliza, " +
                "        '' AS numeroPoliza, " +
                "        p.numeroCuenta, " +
                "        p.descripcionCuenta, " +
                "        0 AS cargo, " +
                "        0 AS abono, " +
                "        COALESCE(SUM(m.totalAbono - m.totalCargo), 0) AS importeEstadoResultado " +
                "    FROM padres p " +
                "    JOIN movimientos m " +
                "      ON m.numeroCuenta = p.numeroCuenta " +
                "      OR m.numeroCuenta LIKE CONCAT(p.numeroCuenta, '-%') " +
                "    GROUP BY " +
                "        p.id, " +
                "        p.numeroCuenta, " +
                "        p.descripcionCuenta " +

                "    UNION ALL " +

                "    SELECT " +
                "        m.id, " +
                "        p.numeroCuenta AS cuentaOrden, " +
                "        1 AS ordenFila, " +
                "        m.fechaCreacion, " +
                "        m.periodo, " +
                "        m.tipoPoliza, " +
                "        m.numeroPoliza, " +
                "        m.numeroCuenta, " +
                "        CONCAT('   ', m.descripcionCuenta) AS descripcionCuenta, " +
                "        m.totalCargo AS cargo, " +
                "        m.totalAbono AS abono, " +
                "        COALESCE(m.totalAbono - m.totalCargo, 0) AS importeEstadoResultado " +
                "    FROM padres p " +
                "    JOIN movimientos m " +
                "      ON m.numeroCuenta LIKE CONCAT(p.numeroCuenta, '-%') " +

                ") t " +
                "ORDER BY t.cuentaOrden, t.ordenFila, t.numeroCuenta";

        Query q = em.createNativeQuery(sql);

        int idx = 1;
        q.setParameter(idx++, fechaDesde, TemporalType.TIMESTAMP);
        q.setParameter(idx++, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);

        @SuppressWarnings("unchecked")
        List<Object[]> result = q.getResultList();

        List<AuxiliarCuentasRow> out = new ArrayList<>();

        for (Object[] r : result) {
            AuxiliarCuentasRow row = new AuxiliarCuentasRow();

            String numeroCuenta = r[5] == null ? "" : r[5].toString();
            boolean esPadre = numeroCuenta != null
                    && !numeroCuenta.trim().isEmpty()
                    && !numeroCuenta.contains("-");

            row.setId(r[0] == null ? null : ((Number) r[0]).intValue());

            if (esPadre) {
                row.setFechaCreacion("");
                row.setPeriodo("");
                row.setTipoPoliza("");
                row.setNumeroPoliza("");
            } else {
                row.setFechaCreacion(r[1] == null ? "" : r[1].toString());
                row.setPeriodo(r[2] == null ? "" : r[2].toString());
                row.setTipoPoliza(r[3] == null ? "" : r[3].toString());
                row.setNumeroPoliza(r[4] == null ? "" : r[4].toString());
            }

            row.setNumeroCuenta(RnGcCatalogoCuentasTbl.sinCeros(numeroCuenta));
            row.setDescripcionCuenta(r[6] == null ? "" : r[6].toString());
            row.setCargo(toBigDecimal(r[7]));
            row.setAbono(toBigDecimal(r[8]));
            row.setImporteEstadoResultado(toBigDecimal(r[9]));

            out.add(row);
        }

        return out;
    }
    
    @PermitAll
    public List<LibroMayorRow> reporteLibroMayor(Date fechaDesde, Date fechaHasta, Integer idUsuario) {

        if (fechaDesde == null || fechaHasta == null || idUsuario == null) {
            return new ArrayList<>();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaHasta);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date fechaHastaMasUno = cal.getTime();

        String sql =
                // Un renglón por cada mes del rango, aunque cruce de año (nov 2026 a feb 2027)
                "WITH RECURSIVE meses AS ( " +
                "    SELECT CAST(DATE_FORMAT(?, '%Y-%m-01') AS DATE) AS inicio " +
                "    UNION ALL SELECT inicio + INTERVAL 1 MONTH FROM meses WHERE inicio + INTERVAL 1 MONTH <= ? " +
                "), " +
                "m AS ( " +
                "    SELECT YEAR(inicio) * 100 + MONTH(inicio) AS mesNumero, " +
                "           ELT(MONTH(inicio), 'ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO', 'JULIO', " +
                "               'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE') AS mesNombre " +
                "    FROM meses " +
                "), " +

                "cuentas AS ( " +
                "    SELECT " +
                "        ct.id, " +
                "        TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) AS numeroCuenta, " +
                "        ct.descripcionCuenta " +
                "    FROM rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
                "    WHERE ct.creadoPor = ? " +
                "      AND EXISTS ( " +
                "          SELECT 1 " +
                "          FROM rn_gc_db_test.rn_gc_poliza_lineas_tbl plx " +
                "          INNER JOIN rn_gc_db_test.rn_gc_poliza_header_tbl phx " +
                "              ON phx.id = plx.polizaHeaderId " +
                "          WHERE plx.catalogoCuentasId = ct.id " +
                "            AND phx.fecha < ? " +
                "            AND phx.creadoPor = ? AND COALESCE(phx.estatus, 'V') <> 'C' " +
                "            AND plx.creadoPor = ? " +
                "      ) " +
                "), " +

                "saldo_inicial AS ( " +
                "    SELECT " +
                "        c.id AS cuentaId, " +
                "        CASE " +
                "            WHEN c.numeroCuenta LIKE '1%' " +
                "              OR c.numeroCuenta LIKE '5%' " +
                "              OR c.numeroCuenta LIKE '6%' " +
                "              OR c.numeroCuenta LIKE '7%' " +
                "            THEN COALESCE(SUM(CASE WHEN ph.id IS NOT NULL THEN COALESCE(pl.cargo, 0) - COALESCE(pl.abono, 0) ELSE 0 END), 0) " +
                "            ELSE COALESCE(SUM(CASE WHEN ph.id IS NOT NULL THEN COALESCE(pl.abono, 0) - COALESCE(pl.cargo, 0) ELSE 0 END), 0) " +
                "        END AS saldoInicial " +
                "    FROM cuentas c " +
                "    LEFT JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl " +
                "        ON pl.catalogoCuentasId = c.id " +
                "    LEFT JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph " +
                "        ON ph.id = pl.polizaHeaderId " +
                "       AND ph.fecha < ? " +
                "       AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
                "    WHERE pl.creadoPor = ? " +
                "       OR pl.creadoPor IS NULL " +
                "    GROUP BY c.id, c.numeroCuenta " +
                "), " +

                "mov_mensual AS ( " +
                "    SELECT " +
                "        c.id AS cuentaId, " +
                "        YEAR(ph.fecha) * 100 + MONTH(ph.fecha) AS mesNumero, " +
                "        COALESCE(SUM(COALESCE(pl.cargo, 0)), 0) AS cargo, " +
                "        COALESCE(SUM(COALESCE(pl.abono, 0)), 0) AS abono " +
                "    FROM cuentas c " +
                "    INNER JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl " +
                "        ON pl.catalogoCuentasId = c.id " +
                "    INNER JOIN rn_gc_db_test.rn_gc_poliza_header_tbl ph " +
                "        ON ph.id = pl.polizaHeaderId " +
                "    WHERE ph.fecha >= ? " +
                "      AND ph.fecha < ? " +
                "      AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
                "      AND pl.creadoPor = ? " +
                "    GROUP BY c.id, YEAR(ph.fecha) * 100 + MONTH(ph.fecha) " +
                ") " +

                "SELECT " +
                "    c.numeroCuenta, " +
                "    c.descripcionCuenta, " +
                "    m.mesNumero, " +
                "    m.mesNombre, " +
                "    COALESCE(si.saldoInicial, 0) AS saldoInicial, " +
                "    COALESCE(mm.cargo, 0) AS cargo, " +
                "    COALESCE(mm.abono, 0) AS abono, " +
                "    c.id " +
                "FROM cuentas c " +
                "CROSS JOIN m " +
                "LEFT JOIN saldo_inicial si " +
                "    ON si.cuentaId = c.id " +
                "LEFT JOIN mov_mensual mm " +
                "    ON mm.cuentaId = c.id " +
                "   AND mm.mesNumero = m.mesNumero " +
                "ORDER BY c.numeroCuenta, m.mesNumero";

        Query q = em.createNativeQuery(sql);

        int idx = 1;

        q.setParameter(idx++, fechaDesde, TemporalType.DATE);
        q.setParameter(idx++, fechaHasta, TemporalType.DATE);

        q.setParameter(idx++, idUsuario);

        q.setParameter(idx++, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);

        q.setParameter(idx++, fechaDesde, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);

        q.setParameter(idx++, fechaDesde, TemporalType.TIMESTAMP);
        q.setParameter(idx++, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);

        @SuppressWarnings("unchecked")
        List<Object[]> result = q.getResultList();

        List<LibroMayorRow> out = new ArrayList<>();
        Calendar desde = Calendar.getInstance();
        desde.setTime(fechaDesde);
        cal.setTime(fechaHasta);
        boolean variosAnios = desde.get(Calendar.YEAR) != cal.get(Calendar.YEAR);
        Map<Integer, BigDecimal> iniciales = saldosIniciales(idUsuario);

        String cuentaActual = null;
        String descripcionActual = null;

        BigDecimal saldoInicial = BigDecimal.ZERO;
        BigDecimal saldoAcumulado = BigDecimal.ZERO;
        BigDecimal totalCargo = BigDecimal.ZERO;
        BigDecimal totalAbono = BigDecimal.ZERO;

        for (Object[] r : result) {

            String numeroCuenta = r[0] == null ? "" : r[0].toString();
            String descripcionCuenta = r[1] == null ? "" : r[1].toString();
            int anioMes = r[2] == null ? 0 : ((Number) r[2]).intValue();
            Integer mesNumero = anioMes % 100;
            String mesNombre = (r[3] == null ? "" : r[3].toString()) + (variosAnios ? " " + anioMes / 100 : "");
            //polizas anteriores al rango + saldo inicial del catalogo
            BigDecimal inicialCatalogo = iniciales.getOrDefault(((Number) r[7]).intValue(), BigDecimal.ZERO);
            BigDecimal saldoInicialRow = toBigDecimal(r[4]).add(esCuentaDeudoraLibroMayor(numeroCuenta) ? inicialCatalogo : inicialCatalogo.negate());
            BigDecimal cargo = toBigDecimal(r[5]);
            BigDecimal abono = toBigDecimal(r[6]);

            if (cuentaActual == null || !cuentaActual.equals(numeroCuenta)) {

                if (cuentaActual != null) {
                    out.add(new LibroMayorRow(
                            cuentaActual,
                            descripcionActual,
                            "Totales",
                            99,
                            totalCargo,
                            totalAbono,
                            saldoAcumulado,
                            2
                    ));
                }

                cuentaActual = numeroCuenta;
                descripcionActual = descripcionCuenta;
                saldoInicial = saldoInicialRow;
                saldoAcumulado = saldoInicial;
                totalCargo = BigDecimal.ZERO;
                totalAbono = BigDecimal.ZERO;

                out.add(new LibroMayorRow(
                        cuentaActual,
                        descripcionActual,
                        "",
                        0,
                        null,
                        null,
                        saldoInicial,
                        0
                ));
            }

            BigDecimal movimientoMes;

            if (esCuentaDeudoraLibroMayor(numeroCuenta)) {
                movimientoMes = cargo.subtract(abono);
            } else {
                movimientoMes = abono.subtract(cargo);
            }

            saldoAcumulado = saldoAcumulado.add(movimientoMes);
            totalCargo = totalCargo.add(cargo);
            totalAbono = totalAbono.add(abono);

            out.add(new LibroMayorRow(
                    numeroCuenta,
                    descripcionCuenta,
                    mesNombre,
                    mesNumero,
                    cargo,
                    abono,
                    saldoAcumulado,
                    1
            ));
        }

        if (cuentaActual != null) {
            out.add(new LibroMayorRow(
                    cuentaActual,
                    descripcionActual,
                    "Totales",
                    99,
                    totalCargo,
                    totalAbono,
                    saldoAcumulado,
                    2
            ));
        }
        for (LibroMayorRow fila : out) {
            fila.setNumeroCuenta(RnGcCatalogoCuentasTbl.sinCeros(fila.getNumeroCuenta()));
        }
        return out;
    }
    
    @PermitAll
    public List<LibroDiarioRow> reporteLibroDiario(Date fechaDesde, Date fechaHasta, Integer idUsuario) {

        if (fechaDesde == null || fechaHasta == null || idUsuario == null) {
            return new ArrayList<>();
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaHasta);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date fechaHastaMasUno = cal.getTime();

        String sql =
                "SELECT " +
                "    ph.id AS polizaId, " +
                "    ph.fecha AS fechaPoliza, " +
                "    COALESCE(tp.descripcion, '') AS tipoPoliza, " +
                "    'Matriz' AS sucursal, " +
                "    pl.id AS lineaId, " +
                "    TRIM(LEADING '0' FROM TRIM(ct.numeroCuenta)) AS numeroCuenta, " +
                "    ct.descripcionCuenta, " +
                "    COALESCE(pl.cargo, 0) AS cargo, " +
                "    COALESCE(pl.abono, 0) AS abono, " +
                "    ph.numeroPoliza AS numeroPoliza " +
                "FROM rn_gc_db_test.rn_gc_poliza_header_tbl ph " +
                "INNER JOIN rn_gc_db_test.rn_gc_poliza_lineas_tbl pl " +
                "    ON pl.polizaHeaderId = ph.id " +
                "INNER JOIN rn_gc_db_test.rn_gc_catalogo_cuentas_tbl ct " +
                "    ON ct.id = pl.catalogoCuentasId " +
                "LEFT JOIN rn_gc_db_test.rn_gc_tipo_poliza tp " +
                "    ON tp.id = ph.tipoPolizaId " +
                "WHERE ph.fecha >= ? " +
                "  AND ph.fecha < ? " +
                "  AND ph.creadoPor = ? AND COALESCE(ph.estatus, 'V') <> 'C' " +
                "  AND pl.creadoPor = ? " +
                "  AND ct.creadoPor = ? " +
                "ORDER BY ph.fecha, ph.id, pl.id";

        Query q = em.createNativeQuery(sql);

        int idx = 1;
        q.setParameter(idx++, fechaDesde, TemporalType.TIMESTAMP);
        q.setParameter(idx++, fechaHastaMasUno, TemporalType.TIMESTAMP);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);
        q.setParameter(idx++, idUsuario);

        @SuppressWarnings("unchecked")
        List<Object[]> result = q.getResultList();

        List<LibroDiarioRow> out = new ArrayList<>();

        SimpleDateFormat sdf = new SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH);

        Integer polizaActual = null;
        String fechaActual = "";
        String tipoPolizaActual = "";
        String numeroPolizaActual = "";

        BigDecimal totalCargo = BigDecimal.ZERO;
        BigDecimal totalAbono = BigDecimal.ZERO;

        for (Object[] r : result) {

            Integer polizaId = r[0] == null ? null : ((Number) r[0]).intValue();
            Date fechaPolizaDate = (Date) r[1];
            String fechaPoliza = fechaPolizaDate != null ? sdf.format(fechaPolizaDate) : "";
            String tipoPoliza = r[2] == null ? "" : r[2].toString();
            String sucursal = r[3] == null ? "" : r[3].toString();
            String numeroCuenta = r[5] == null ? "" : r[5].toString();
            String descripcionCuenta = r[6] == null ? "" : r[6].toString();
            BigDecimal cargo = toBigDecimal(r[7]);
            BigDecimal abono = toBigDecimal(r[8]);

            if (polizaActual == null || !polizaActual.equals(polizaId)) {

                if (polizaActual != null) {
                    out.add(new LibroDiarioRow(
                            "",
                            tipoPolizaActual,
                            fechaActual,
                            numeroPolizaActual,
                            "",
                            "",
                            totalCargo,
                            totalAbono,
                            2
                    ));
                }

                polizaActual = polizaId;
                fechaActual = fechaPoliza;
                tipoPolizaActual = tipoPoliza;
                numeroPolizaActual = r[9] == null ? "" : r[9].toString();

                totalCargo = BigDecimal.ZERO;
                totalAbono = BigDecimal.ZERO;

                out.add(new LibroDiarioRow(
                        "",
                        tipoPolizaActual,
                        fechaActual,
                        numeroPolizaActual,
                        "",
                        "",
                        null,
                        null,
                        0
                ));
            }

            out.add(new LibroDiarioRow(
                    sucursal,
                    tipoPoliza,
                    fechaPoliza,
                    numeroPolizaActual,
                    RnGcCatalogoCuentasTbl.sinCeros(numeroCuenta),
                    descripcionCuenta,
                    cargo,
                    abono,
                    1
            ));

            totalCargo = totalCargo.add(cargo);
            totalAbono = totalAbono.add(abono);
        }

        if (polizaActual != null) {
            out.add(new LibroDiarioRow(
                    "",
                    tipoPolizaActual,
                    fechaActual,
                    numeroPolizaActual,
                    "",
                    "",
                    totalCargo,
                    totalAbono,
                    2
            ));
        }

        return out;
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }

        if (o instanceof BigDecimal) {
            return (BigDecimal) o;
        }

        if (o instanceof Number) {
            return BigDecimal.valueOf(((Number) o).doubleValue());
        }

        try {
            return new BigDecimal(o.toString());
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private boolean esCuentaDeudoraLibroMayor(String numeroCuenta) {
        if (numeroCuenta == null) {
            return true;
        }

    String c = numeroCuenta.trim();

    return c.startsWith("1")
            || c.startsWith("5")
            || c.startsWith("6")
            || c.startsWith("7");
    }
    public List<RnGcCatalogoCuentasTbl> obtenerCreadoPorLista(List<Integer> ids){
        List<RnGcCatalogoCuentasTbl> lista = null; 
        try {
            lista = em.createQuery("SELECT r FROM RnGcCatalogoCuentasTbl r WHERE r.creadoPor IN :ids", RnGcCatalogoCuentasTbl.class).setParameter("ids", ids).getResultList();
        } catch (NoResultException ex){
            System.out.println("No hay cuentas para ese grupo de usuarios :(");
        }
        return lista; 
    }
    
    /**
     * Guarda varias cuentas en una sola transacción.
     * Si una falla, se revierte todo y no queda ninguna guardada.
     */
    public void crearVarias(List<RnGcCatalogoCuentasTbl> cuentas) {
        for (RnGcCatalogoCuentasTbl c : cuentas) {
            em.persist(c);
        }
        em.flush();
    }
    //Cuantos renglones de poliza usan esta cuenta
    public long contarMovimientos(RnGcCatalogoCuentasTbl cuenta) {
        Long n = em.createQuery(
                "SELECT COUNT(l) FROM RnGcPolizaLineasTbl l WHERE l.catalogoCuentasId = :cuenta", Long.class)
            .setParameter("cuenta", cuenta)
            .getSingleResult();
        return n == null ? 0 : n;
    }
}
