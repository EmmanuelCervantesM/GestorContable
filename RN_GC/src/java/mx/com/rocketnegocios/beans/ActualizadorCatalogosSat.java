package mx.com.rocketnegocios.beans;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.Asynchronous;
import javax.ejb.EJB;
import javax.ejb.Lock;
import javax.ejb.LockType;
import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Catalogo;
import mx.com.rocketnegocios.util.listanegra.DescargaSat;

/**
 * Mantiene al día los catálogos de {@link Catalogo} con el archivo del CFDI que publica el SAT. Cada mañana mira
 * en la página del Anexo 20 cuál es el vigente y solo lo baja si no es el último que se cargó. El
 * resultado queda en la bitácora de «Actualización automática»; si falla, se vuelve a intentar al otro día.
 */
@Singleton
@Lock(LockType.WRITE)
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class ActualizadorCatalogosSat {

    private static final Logger LOG = Logger.getLogger(ActualizadorCatalogosSat.class.getName());

    public static final String FUENTE = "Catálogos CFDI";
    /**
     * Último archivo contra el que se revisaron a mano los catálogos que no se actualizan solos. Se cambia al
     * volver a revisarlos; mientras, la bitácora dice cuáles se publicaron después.
     */
    static final String COMPARADO_A_MANO = "20261001";
    /** Un archivo con menos de esta fracción de lo guardado está incompleto y no se carga. */
    static final double MINIMO_REGISTROS = 0.9;

    @EJB
    private ListaNegraService bitacora;
    @EJB
    private CatalogosSatService catalogos;

    @Schedule(minute = "10", hour = "7", persistent = false)
    public void revisar() {
        revisar(false);
    }

    private void revisar(boolean aunqueYaEsteCargado) {
        File archivo = null;
        try {
            String pagina = new String(DescargaSat.bajar(CatalogoCfdiSat.URL_PAGINA), StandardCharsets.ISO_8859_1);
            String vigente = CatalogoCfdiSat.fechaVigente(pagina);
            if (vigente == null) {
                error("La página del Anexo 20 no enlaza ningún catálogo del CFDI 4.0; revise si el SAT la cambió.");
                return;
            }
            RnGcListaNegraRevisionTbl previa = bitacora.revision(FUENTE);
            boolean cargado = previa != null && RnGcListaNegraRevisionTbl.OK.equals(previa.getEstado())
                    && previa.getMarca() != null && vigente.compareTo(previa.getMarca()) <= 0;
            if (cargado && !aunqueYaEsteCargado) {
                // Se conserva el resultado de la última carga: dice qué catálogos faltan de revisar a mano.
                bitacora.registrarRevision(FUENTE, null, RnGcListaNegraRevisionTbl.OK, null, previa.getMensaje());
                return;
            }
            archivo = File.createTempFile("catCFDI", ".xls");
            DescargaSat.bajarA(CatalogoCfdiSat.url(vigente), archivo);
            cargar(CatalogoCfdiSat.leer(archivo), vigente);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Falló la actualización de los catálogos del SAT", ex);
            error(ex.getClass().getSimpleName() + ": " + ex.getMessage());
        } finally {
            if (archivo != null && !archivo.delete()) {
                archivo.deleteOnExit();
            }
        }
    }

    /** «Revisar ahora»: en segundo plano, y vuelve a comparar todo aunque el archivo ya se haya cargado. */
    @Asynchronous
    public void revisarAhora() {
        revisar(true);
    }

    private void cargar(CatalogoCfdiSat.Contenido c, String fecha) throws ParseException {
        Map<Catalogo, Long> guardadas = new EnumMap<>(Catalogo.class);
        for (Catalogo catalogo : Catalogo.values()) {
            guardadas.put(catalogo, catalogos.contar(catalogo));
        }
        String motivo = motivoParaNoCargar(c, guardadas);
        if (motivo != null) {
            error("El catálogo del " + dia(fecha) + " no se cargó: " + motivo);
            return;
        }
        List<String> cambios = new ArrayList<>();
        List<String> fallas = new ArrayList<>();
        for (Catalogo catalogo : Catalogo.values()) {
            try {
                CatalogosSatService.Resumen r = catalogos.guardar(catalogo, c.getClaves(catalogo), c.getVersion(catalogo),
                        ActualizadorListasNegras.USUARIO_SISTEMA);
                if (r.getNuevas() + r.getCorregidas() > 0) {
                    cambios.add(catalogo.getNombre() + " (" + r.getNuevas() + " altas y " + r.getCorregidas() + " correcciones)");
                }
            } catch (Exception ex) { // los demás catálogos se guardan; este se reintenta al otro día
                LOG.log(Level.WARNING, "No se guardó el catálogo del SAT: " + catalogo.getNombre(), ex);
                fallas.add(catalogo.getNombre());
            }
        }
        List<String> otros = c.otrosPublicadosDespuesDe(new SimpleDateFormat("yyyyMMdd").parse(COMPARADO_A_MANO));
        String mensaje = "Catálogo del " + dia(fecha) + ". "
                + (cambios.isEmpty() ? "Sin cambios." : "Cambiaron: " + String.join(", ", cambios) + ".")
                + (otros.isEmpty() ? "" : " Hay que revisar a mano: " + String.join(", ", otros) + ".");
        if (fallas.isEmpty()) {
            bitacora.registrarRevision(FUENTE, null, RnGcListaNegraRevisionTbl.OK, fecha, mensaje);
        } else {
            error("No se guardaron: " + String.join(", ", fallas) + ". " + mensaje);
        }
    }

    static String motivoParaNoCargar(CatalogoCfdiSat.Contenido c, Map<Catalogo, Long> guardadas) {
        if (!c.getErrores().isEmpty()) {
            return "trae " + c.getErrores().size() + " claves con otro formato, por ejemplo " + c.getErrores().get(0) + ".";
        }
        for (Map.Entry<Catalogo, Long> g : guardadas.entrySet()) {
            int leidas = c.getClaves(g.getKey()).size();
            if (leidas == 0 || leidas < g.getValue() * MINIMO_REGISTROS) {
                return "de " + g.getKey().getNombre() + " trae " + leidas + " claves y hay " + g.getValue() + " guardadas.";
            }
        }
        return null;
    }

    private void error(String mensaje) {
        try {
            bitacora.registrarRevision(FUENTE, null, RnGcListaNegraRevisionTbl.ERROR, null, mensaje);
        } catch (Exception otra) {
            LOG.log(Level.SEVERE, "No se pudo guardar la revisión de los catálogos del SAT", otra);
        }
    }

    /** De AAAAMMDD a dd/MM/aaaa. */
    private static String dia(String fecha) {
        return fecha.substring(6) + "/" + fecha.substring(4, 6) + "/" + fecha.substring(0, 4);
    }
}
