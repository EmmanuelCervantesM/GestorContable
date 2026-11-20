package mx.com.rocketnegocios.beans;

import javax.annotation.Resource;
import javax.ejb.Stateless;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

/**
 * Envío único de correos de la aplicación con la cuenta global. El servidor, la cuenta y la
 * contraseña viven en el recurso JavaMail {@code mail/RNGC} de GlassFish (ver
 * {@code test-prod/Cosas a mover en test y prod.md}), nunca en el código. Todos los correos
 * llevan al final el aviso de privacidad corto.
 */
@Stateless
public class ServicioCorreo {

    /** Aviso de privacidad corto que va al final de todos los correos. */
    public static final String AVISO_PRIVACIDAD = "AVISO DE PRIVACIDAD CORTO\n"
            + "CONTA-ARC.COM, con domicilio en Andador de las Piadosas Edificio 4 Departamento 2, en la colonia Unidad Habitacional Santa Cruz, "
            + "en el municipio de Santa Ana Chiautempan, código postal 90802, en el estado de Tlaxcala, utilizará sus datos personales recabados "
            + "para enviarles publicidad de los productos que ofrecemos. Para mayor información acerca del tratamiento y de los derechos que "
            + "puede hacer valer, usted puede acceder al aviso de privacidad integral a través de www.conta-arc.com.";

    @Resource(name = "mail/RNGC")
    private Session sesionCorreo;

    /**
     * Manda un correo de texto (UTF-8) con el aviso de privacidad al final.
     *
     * @throws MessagingException si el destinatario no es válido o el servidor no lo acepta
     */
    public void enviar(String destinatario, String asunto, String texto) throws MessagingException {
        MimeMessage mensaje = new MimeMessage(sesionCorreo);
        mensaje.setFrom(new InternetAddress(sesionCorreo.getProperty("mail.from")));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario, true));
        mensaje.setSubject(asunto, "UTF-8");
        mensaje.setText(conAviso(texto), "UTF-8");
        Transport.send(mensaje);
    }

    /** El texto del correo con el aviso de privacidad al final. */
    static String conAviso(String texto) {
        return texto + "\n\n---\n\n" + AVISO_PRIVACIDAD;
    }
}
