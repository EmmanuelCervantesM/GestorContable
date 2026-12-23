package mx.com.rocketnegocios.beans;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.AltaTrabajador;
import mx.com.rocketnegocios.util.TrippleDes;

/**
 * Recuperación de contraseña con un código de un solo uso enviado al correo
 * registrado. Reutiliza el mismo esquema de cifrado que el inicio de sesión
 * ({@link TrippleDes}) para que la contraseña nueva sea válida de inmediato.
 *
 * <p>El código vive en la sesión, igual que el flujo de verificación del
 * registro público. Limitación conocida: el restablecimiento debe completarse
 * en el mismo navegador donde se solicitó.</p>
 */
@Named("recuperarContraseniaController")
@SessionScoped
public class RecuperarContraseniaController implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Vigencia del código: 10 minutos. */
    static final long VIGENCIA_CODIGO_MS = 10L * 60L * 1000L;

    /** Códigos incorrectos que se aceptan antes de anular el enviado, para que no se pueda adivinar. */
    static final int MAX_INTENTOS = 5;

    /** Con 16 bytes la contraseña cifrada mide 32 caracteres y la columna admite 30. */
    static final int MAX_BYTES_CONTRASENIA = 15;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOG = Logger.getLogger(RecuperarContraseniaController.class.getName());

    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    @EJB
    private ServicioCorreo servicioCorreo;

    private String usuarioClave;
    private String codigoIngresado;
    private String codigoEnviado;
    private Date codigoExpiracion;
    private int intentosFallidos;
    private Integer usuarioId;

    private String nuevaContrasenia;
    private String confirmarContrasenia;

    private boolean codigoSolicitado;
    private boolean cambioExitoso;

    /** Genera un código numérico de 6 dígitos con ceros a la izquierda. */
    static String generarCodigo() {
        return String.format("%06d", RANDOM.nextInt(1000000));
    }

    /**
     * true solo si el código ingresado coincide con el enviado y no ha expirado.
     */
    static boolean codigoVigente(String ingresado, String enviado, Date expiracion, Date ahora) {
        if (ingresado == null || enviado == null || expiracion == null) {
            return false;
        }
        Date momento = ahora != null ? ahora : new Date();
        if (momento.after(expiracion)) {
            return false;
        }
        return enviado.equals(ingresado.trim());
    }

    /**
     * Mensaje de error para la contraseña nueva, o {@code null} si es válida.
     */
    static String errorContrasenia(String nueva, String confirmar) {
        if (nueva == null || nueva.isEmpty()) {
            return "La contraseña nueva es obligatoria.";
        }
        String errorLargo = errorLargo(nueva);
        if (errorLargo != null) {
            return errorLargo;
        }
        if (!nueva.equals(confirmar)) {
            return "La contraseña y su confirmación no coinciden.";
        }
        return null;
    }

    /** Mensaje de error si la contraseña es muy corta o si, ya cifrada, no cabe donde se guarda; o null. */
    public static String errorLargo(String nueva) {
        if (nueva.length() < 8) {
            return "La contraseña nueva debe tener al menos 8 caracteres.";
        }
        return errorMaximo(nueva);
    }

    /** Mensaje de error si la contraseña, ya cifrada, no cabe donde se guarda; o null. */
    public static String errorMaximo(String contrasenia) {
        if (contrasenia != null && contrasenia.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_CONTRASENIA) {
            return "La contraseña es demasiado larga: máximo " + MAX_BYTES_CONTRASENIA
                    + " caracteres; la ñ y las letras con acento cuentan como dos.";
        }
        return null;
    }

    /**
     * Correo de la cuenta para el código y los avisos: primero el correo registrado y, si no
     * hay, la clave de usuario cuando esta es un correo válido.
     */
    public static String correoDestino(RnGcUsuariosTbl usuario) {
        if (usuario == null) {
            return null;
        }
        if (AltaTrabajador.correoValido(usuario.getEmail())) {
            return usuario.getEmail().trim();
        }
        if (AltaTrabajador.correoValido(usuario.getUsuarioClave())) {
            return usuario.getUsuarioClave().trim();
        }
        return null;
    }

    /** Solicita el código de recuperación. No revela si el usuario existe. */
    public synchronized void solicitarCodigo() {
        cambioExitoso = false;
        codigoEnviado = null;
        codigoExpiracion = null;
        codigoIngresado = null;
        intentosFallidos = 0;
        usuarioId = null;

        String clave = usuarioClave == null ? null : usuarioClave.trim();
        if (clave == null || clave.isEmpty()) {
            addWarn("Ingresa tu clave de usuario o correo electrónico.", "");
            return;
        }

        RnGcUsuariosTbl usuario = null;
        try {
            usuario = usuariosFacade.obtenerUsuarioPorClave(clave);
            if (usuario == null && AltaTrabajador.correoValido(clave)) {
                usuario = usuariosFacade.obtenerUsuarioPorEmail(clave);
            }
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "No se pudo buscar el usuario para recuperación de contraseña", ex);
        }

        String destino = correoDestino(usuario);
        codigoSolicitado = true;

        if (usuario == null || destino == null) {
            LOG.info("Solicitud de recuperación sin usuario o sin correo registrado");
            addInfo("Si los datos son correctos, recibirás un código en tu correo registrado.",
                    "Revisa tu bandeja de entrada y la carpeta de spam.");
            return;
        }

        String codigo = generarCodigo();
        Date expiracion = new Date(System.currentTimeMillis() + VIGENCIA_CODIGO_MS);
        try {
            servicioCorreo.enviar(destino, "Recuperación de contraseña",
                    // Varias cuentas pueden compartir correo: se dice de cuál es el código.
                    "Tu código para restablecer la contraseña de la cuenta " + usuario.getUsuarioClave()
                    + " es: " + codigo + "\n\n"
                    + "Expira en 10 minutos.\n\n"
                    + "Si no solicitaste este cambio, ignora este mensaje.");
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se pudo enviar el código de recuperación", ex);
            // No revelamos el fallo de envío para no filtrar la existencia del usuario.
            addInfo("Si los datos son correctos, recibirás un código en tu correo registrado.",
                    "Revisa tu bandeja de entrada y la carpeta de spam.");
            return;
        }

        usuarioId = usuario.getId();
        codigoEnviado = codigo;
        codigoExpiracion = expiracion;
        addInfo("Si los datos son correctos, recibirás un código en tu correo registrado.",
                "Revisa tu bandeja de entrada y la carpeta de spam.");
    }

    /** Valida el código y guarda la contraseña nueva cifrada. */
    public synchronized void cambiarContrasenia() {
        // Si no se envió ningún código se sigue de largo: responde igual que con un código incorrecto,
        // para no revelar que la cuenta no existe.
        if (!codigoSolicitado) {
            addWarn("Solicita primero un código de recuperación.", "");
            return;
        }
        if (!codigoVigente(codigoIngresado, codigoEnviado, codigoExpiracion, new Date())) {
            if (++intentosFallidos >= MAX_INTENTOS) {
                reiniciar();
                addWarn("Demasiados códigos incorrectos.", "Solicita un código nuevo.");
                return;
            }
            addWarn("El código es incorrecto o ya expiró.", "Solicita un código nuevo.");
            return;
        }
        String error = errorContrasenia(nuevaContrasenia, confirmarContrasenia);
        if (error != null) {
            addWarn(error, "");
            return;
        }

        RnGcUsuariosTbl usuario = usuariosFacade.find(usuarioId);
        if (usuario == null) {
            addError("No se encontró el usuario.", "Contacta al administrador.");
            return;
        }

        try {
            usuario.setContrasenia(new TrippleDes().encrypt(nuevaContrasenia));
            usuario.setFechaContrasenia(new Date());
            usuario.setNoIntentos(0);
            usuariosFacade.edit(usuario);
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "No se pudo actualizar la contraseña", ex);
            addError("No se pudo actualizar la contraseña.", "Intenta nuevamente o contacta al administrador.");
            return;
        }

        cambioExitoso = true;
        codigoSolicitado = false;
        codigoEnviado = null;
        codigoExpiracion = null;
        codigoIngresado = null;
        usuarioId = null;
        nuevaContrasenia = null;
        confirmarContrasenia = null;
    }

    /**
     * Al abrir la página: si ya se había cambiado una contraseña en esta sesión, empieza de nuevo.
     * Si se está esperando el código no se toca nada, para no perderlo al recargar.
     */
    public void alAbrir() {
        if (cambioExitoso) {
            reiniciar();
        }
    }

    /** Vuelve al paso 1 y limpia el código y las contraseñas. */
    public synchronized void reiniciar() {
        codigoSolicitado = false;
        cambioExitoso = false;
        codigoIngresado = null;
        codigoEnviado = null;
        codigoExpiracion = null;
        intentosFallidos = 0;
        usuarioId = null;
        nuevaContrasenia = null;
        confirmarContrasenia = null;
    }

    private static void addInfo(String resumen, String detalle) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, resumen, detalle));
    }

    private static void addWarn(String resumen, String detalle) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, resumen, detalle));
    }

    private static void addError(String resumen, String detalle) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, resumen, detalle));
    }

    public String getUsuarioClave() {
        return usuarioClave;
    }

    public void setUsuarioClave(String usuarioClave) {
        this.usuarioClave = usuarioClave;
    }

    public String getCodigoIngresado() {
        return codigoIngresado;
    }

    public void setCodigoIngresado(String codigoIngresado) {
        this.codigoIngresado = codigoIngresado;
    }

    public String getNuevaContrasenia() {
        return nuevaContrasenia;
    }

    public void setNuevaContrasenia(String nuevaContrasenia) {
        this.nuevaContrasenia = nuevaContrasenia;
    }

    public String getConfirmarContrasenia() {
        return confirmarContrasenia;
    }

    public void setConfirmarContrasenia(String confirmarContrasenia) {
        this.confirmarContrasenia = confirmarContrasenia;
    }

    public boolean isCodigoSolicitado() {
        return codigoSolicitado;
    }

    public boolean isCambioExitoso() {
        return cambioExitoso;
    }
}
