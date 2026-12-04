package mx.com.rocketnegocios.beans;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import org.eclipse.persistence.internal.jpa.EJBQueryImpl;
import org.eclipse.persistence.jpa.JpaHelper;
import org.eclipse.persistence.queries.DatabaseQuery;
import org.eclipse.persistence.sessions.server.Server;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * R5: el reenvío busca el XML pendiente por el id del recibo. Abre la unidad de persistencia real en
 * modo {@code validation-only} (mapea las entidades sin conectarse a la BD) y compila el JPQL de la
 * búsqueda: el tipo que espera su parámetro es el que revisa {@code setParameter}. Antes esperaba el
 * recibo completo y recibía un {@code int}, así que el reenvío nunca encontraba el XML.
 */
public class LigasPorIdReciboTest {

    private EntityManagerFactory emf;
    private Server sesion;

    @BeforeClass
    public void abrir() {
        Map<String, String> p = new HashMap<>();
        p.put("javax.persistence.transactionType", "RESOURCE_LOCAL");
        p.put("javax.persistence.jtaDataSource", "");
        p.put("eclipselink.validation-only", "true");
        p.put("eclipselink.target-database", "MySQL");
        p.put("eclipselink.logging.level", "OFF");
        emf = Persistence.createEntityManagerFactory("RN_GCPU", p);
        sesion = JpaHelper.getServerSession(emf);
    }

    @AfterClass(alwaysRun = true)
    public void cerrar() {
        if (emf != null) {
            emf.close();
        }
    }

    @Test
    public void elParametroEsElIdDelReciboNoLaEntidad() {
        DatabaseQuery q = EJBQueryImpl.buildEJBQLDatabaseQuery(RnGcNomTrabajadorCfdisTblFacade.JPQL_LIGA_POR_ID_RECIBO,
                (org.eclipse.persistence.internal.sessions.AbstractSession) sesion);
        assertEquals(q.getArguments(), java.util.Collections.singletonList("id"));
        Class<?> tipo = q.getArgumentTypes().get(0);
        assertTrue(tipo == Integer.class || tipo == int.class, "el parámetro id espera " + tipo.getName());
    }
}
