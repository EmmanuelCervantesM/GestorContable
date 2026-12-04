package mx.com.rocketnegocios.web.util;

import java.io.IOException;
import java.util.Iterator;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.faces.application.ViewExpiredException;
import javax.faces.context.ExceptionHandler;
import javax.faces.context.ExceptionHandlerWrapper;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.event.ExceptionQueuedEvent;

/**
 * Cuando la sesión venció, la vista ya no existe y JSF lanza ViewExpiredException. Sin esto, un
 * botón normal mostraba la página 500 de GlassFish y uno AJAX no hacía nada. Aquí se manda al
 * inicio de sesión; en AJAX, JSF convierte la redirección en un {@code <redirect>} que PrimeFaces
 * sigue. Los demás errores siguen su curso.
 */
public class SesionVencidaExceptionHandler extends ExceptionHandlerWrapper {

    private static final Logger LOG = Logger.getLogger(SesionVencidaExceptionHandler.class.getName());

    private final ExceptionHandler wrapped;

    public SesionVencidaExceptionHandler(ExceptionHandler wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public ExceptionHandler getWrapped() {
        return wrapped;
    }

    /** true si el error, o alguna de sus causas, es una vista vencida. */
    static boolean esSesionVencida(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof ViewExpiredException) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    @Override
    public void handle() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        for (Iterator<ExceptionQueuedEvent> it = getUnhandledExceptionQueuedEvents().iterator(); it.hasNext();) {
            Throwable error = it.next().getContext().getException();
            if (!esSesionVencida(error) || ctx == null || ctx.getExternalContext().isResponseCommitted()) {
                continue;
            }
            ExternalContext ext = ctx.getExternalContext();
            try {
                ext.redirect(ext.getRequestContextPath() + "/faces/login.xhtml");
                ctx.responseComplete();
                it.remove();
            } catch (IOException | RuntimeException e) {
                LOG.log(Level.WARNING, "No se pudo mandar al inicio de sesión tras la sesión vencida", e);
            }
        }
        getWrapped().handle();
    }
}
