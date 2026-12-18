package mx.com.rocketnegocios.util.SatDocsAuto;

import java.net.SocketTimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.UnhandledAlertException;
import org.openqa.selenium.WebDriverException;

/**
 * Reintentos de la Constancia y la Opinión. El servidor de inicio de sesión
 * del SAT deja de responder a ratos (la conexión se agota y la página de la
 * e.firma no termina de cargar); unos minutos después vuelve a responder. Por
 * eso un error de tiempo o de red se reintenta con una espera creciente, y el
 * resto (una alerta del propio SAT, un dato inválido, un error de disco) sale
 * al primer intento.
 */
public final class ReintentosDocumentosSat {

    private static final Logger LOG = Logger.getLogger(ReintentosDocumentosSat.class.getName());

    /** Intentos en total, contando el primero. */
    public static final int MAX_INTENTOS = 3;

    private static final long ESPERA_BASE_MS = 30_000L;

    /** Lo que se intenta: una corrida completa en el portal del SAT. */
    public interface Intento {
        void ejecutar() throws Exception;
    }

    /** Pausa entre intentos; en el servidor suelta la sesión de Chrome mientras espera. */
    public interface Espera {
        void esperar(long milisegundos) throws InterruptedException;
    }

    private ReintentosDocumentosSat() {
    }

    /**
     * Ejecuta {@code intento} hasta {@link #MAX_INTENTOS} veces mientras falle
     * por una causa reintentable; si no, o al agotar los intentos, lanza el
     * error del último intento.
     *
     * @param descripcion identifica el trabajo en el log (sin datos sensibles)
     */
    public static void ejecutar(Intento intento, Espera espera, String descripcion) throws Exception {
        for (int numero = 1; ; numero++) {
            long ms;
            try {
                intento.ejecutar();
                return;
            } catch (Exception ex) {
                if (numero >= MAX_INTENTOS || !esReintentable(ex)) {
                    throw ex;
                }
                ms = esperaAntesDelIntento(numero + 1);
                LOG.log(Level.WARNING, "Documentos SAT: {0}, intento {1} de {2} sin respuesta del SAT ({3}); se reintenta en {4} s",
                        new Object[]{descripcion, numero, MAX_INTENTOS, primeraLinea(ex), ms / 1000});
            }
            espera.esperar(ms);
        }
    }

    /** Espera antes del intento indicado (2 = primer reintento): 30 s, 60 s, ... */
    public static long esperaAntesDelIntento(int intento) {
        return ESPERA_BASE_MS * Math.max(1, intento - 1);
    }

    /**
     * true si el error, o alguna de sus causas, es una espera agotada o un error
     * de red del navegador. Una alerta del SAT nunca se reintenta: es su respuesta.
     */
    public static boolean esReintentable(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof UnhandledAlertException) {
                return false;
            }
            if (causa instanceof TimeoutException || causa instanceof SocketTimeoutException) {
                return true;
            }
            if (causa instanceof WebDriverException && causa.getMessage() != null
                    && causa.getMessage().contains("net::ERR_")) {
                return true;
            }
            if (causa.getCause() == causa) {
                break;
            }
        }
        return false;
    }

    private static String primeraLinea(Throwable error) {
        String texto = String.valueOf(error.getMessage());
        int fin = texto.indexOf('\n');
        return error.getClass().getSimpleName() + ": " + (fin < 0 ? texto : texto.substring(0, fin));
    }
}
