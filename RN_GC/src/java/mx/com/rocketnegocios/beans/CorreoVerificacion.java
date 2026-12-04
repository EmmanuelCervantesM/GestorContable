package mx.com.rocketnegocios.beans;

import javax.ejb.EJB;
import javax.ejb.Stateless;

@Stateless
public class CorreoVerificacion {

    @EJB
    private ServicioCorreo servicioCorreo;

    public void enviarCodigo(String destinatario, String codigo) throws Exception {
        servicioCorreo.enviar(destinatario, "Código de verificación",
                "Tu código de verificación es: " + codigo + "\n\n"
                + "Expira en 10 minutos.");
    }
}
