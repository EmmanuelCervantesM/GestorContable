package mx.com.rocketnegocios.beans;

import java.io.UnsupportedEncodingException;
import java.util.Collections;
import java.util.List;
import javax.activation.DataHandler;
import javax.annotation.Resource;
import javax.ejb.Stateless;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;

/**
 * Envío único de correos de la aplicación con la cuenta global. El servidor, la cuenta y la
 * contraseña viven en el recurso JavaMail {@code mail/RNGC} de GlassFish (ver
 * {@code test-prod/Cosas a mover en test y prod.md}), nunca en el código. Todos los correos
 * llevan al final el aviso de privacidad corto.
 *
 * <p>Fuera de producción se define la JVM option {@value #PROPIEDAD_REDIRIGIR} con una
 * dirección de prueba: todos los correos se mandan a ella (el destinatario real va en el
 * asunto), para no escribirle a los clientes reales de una copia de la BD.
 */
@Stateless
public class ServicioCorreo {

    /** Aviso de privacidad corto que va al final de todos los correos. */
    public static final String AVISO_PRIVACIDAD = "AVISO DE PRIVACIDAD CORTO\n"
            + "CONTA-ARC.COM, con domicilio en Andador de las Piadosas Edificio 4 Departamento 2, en la colonia Unidad Habitacional Santa Cruz, "
            + "en el municipio de Santa Ana Chiautempan, código postal 90802, en el estado de Tlaxcala, utilizará sus datos personales recabados "
            + "para enviarles publicidad de los productos que ofrecemos. Para mayor información acerca del tratamiento y de los derechos que "
            + "puede hacer valer, usted puede acceder al aviso de privacidad integral a través de www.conta-arc.com.";

    /** JVM option con la dirección a la que se mandan todos los correos (solo pruebas). */
    public static final String PROPIEDAD_REDIRIGIR = "rn.gc.correo.redirigir";

    /** Liga del software en la leyenda fija cuando no está definida {@code rn.gc.url.base}. */
    public static final String LINK_SOFTWARE = "www.conta-arc.com";

    @Resource(name = "mail/RNGC")
    private Session sesionCorreo;

    /** Un archivo adjunto: nombre con el que llega, tipo MIME y contenido. */
    public static final class Adjunto {

        private final String nombre;
        private final String tipo;
        private final byte[] contenido;

        public Adjunto(String nombre, String tipo, byte[] contenido) {
            this.nombre = nombre;
            this.tipo = tipo;
            this.contenido = contenido;
        }
    }

    /**
     * Manda un correo de texto (UTF-8) con el aviso de privacidad al final.
     *
     * @throws MessagingException si el destinatario no es válido o el servidor no lo acepta
     */
    public void enviar(String destinatario, String asunto, String texto) throws MessagingException {
        MimeMessage mensaje = preparar(sesionCorreo, Collections.singletonList(destinatario), null, asunto);
        mensaje.setText(conAviso(texto), "UTF-8");
        Transport.send(mensaje);
    }

    /**
     * Manda un correo de texto (UTF-8) con archivos adjuntos y el aviso de privacidad al final.
     * Los adjuntos sin contenido se omiten.
     *
     * @param destinatarios uno o más correos
     * @param nombreRemitente nombre que se muestra junto a la cuenta global (puede ser null)
     * @throws MessagingException si algún destinatario no es válido o el servidor no lo acepta
     */
    public void enviarConAdjuntos(List<String> destinatarios, String nombreRemitente, String asunto, String texto,
            List<Adjunto> adjuntos) throws MessagingException {
        MimeMessage mensaje = preparar(sesionCorreo, destinatarios, nombreRemitente, asunto);
        mensaje.setContent(armarMultipart(conAviso(texto), adjuntos));
        Transport.send(mensaje);
    }

    /**
     * Arma el mensaje con el remitente (la cuenta global de la sesión), los destinatarios y el
     * asunto. Con {@value #PROPIEDAD_REDIRIGIR} definida, el único destinatario es la dirección
     * de prueba y los reales van en el asunto.
     */
    static MimeMessage preparar(Session sesion, List<String> destinatarios, String nombreRemitente, String asunto)
            throws MessagingException {
        MimeMessage mensaje = new MimeMessage(sesion);
        InternetAddress remitente = new InternetAddress(sesion.getProperty("mail.from"));
        if (nombreRemitente != null && !nombreRemitente.trim().isEmpty()) {
            try {
                remitente.setPersonal(nombreRemitente.trim(), "UTF-8");
            } catch (UnsupportedEncodingException ex) {
                throw new MessagingException("No se pudo poner el nombre del remitente", ex);
            }
        }
        mensaje.setFrom(remitente);
        String redirigir = System.getProperty(PROPIEDAD_REDIRIGIR);
        boolean prueba = redirigir != null && !redirigir.trim().isEmpty();
        if (prueba) {
            mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(redirigir.trim(), true));
        } else {
            InternetAddress[] para = new InternetAddress[destinatarios.size()];
            for (int i = 0; i < para.length; i++) {
                para[i] = new InternetAddress(destinatarios.get(i), true);
            }
            mensaje.setRecipients(Message.RecipientType.TO, para);
        }
        mensaje.setSubject(prueba ? "[PRUEBA para " + String.join(", ", destinatarios) + "] " + asunto : asunto, "UTF-8");
        return mensaje;
    }

    /** El cuerpo multipart: primero el texto (UTF-8) y después cada adjunto con contenido. */
    static MimeMultipart armarMultipart(String texto, List<Adjunto> adjuntos) throws MessagingException {
        MimeMultipart multipart = new MimeMultipart();
        MimeBodyPart cuerpo = new MimeBodyPart();
        cuerpo.setText(texto, "UTF-8");
        multipart.addBodyPart(cuerpo);
        if (adjuntos != null) {
            for (Adjunto adjunto : adjuntos) {
                if (adjunto == null || adjunto.contenido == null) {
                    continue;
                }
                MimeBodyPart parte = new MimeBodyPart();
                parte.setDataHandler(new DataHandler(new ByteArrayDataSource(adjunto.contenido, adjunto.tipo)));
                parte.setFileName(adjunto.nombre);
                multipart.addBodyPart(parte);
            }
        }
        return multipart;
    }

    /**
     * Leyenda fija de los correos que llevan un CFDI ({@code Mensaje fijo en los correos -
     * 12092026}). La liga es la JVM option {@code rn.gc.url.base}; si no está, {@value #LINK_SOFTWARE}.
     */
    public static String leyendaCfdi(String nombreEmisor) {
        String base = System.getProperty(CorreoAvisosListaNegra.PROPIEDAD_URL_BASE);
        String liga = base != null && !base.trim().isEmpty() ? base.trim() : LINK_SOFTWARE;
        String emisor = nombreEmisor != null && !nombreEmisor.trim().isEmpty() ? nombreEmisor.trim() : "el emisor";
        return "Recibiste un CFDI emitido por " + emisor + ", este CFDI fue elaborado en " + liga + ".";
    }

    /** El texto del correo con el aviso de privacidad al final. */
    static String conAviso(String texto) {
        return texto + "\n\n---\n\n" + AVISO_PRIVACIDAD;
    }
}
