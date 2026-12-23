package mx.com.rocketnegocios.beans;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcEstadosTbl;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Catalogo;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Clave;
import mx.com.rocketnegocios.util.catalogos.TablaCatalogo;

/**
 * Guarda los catálogos leídos del SAT: agrega las claves nuevas y corrige las que cambiaron. No borra ninguna.
 * Cada catálogo va en su transacción: se guarda completo o no se guarda.
 */
@Stateless
@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
public class CatalogosSatService {

    /** Cuántas filas se traen de una vez para corregirlas. */
    private static final int LOTE = 500;
    private static final Charset CONEXION = Charset.forName("windows-1252");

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

    public long contar(Catalogo catalogo) {
        return em.createQuery(TablaCatalogo.de(catalogo, null).get(0).consultaCuenta(), Long.class).getSingleResult();
    }

    public Resumen guardar(Catalogo catalogo, List<Clave> claves, String version, int idUsuario) {
        Resumen r = new Resumen();
        for (TablaCatalogo<?> tabla : TablaCatalogo.de(catalogo, catalogo == Catalogo.MUNICIPIOS ? estadosDeMexico() : null)) {
            guardar(tabla, claves, version, idUsuario, r);
        }
        return r;
    }

    private Map<String, RnGcEstadosTbl> estadosDeMexico() {
        Map<String, RnGcEstadosTbl> estados = new HashMap<>();
        for (RnGcEstadosTbl e : em.createQuery("SELECT e FROM RnGcEstadosTbl e WHERE e.cPais = 'MEX'", RnGcEstadosTbl.class).getResultList()) {
            estados.put(e.getCEstado(), e);
        }
        return estados;
    }

    private <T> void guardar(TablaCatalogo<T> tabla, List<Clave> claves, String version, int idUsuario, Resumen r) {
        Map<String, Object[]> guardadas = new HashMap<>();
        for (Object[] fila : em.createQuery(tabla.consulta(), Object[].class).getResultList()) {
            guardadas.put(clave(fila, tabla.getColumnasClave()), fila);
        }
        Date ahora = new Date();
        Map<Integer, Clave> cambios = new HashMap<>();
        for (Clave c : claves) {
            Object[] fila = guardadas.get(c.getClave());
            if (fila != null) {
                if (!iguales(fila, 1 + tabla.getColumnasClave(), tabla.valores(c), c)) {
                    cambios.put((Integer) fila[0], c);
                }
            } else if (tabla.agregaNuevas()) {
                T nueva = tabla.nueva(c.getClave().split("\\|"), idUsuario, ahora);
                tabla.escribir(nueva, tabla.valores(c), c, version, idUsuario, ahora);
                em.persist(nueva);
                r.nuevas++;
            }
        }
        List<Integer> ids = new ArrayList<>(cambios.keySet());
        for (int i = 0; i < ids.size(); i += LOTE) {
            List<Integer> lote = ids.subList(i, Math.min(i + LOTE, ids.size()));
            for (T fila : em.createQuery("SELECT p FROM " + tabla.getEntidad().getSimpleName() + " p WHERE p.id IN :ids", tabla.getEntidad())
                    .setParameter("ids", lote).getResultList()) {
                Clave c = cambios.get((Integer) em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(fila));
                tabla.escribir(fila, tabla.valores(c), c, version, idUsuario, ahora); // está administrada: se guarda al confirmar
                r.corregidas++;
            }
        }
    }

    private static String clave(Object[] fila, int columnas) {
        StringBuilder clave = new StringBuilder(texto(fila[1]));
        for (int i = 2; i <= columnas; i++) {
            clave.append('|').append(texto(fila[i]));
        }
        return clave.toString();
    }

    /** Compara los datos y, si la tabla la tiene, la vigencia. Vacío y {@code null} son lo mismo. */
    static boolean iguales(Object[] fila, int desde, String[] valores, Clave c) {
        for (int i = 0; i < valores.length; i++) {
            if (!guardable(texto(fila[desde + i])).equals(guardable(texto(valores[i])))) {
                return false;
            }
        }
        Object[] vigencia = Arrays.copyOfRange(fila, desde + valores.length, fila.length);
        return vigencia.length == 0
                || (mismoDia((Date) vigencia[0], c.getInicio()) && mismoDia((Date) vigencia[1], c.getFin()));
    }

    /** Como queda al guardarlo: la conexión puede ser latin1 y cambia por «?» signos como «Ω» o «⁻». */
    private static String guardable(String texto) {
        return new String(texto.getBytes(CONEXION), CONEXION);
    }

    static String texto(Object valor) {
        if (valor instanceof Boolean) {
            return (Boolean) valor ? "1" : "0";
        }
        return valor == null ? "" : valor.toString();
    }

    static boolean mismoDia(Date a, Date b) {
        if (a == null || b == null) {
            return a == b;
        }
        return new java.sql.Date(a.getTime()).toString().equals(new java.sql.Date(b.getTime()).toString());
    }
}
