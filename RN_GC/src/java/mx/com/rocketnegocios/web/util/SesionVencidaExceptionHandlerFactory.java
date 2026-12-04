package mx.com.rocketnegocios.web.util;

import javax.faces.context.ExceptionHandler;
import javax.faces.context.ExceptionHandlerFactory;

/** Registra {@link SesionVencidaExceptionHandler} delante del manejador de errores de JSF. */
public class SesionVencidaExceptionHandlerFactory extends ExceptionHandlerFactory {

    private final ExceptionHandlerFactory parent;

    public SesionVencidaExceptionHandlerFactory(ExceptionHandlerFactory parent) {
        this.parent = parent;
    }

    @Override
    public ExceptionHandler getExceptionHandler() {
        return new SesionVencidaExceptionHandler(parent.getExceptionHandler());
    }
}
