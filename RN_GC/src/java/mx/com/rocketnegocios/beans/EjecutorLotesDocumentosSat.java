package mx.com.rocketnegocios.beans;

import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.Resource;
import javax.ejb.Asynchronous;
import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.enterprise.concurrent.ManagedExecutorService;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatJobTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.SatDocsAuto.AlmacenDocumentosSat;
import mx.com.rocketnegocios.util.SatDocsAuto.GeneradorDocumentosSat;
import mx.com.rocketnegocios.util.SatDocsAuto.ReintentosDocumentosSat;
import mx.com.rocketnegocios.util.SatDocsAuto.ValidacionFiel;
import org.openqa.selenium.UnhandledAlertException;

/**
 * Ejecuta en segundo plano los trabajos de un lote, al mismo tiempo, con el
 * mismo flujo Selenium que antes corria dentro de la peticion JSF. Como cada
 * corrida abre un Chrome headless de 2-4 minutos, se limita a
 * {@link #MAX_SESIONES_CHROME} sesiones simultaneas en todo el servidor.
 *
 * Sin transaccion propia (igual que VerificadorDescargaSat): cada
 * actualizacion de estado se guarda en su propia transaccion del facade.
 */
@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class EjecutorLotesDocumentosSat {

    private static final Logger LOG = Logger.getLogger(EjecutorLotesDocumentosSat.class.getName());

    /** Sesiones de Chrome headless simultaneas permitidas en el servidor. */
    public static final int MAX_SESIONES_CHROME = 2;

    private static final Semaphore SESIONES_CHROME = new Semaphore(MAX_SESIONES_CHROME, true);

    /** Mensaje cuando no se reconoce la causa del error. */
    static final String MENSAJE_ERROR_GENERICO = "Ocurrió un problema en el portal del SAT. Verifica que tu FIEL esté vigente e intenta de nuevo más tarde.";

    /** Mensaje cuando el portal del SAT no responde a tiempo (no es culpa de la FIEL). */
    static final String MENSAJE_SAT_SIN_RESPUESTA = "El portal del SAT no respondió a tiempo. El problema es del SAT, no de tu FIEL; intenta de nuevo más tarde.";

    /** Largo maximo del texto de una alerta del SAT que se guarda (la columna mensaje es de 500). */
    private static final int MAX_TEXTO_ALERTA = 300;

    @EJB
    private DespachadorDocumentosSat despachador;

    @EJB
    private RnGcDocumentosSatJobTblFacade jobsFacade;

    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    @EJB
    private RnGcCertificadosTblFacade certificadosFacade;

    @EJB
    private NotificadorCorreoDocumentosSat notificadorCorreo;

    @Resource(lookup = "java:comp/DefaultManagedExecutorService")
    private ManagedExecutorService hilos;

    @Asynchronous
    public void ejecutarLote(String lote, Integer usuarioId) {
        try {
            List<Integer> ids = despachador.tomarLote(lote);
            if (ids.isEmpty()) {
                return;
            }
            // Constancia y Opinión entran por servidores de login distintos del SAT y
            // cada una abre su propio Chrome: juntas tardan lo que la más lenta.
            ejecutarEnParalelo(ids, hilos, jobId -> ejecutarTrabajo(jobId, usuarioId));
            try {
                notificadorCorreo.notificarLoteTerminado(usuarioId, jobsFacade.obtenerDeLote(lote));
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "Documentos SAT: fallo el aviso por correo del lote " + lote, ex);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOG.log(Level.WARNING, "Documentos SAT: lote " + lote + " interrumpido", ex);
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Documentos SAT: fallo la ejecucion del lote " + lote, ex);
        }
    }

    /**
     * Corre {@code trabajo} para cada id al mismo tiempo y vuelve cuando terminan
     * todos. El tope de Chrome simultáneos lo sigue poniendo
     * {@link #MAX_SESIONES_CHROME} dentro de cada trabajo. Un solo id corre en el
     * hilo actual; si el servidor no da un hilo, ese trabajo corre en el actual. La
     * falla de un trabajo solo se registra: no detiene a los demás.
     */
    static void ejecutarEnParalelo(List<Integer> ids, Executor hilos, Consumer<Integer> trabajo)
            throws InterruptedException {
        if (ids.size() == 1) {
            ejecutarSeguro(ids.get(0), trabajo);
            return;
        }
        CountDownLatch pendientes = new CountDownLatch(ids.size());
        for (Integer id : ids) {
            Runnable tarea = () -> {
                try {
                    ejecutarSeguro(id, trabajo);
                } finally {
                    pendientes.countDown();
                }
            };
            try {
                hilos.execute(tarea);
            } catch (RejectedExecutionException sinHilo) {
                tarea.run();
            }
        }
        pendientes.await();
    }

    private static void ejecutarSeguro(Integer id, Consumer<Integer> trabajo) {
        try {
            trabajo.accept(id);
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Documentos SAT: fallo el trabajo " + id, ex);
        }
    }

    private void ejecutarTrabajo(Integer jobId, Integer usuarioId) {
        RnGcDocumentosSatJobTbl job = jobsFacade.find(jobId);
        if (job == null) {
            return;
        }
        String tipo = job.getTipo();
        String nombre = job.getNombreDocumento();
        AtomicBoolean adquirido = new AtomicBoolean(false);
        boolean terminado = false;
        String mensajeError = MENSAJE_ERROR_GENERICO;
        Path destino = null;
        try {
            // Antes de pedir navegador: una e.firma inservible no debe ocupar el turno de otros.
            RnGcCertificadosTbl fiel = obtenerFielVigente(usuarioId);
            String errorFiel = fiel == null
                    ? "No tienes una e.firma (FIEL) activa y vigente registrada. Cárgala en Certificados e intenta de nuevo."
                    : ValidacionFiel.error(fiel.getCertificadoSelloDigital(), fiel.getLlavePrivada(),
                            fiel.getContraseniaLlavePrivada());
            if (errorFiel != null) {
                if (jobsFacade.marcarEnProceso(jobId)) {
                    jobsFacade.marcarError(jobId, errorFiel);
                }
                terminado = true;
                return;
            }
            SESIONES_CHROME.acquire();
            adquirido.set(true);
            if (!jobsFacade.marcarEnProceso(jobId)) {
                // Ya no estaba PENDIENTE (p.ej. marcado como interrumpido).
                terminado = true;
                return;
            }
            destino = AlmacenDocumentosSat.rutaPara(usuarioId, tipo, jobId);
            Path ruta = destino;
            // Mientras espera el siguiente intento suelta su sesión de Chrome para no frenar a otros.
            ReintentosDocumentosSat.ejecutar(
                    () -> GeneradorDocumentosSat.generar(tipo, fiel.getCertificadoSelloDigital(), fiel.getLlavePrivada(),
                            fiel.getContraseniaLlavePrivada(), ruta),
                    ms -> {
                        SESIONES_CHROME.release();
                        adquirido.set(false);
                        Thread.sleep(ms);
                        SESIONES_CHROME.acquire();
                        adquirido.set(true);
                    },
                    nombre + " (trabajo " + jobId + ")");
            Date expira = new Date(System.currentTimeMillis() + AlmacenDocumentosSat.ttlMinutos() * 60_000L);
            jobsFacade.marcarListo(jobId, destino.toString(), expira);
            terminado = true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOG.log(Level.WARNING, "Documentos SAT: trabajo " + jobId + " interrumpido", ex);
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Documentos SAT: error al generar " + nombre + " (trabajo " + jobId
                    + ", usuario " + usuarioId + ")", ex);
            mensajeError = mensajeParaUsuario(ex);
        } finally {
            if (adquirido.get()) {
                SESIONES_CHROME.release();
            }
            if (!terminado) {
                if (destino != null) {
                    AlmacenDocumentosSat.borrar(destino.toString());
                }
                // El aviso antepone "No se pudo generar tu <documento>.".
                marcarErrorSeguro(jobId, mensajeError);
            }
        }
    }

    /**
     * Traduce la falla a un mensaje para el usuario. Si el portal del SAT
     * mostro una alerta propia (p. ej. un servicio suyo caido) se muestra ese
     * texto, para no culpar a la FIEL de un problema del SAT.
     */
    static String mensajeParaUsuario(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof UnhandledAlertException) {
                String alerta = ((UnhandledAlertException) causa).getAlertText();
                if (alerta != null && !alerta.trim().isEmpty()) {
                    String texto = alerta.trim().replaceAll("\\s+", " ");
                    if (texto.length() > MAX_TEXTO_ALERTA) {
                        texto = texto.substring(0, MAX_TEXTO_ALERTA) + "…";
                    }
                    return "Mensaje del SAT: «" + texto + "». El error viene del portal del SAT, no de tu FIEL; intenta de nuevo más tarde.";
                }
            }
            if (causa.getCause() == causa) {
                break;
            }
        }
        // Espera agotada o error de red del navegador (net::ERR_): el SAT no respondió.
        if (ReintentosDocumentosSat.esReintentable(error)) {
            return MENSAJE_SAT_SIN_RESPUESTA;
        }
        return MENSAJE_ERROR_GENERICO;
    }

    /** FIEL vigente del usuario por id (sin FacesContext). */
    private RnGcCertificadosTbl obtenerFielVigente(Integer usuarioId) {
        RnGcUsuariosTbl usuario = usuariosFacade.find(usuarioId);
        if (usuario == null) {
            return null;
        }
        return certificadosFacade.obtenerFielVigente(usuario);
    }

    private void marcarErrorSeguro(Integer jobId, String mensaje) {
        try {
            jobsFacade.marcarError(jobId, mensaje);
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Documentos SAT: no se pudo marcar como ERROR el trabajo " + jobId, ex);
        }
    }
}
