package mx.com.rocketnegocios.web;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.faces.model.SelectItem;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import mx.com.rocketnegocios.beans.PlanEnvioDocumentosSat;
import mx.com.rocketnegocios.beans.RnGcDocumentosSatEnvioTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatEnvioTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import mx.com.rocketnegocios.web.util.JsfUtil;

/**
 * Panel de Documentos Fiscales para programar el envío mensual de la Constancia
 * y la Opinión al correo del usuario. El envío lo hace
 * {@code EnvioProgramadoDocumentosSat}.
 */
@Named("envioProgramadoDocumentosSatController")
@ViewScoped
public class EnvioProgramadoDocumentosSatController implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger LOG = Logger.getLogger(EnvioProgramadoDocumentosSatController.class.getName());

    /** Valores con los que arranca el panel la primera vez. */
    static final int DIA_INICIAL = 2;
    static final int HORA_INICIAL = 9;

    @EJB
    private RnGcDocumentosSatEnvioTblFacade enviosFacade;

    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    private Integer usuarioId;
    private String email;
    private RnGcDocumentosSatEnvioTbl envio;

    private boolean activo;
    private int dia = DIA_INICIAL;
    private int hora = HORA_INICIAL;
    private boolean constancia = true;
    private boolean opinion = true;

    @PostConstruct
    public void cargar() {
        usuarioId = new UsuarioFirmado().obtenerIdUsuario();
        RnGcUsuariosTbl usuario = usuariosFacade.obtenerUsuarioPorId(usuarioId);
        email = usuario != null ? usuario.getEmail() : null;
        envio = enviosFacade.obtenerDeUsuario(usuarioId);
        if (envio != null) {
            activo = envio.isActivo();
            dia = envio.getDiaMes();
            hora = envio.getHora();
            constancia = envio.isConstancia();
            opinion = envio.isOpinion();
        }
    }

    /** Guarda lo que hay en el panel; el interruptor también llama aquí. */
    public void guardar() {
        String error = PlanEnvioDocumentosSat.validar(activo, dia, hora, constancia, opinion, email);
        if (error != null) {
            if (activo && (envio == null || !envio.isActivo())) {
                activo = false;
            }
            JsfUtil.addErrorMessage("No se guardó el envío programado", error);
            return;
        }
        RnGcDocumentosSatEnvioTbl cambios = envio != null ? envio : new RnGcDocumentosSatEnvioTbl();
        cambios.setActivo(activo);
        cambios.setDiaMes(dia);
        cambios.setHora(hora);
        cambios.setConstancia(constancia);
        cambios.setOpinion(opinion);
        boolean enCurso = cambios.getLoteEnCurso() != null || cambios.getRonda() > 0;
        if (!activo) {
            cambios.setSiguienteEnvio(null);
            if (cambios.getLoteEnCurso() == null) {
                cambios.setRonda(0);
                cambios.setPendientes(null);
                cambios.setListos(null);
                cambios.setInicioPeriodo(null);
                cambios.setAvisoArreglo(false);
            }
        } else if (!enCurso) {
            cambios.setSiguienteEnvio(Date.from(PlanEnvioDocumentosSat.siguienteEnvio(dia, hora, LocalDateTime.now())
                    .atZone(ZoneId.systemDefault()).toInstant()));
        }
        try {
            envio = enviosFacade.guardar(cambios, usuarioId);
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Envio programado SAT: no se pudo guardar la programacion del usuario " + usuarioId, ex);
            JsfUtil.addErrorMessage("No se guardó el envío programado", "Intenta de nuevo en unos minutos.");
            return;
        }
        JsfUtil.addSuccessMessage(activo ? "Envío programado guardado. " + getSiguienteEnvioTexto()
                : "Envío programado desactivado.");
    }

    /** Por ejemplo, «Siguiente envío: 02/01/2027 a las 09:00». */
    public String getSiguienteEnvioTexto() {
        if (envio == null || !envio.isActivo() || envio.getSiguienteEnvio() == null) {
            return "";
        }
        if (envio.getLoteEnCurso() != null) {
            return "Generando tus documentos para enviarlos.";
        }
        return "Siguiente envío: " + new SimpleDateFormat("dd/MM/yyyy 'a las' HH:mm").format(envio.getSiguienteEnvio()) + ".";
    }

    public String getUltimoResultado() {
        return envio != null && envio.getUltimoResultado() != null ? envio.getUltimoResultado() : "";
    }

    public boolean isTieneCorreo() {
        return email != null && !email.trim().isEmpty();
    }

    public List<SelectItem> getDias() {
        List<SelectItem> dias = new ArrayList<>();
        for (int d = 1; d <= PlanEnvioDocumentosSat.DIA_MAXIMO; d++) {
            dias.add(new SelectItem(d, String.valueOf(d)));
        }
        return dias;
    }

    public List<SelectItem> getHoras() {
        List<SelectItem> horas = new ArrayList<>();
        for (int h = 0; h <= 23; h++) {
            horas.add(new SelectItem(h, String.format("%02d:00", h)));
        }
        return horas;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public int getDia() {
        return dia;
    }

    public void setDia(int dia) {
        this.dia = dia;
    }

    public int getHora() {
        return hora;
    }

    public void setHora(int hora) {
        this.hora = hora;
    }

    public boolean isConstancia() {
        return constancia;
    }

    public void setConstancia(boolean constancia) {
        this.constancia = constancia;
    }

    public boolean isOpinion() {
        return opinion;
    }

    public void setOpinion(boolean opinion) {
        this.opinion = opinion;
    }
}
