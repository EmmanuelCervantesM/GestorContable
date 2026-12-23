package mx.com.rocketnegocios.beans;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcNumpedimentoaduanaTbl;
import mx.com.rocketnegocios.entities.RnGcPatenteaduanalTbl;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Clave;

/**
 * Guarda los catálogos leídos del SAT: agrega las claves nuevas y corrige la vigencia de las que cambiaron.
 * No borra ninguna. Cada catálogo va en su transacción: se guarda completo o no se guarda.
 */
@Stateless
@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
public class CatalogosSatService {

    private static final String VERSION_CFDI = "4.0";

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    /** Cuántas claves se agregaron y cuántas se corrigieron. */
    public static class Resumen {

        private int nuevas;
        private int corregidas;

        public int getNuevas() {
            return nuevas;
        }

        public int getCorregidas() {
            return corregidas;
        }
    }

    public long contarPatentes() {
        return em.createQuery("SELECT COUNT(p) FROM RnGcPatenteaduanalTbl p", Long.class).getSingleResult();
    }

    public long contarPedimentos() {
        return em.createQuery("SELECT COUNT(p) FROM RnGcNumpedimentoaduanaTbl p", Long.class).getSingleResult();
    }

    public Resumen guardarPatentes(List<Clave> claves, String version, int idUsuario) {
        Map<String, RnGcPatenteaduanalTbl> guardadas = new HashMap<>();
        for (RnGcPatenteaduanalTbl p : em.createQuery("SELECT p FROM RnGcPatenteaduanalTbl p", RnGcPatenteaduanalTbl.class).getResultList()) {
            guardadas.put(p.getCPatenteAduanal(), p);
        }
        Resumen r = new Resumen();
        Date ahora = new Date();
        for (Clave c : claves) {
            RnGcPatenteaduanalTbl p = guardadas.get(c.getClave());
            boolean nueva = p == null;
            if (nueva) {
                p = new RnGcPatenteaduanalTbl();
                p.setCPatenteAduanal(c.getClave());
                p.setCreadoPor(idUsuario);
                p.setFechaCreacion(ahora);
            } else if (mismoDia(p.getFechaInicioVigencia(), c.getInicio()) && mismoDia(p.getFechaFinVigencia(), c.getFin())) {
                continue;
            }
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setVersionCFDI(VERSION_CFDI);
            p.setVersionCatalogo(corta(version));
            p.setUltimaActualizacionPor(idUsuario);
            p.setUltimaFechaActualizacion(ahora);
            contar(r, nueva, p);
        }
        return r;
    }

    public Resumen guardarPedimentos(List<Clave> claves, String version, int idUsuario) {
        Map<String, RnGcNumpedimentoaduanaTbl> guardados = new HashMap<>();
        for (RnGcNumpedimentoaduanaTbl p : em.createQuery("SELECT p FROM RnGcNumpedimentoaduanaTbl p", RnGcNumpedimentoaduanaTbl.class).getResultList()) {
            guardados.put(p.getCAduana() + "|" + p.getPatente() + "|" + p.getEjercicio(), p);
        }
        Resumen r = new Resumen();
        Date ahora = new Date();
        for (Clave c : claves) {
            RnGcNumpedimentoaduanaTbl p = guardados.get(c.getClave());
            boolean nueva = p == null;
            if (nueva) {
                String[] partes = c.getClave().split("\\|");
                p = new RnGcNumpedimentoaduanaTbl();
                p.setCAduana(partes[0]);
                p.setPatente(partes[1]);
                p.setEjercicio(partes[2]);
                p.setCreadoPor(idUsuario);
                p.setFechaCreacion(ahora);
            } else if (Objects.equals(p.getCantidad(), c.getCantidad()) && mismoDia(p.getFechaInicioVigencia(), c.getInicio())
                    && mismoDia(p.getFechaFinVigencia(), c.getFin())) {
                continue;
            }
            p.setCantidad(c.getCantidad());
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setVersionCFDI(VERSION_CFDI);
            p.setVersionCatalogo(corta(version));
            p.setUltimaActualizacionPor(idUsuario);
            p.setUltimaFechaActualizacion(ahora);
            contar(r, nueva, p);
        }
        return r;
    }

    private void contar(Resumen r, boolean nueva, Object fila) {
        if (nueva) {
            em.persist(fila);
            r.nuevas++;
        } else {
            r.corregidas++; // ya está administrada: se guarda al confirmar
        }
    }

    /** La columna versionCatalogo es varchar(4): de «131.0» queda «131». */
    static String corta(String version) {
        if (version == null || version.length() <= 4) {
            return version;
        }
        String entera = version.replaceAll("\\..*$", "");
        return entera.length() <= 4 ? entera : null;
    }

    static boolean mismoDia(Date a, Date b) {
        if (a == null || b == null) {
            return a == b;
        }
        return new java.sql.Date(a.getTime()).toString().equals(new java.sql.Date(b.getTime()).toString());
    }
}
