/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mx.com.rocketnegocios.beans;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.entities.RnGcTipoListaNegraTbl;
import mx.com.rocketnegocios.util.listanegra.ListaNegraCsv;

/**
 *
 * @author LenovoZ40
 */
@Stateless
public class RnGcListaNegraTblFacade extends AbstractFacade<RnGcListaNegraTbl> {

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Override
    protected EntityManager getEntityManager() {
        return em;
    }

    public RnGcListaNegraTblFacade() {
        super(RnGcListaNegraTbl.class);
    }
    
    public List<RnGcListaNegraTbl> obtenerXTipoListaNegra(RnGcTipoListaNegraTbl tipoListaNegra){
        List<RnGcListaNegraTbl> listaNegra = new ArrayList<>();
        try{
            listaNegra = em.createNamedQuery("RnGcListaNegraTbl.findByTipoLista", RnGcListaNegraTbl.class)
                    .setParameter("idTipoLista", tipoListaNegra)
                    .getResultList();
        }catch(NoResultException ex){
            System.out.println("No hay datos con el tipo lista negra: " + tipoListaNegra);
        }
        return listaNegra;
    }
    
    public List<RnGcListaNegraTbl> obtenerActivos(){
        List<RnGcListaNegraTbl> listaNegra = new ArrayList<>();
        try{
            listaNegra = em.createNamedQuery("RnGcListaNegraTbl.findAll", RnGcListaNegraTbl.class)
                    .getResultList();
        }catch(NoResultException ex){
            System.out.println("No se encontraron datos activos");
        }
        return listaNegra;
    }
    
    public List<RnGcListaNegraTbl> obtenerXRfc(String rfc){
        List<RnGcListaNegraTbl> listaNegra = new ArrayList<>();
        String limpio = ListaNegraCsv.limpiarRfc(rfc);
        if (limpio.isEmpty() || ListaNegraCsv.esRfcGenerico(limpio)) {
            return listaNegra; // CTR-12: ni un RFC vacío ni uno genérico deben traer registros
        }
        try{
            listaNegra = em.createNamedQuery("RnGcListaNegraTbl.findByRfc", RnGcListaNegraTbl.class)
                    .setParameter("rfc", limpio)
                    .getResultList();
        }catch(NoResultException ex){
            System.out.println("No se encontraron datos activos");
        }
        return listaNegra;
    }
    
    /**
     * CTR-12: registros activos cuyo nombre contiene el texto (sin distinguir mayúsculas ni
     * espacios de más), incluidos los que el SAT publica sin RFC.
     */
    public List<RnGcListaNegraTbl> obtenerXNombre(String nombre){
        List<RnGcListaNegraTbl> listaNegra = new ArrayList<>();
        String patron = patronNombre(nombre);
        if (patron == null) {
            return listaNegra;
        }
        try{
            listaNegra = em.createQuery("SELECT r FROM RnGcListaNegraTbl r WHERE UPPER(r.nombreContribuyente) LIKE :patron ESCAPE '!'"
                    + " AND r.estado = 'A' ORDER BY r.nombreContribuyente", RnGcListaNegraTbl.class)
                    .setParameter("patron", patron)
                    .getResultList();
        }catch(NoResultException ex){
            System.out.println("No se encontraron datos activos");
        }
        return listaNegra;
    }

    /** Patrón LIKE "contiene" en mayúsculas, con %, _ y ! escapados; null si no hay texto. */
    static String patronNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return null;
        }
        String t = nombre.replaceAll("\\s+", " ").trim().toUpperCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + t + "%";
    }

}
