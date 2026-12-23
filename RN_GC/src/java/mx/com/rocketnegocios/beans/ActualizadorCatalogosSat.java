package mx.com.rocketnegocios.beans;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.List;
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
import mx.com.rocketnegocios.util.listanegra.DescargaSat;

/**
 * Mantiene al día las patentes y los pedimentos con el catálogo del CFDI que publica el SAT. Cada mañana mira
 * en la página del Anexo 20 cuál es el archivo vigente y solo lo baja si no es el último que se cargó. El
 * resultado queda en la bitácora de «Actualización automática»; si falla, se vuelve a intentar al otro día.
 */
@Singleton
@Lock(LockType.WRITE)
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class ActualizadorCatalogosSat {

    private static final Logger LOG = Logger.getLogger(ActualizadorCatalogosSat.class.getName());

    public static final String FUENTE = "Catálogos CFDI";
    /** Último archivo que se comparó completo a mano (22/12/2026); desde ahí se avisa qué más cambió. */
    static final String COMPARADO_A_MANO = "20261001";
    /** Un archivo con menos de esta fracción de lo guardado está incompleto y no se carga. */
    static final double MINIMO_REGISTROS = 0.9;

    @EJB
    private ListaNegraService bitacora;
    @EJB
    private CatalogosSatService catalogos;

    @Schedule(minute = "10", hour = "7", persistent = false)
    public void revisar() {
        File archivo = null;
        try {
            String pagina = new String(DescargaSat.bajar(CatalogoCfdiSat.URL_PAGINA), StandardCharsets.ISO_8859_1);
            String vigente = CatalogoCfdiSat.fechaVigente(pagina);
            if (vigente == null) {
                error("La página del Anexo 20 no enlaza ningún catálogo del CFDI 4.0; revise si el SAT la cambió.");
                return;
            }
            RnGcListaNegraRevisionTbl previa = bitacora.revision(FUENTE);
            String cargado = previa == null ? null : previa.getMarca();
            if (cargado != null && vigente.compareTo(cargado) <= 0) {
                // Se conserva el resultado de la última carga: dice qué catálogos faltan de revisar a mano.
                bitacora.registrarRevision(FUENTE, null, RnGcListaNegraRevisionTbl.OK, null,
                        RnGcListaNegraRevisionTbl.OK.equals(previa.getEstado()) ? previa.getMensaje()
                        : "Sin cambios; el catálogo del SAT es el del " + dia(cargado) + ".");
                return;
            }
            archivo = File.createTempFile("catCFDI", ".xls");
            DescargaSat.bajarA(CatalogoCfdiSat.url(vigente), archivo);
            cargar(CatalogoCfdiSat.leer(archivo), vigente, cargado == null ? COMPARADO_A_MANO : cargado);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Falló la actualización de los catálogos del SAT", ex);
            error(ex.getClass().getSimpleName() + ": " + ex.getMessage());
        } finally {
            if (archivo != null && !archivo.delete()) {
                archivo.deleteOnExit();
            }
        }
    }

    /** «Revisar ahora»: lo mismo, en segundo plano. */
    @Asynchronous
    public void revisarAhora() {
        revisar();
    }

    private void cargar(CatalogoCfdiSat.Contenido c, String fecha, String anterior) throws ParseException {
        String motivo = motivoParaNoCargar(c, catalogos.contarPatentes(), catalogos.contarPedimentos());
        if (motivo != null) {
            error("El catálogo del " + dia(fecha) + " no se cargó: " + motivo);
            return;
        }
        CatalogosSatService.Resumen patentes = catalogos.guardarPatentes(c.getPatentes(), c.getVersionPatentes(),
                ActualizadorListasNegras.USUARIO_SISTEMA);
        CatalogosSatService.Resumen pedimentos = catalogos.guardarPedimentos(c.getPedimentos(), c.getVersionPedimentos(),
                ActualizadorListasNegras.USUARIO_SISTEMA);
        List<String> otros = c.otrosPublicadosDespuesDe(new SimpleDateFormat("yyyyMMdd").parse(anterior));
        bitacora.registrarRevision(FUENTE, null, RnGcListaNegraRevisionTbl.OK, fecha,
                "Cargado el catálogo del " + dia(fecha) + ". Patentes: " + patentes.getNuevas() + " nuevas y "
                + patentes.getCorregidas() + " corregidas. Pedimentos: " + pedimentos.getNuevas() + " nuevos y "
                + pedimentos.getCorregidas() + " corregidos. "
                + (otros.isEmpty() ? "Los demás catálogos no cambiaron desde el " + dia(anterior) + "."
                        : "También cambiaron, y hay que revisarlos a mano: " + String.join(", ", otros) + "."));
    }

    static String motivoParaNoCargar(CatalogoCfdiSat.Contenido c, long patentes, long pedimentos) {
        if (!c.getErrores().isEmpty()) {
            return "trae " + c.getErrores().size() + " claves con otro formato, por ejemplo " + c.getErrores().get(0) + ".";
        }
        if (c.getPatentes().isEmpty() || c.getPatentes().size() < patentes * MINIMO_REGISTROS) {
            return "trae " + c.getPatentes().size() + " patentes y hay " + patentes + " guardadas.";
        }
        if (c.getPedimentos().isEmpty() || c.getPedimentos().size() < pedimentos * MINIMO_REGISTROS) {
            return "trae " + c.getPedimentos().size() + " pedimentos y hay " + pedimentos + " guardados.";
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
