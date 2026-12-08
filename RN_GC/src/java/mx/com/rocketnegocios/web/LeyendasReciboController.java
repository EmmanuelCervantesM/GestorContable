package mx.com.rocketnegocios.web;

import java.io.Serializable;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.LeyendasReciboCuenta;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import mx.com.rocketnegocios.web.util.JsfUtil;

/**
 * «Leyendas del recibo» en Timbrar Nómina: la cuenta que firmó edita sus horarios de trabajo y las
 * leyendas del pie de sus recibos sin pasar por Usuarios, que solo ve el administrador.
 */
@Named("leyendasReciboController")
@ViewScoped
public class LeyendasReciboController implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private RnGcUsuariosTblFacade usuarioFacade;

    private final UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private LeyendasReciboCuenta formulario;

    /** Abre la ventana con lo que tiene guardado la cuenta. */
    public void preparar() {
        RnGcUsuariosTbl cuenta = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        formulario = cuenta == null ? null : new LeyendasReciboCuenta(cuenta);
        if (formulario == null) {
            JsfUtil.addErrorMessage("No se pudo leer la cuenta.");
        }
    }

    /** Guarda en la cuenta solo horarios y leyendas, leyéndola de nuevo para no pisar otros cambios. */
    public void guardar() {
        if (formulario == null) {
            JsfUtil.addErrorMessage("Vuelve a abrir la ventana de leyendas.");
            return;
        }
        try {
            RnGcUsuariosTbl cuenta = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            formulario.aplicarA(cuenta);
            usuarioFacade.edit(cuenta);
            JsfUtil.addSuccessMessage("Se guardaron las leyendas del recibo. Salen en los recibos que se timbren desde ahora; los ya timbrados no cambian.");
        } catch (Exception ex) {
            Logger.getLogger(LeyendasReciboController.class.getName()).log(Level.SEVERE, "No se guardaron las leyendas", ex);
            JsfUtil.addErrorMessage("No se guardaron las leyendas: " + ex.getMessage());
        }
    }

    public LeyendasReciboCuenta getFormulario() {
        return formulario;
    }
}
