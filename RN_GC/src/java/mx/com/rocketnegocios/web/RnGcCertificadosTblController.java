package mx.com.rocketnegocios.web;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade;

import java.io.Serializable;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.CertificadoTipoUtil;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import org.apache.commons.ssl.PKCS8Key;
import org.apache.poi.util.IOUtils;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.UploadedFile;

@Named("rnGcCertificadosTblController")
@SessionScoped
public class RnGcCertificadosTblController implements Serializable {

    @EJB
    private RnGcUsuariosTblFacade usuarioFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade ejbFacade;
    private List<RnGcCertificadosTbl> items = null;
    private RnGcCertificadosTbl selected;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private UploadedFile file;
    private String nombreArchivoCer; // CERTIFICADOS 
    private String nombreArchivoKey; // CERTIFICADOS 
    private String avisoCer;
    private String avisoKey;
    private RnGcUsuariosTbl usuarioId;
    private List<RnGcCertificadosTbl> itemsUsuarios = null;

    //certificados 
    public String getNombreArchivoCer(){
        return nombreArchivoCer;}
    
    public String getNombreArchivoKey(){ return nombreArchivoKey;}

    /** Problema del último .cer elegido (por ejemplo, por qué se rechazó); null si no hubo. */
    public String getAvisoCer() {
        return avisoCer;
    }

    /** Motivo por el que se rechazó el último .key elegido; null si no hubo. */
    public String getAvisoKey() {
        return avisoKey;
    }

    private void limpiarArchivosElegidos() {
        nombreArchivoCer = null;
        nombreArchivoKey = null;
        avisoCer = null;
        avisoKey = null;
    }


    public RnGcCertificadosTblController() {
    }

    public RnGcCertificadosTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcCertificadosTbl selected) {
        this.selected = selected;
        limpiarArchivosElegidos();
    }

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
    }

    private RnGcCertificadosTblFacade getFacade() {
        return ejbFacade;
    }

    public UploadedFile getFile() {
        return file;
    }

    public void setFile(UploadedFile file) {
        this.file = file;
    }

    public RnGcCertificadosTbl prepareCreate() {
        selected = new RnGcCertificadosTbl();
        limpiarArchivosElegidos();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        if (!validarAntesDeGuardarAlta()) {
            return;
        }
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCertificadosTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public void update() {
        if (!validarAntesDeGuardarEdicion()) {
            return;
        }
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCertificadosTblUpdated"));
    }

    /**
     * CTR-13 / CTR-13.1: validaciones de alta, en el orden en que deben
     * rechazar el guardado: archivos cargados, contraseña de la llave, tipo determinado, y
     * unicidad GLOBAL de numeroCertificado (CTR-13.1). Si es FIEL y queda Activa
     * y vigente, reemplaza automáticamente por Inactivo todas las FIEL activas
     * anteriores del usuario (E6). Los CSD no se inactivan: un usuario puede tener varios CSD
     * activos a la vez.
     */
    private boolean validarAntesDeGuardarAlta() {
        if (selected == null) {
            return true;
        }
        // Un archivo rechazado al subirlo no queda en selected: se repite su motivo.
        if (!isTieneCertificado()) {
            JsfUtil.addErrorMessage(avisoCer != null ? avisoCer : "Falta cargar el archivo .cer");
            return false;
        }
        if (!isTieneLlave()) {
            JsfUtil.addErrorMessage(avisoKey != null ? avisoKey : "Falta cargar el archivo .key");
            return false;
        }
        if (!contraseniaLlaveValida(selected.getLlavePrivada(), selected.getContraseniaLlavePrivada())) {
            JsfUtil.addErrorMessage("La contraseña de la llave privada es incorrecta");
            return false;
        }
        if (selected.getTipo() == null) {
            JsfUtil.addErrorMessage("No se pudo determinar si el certificado es FIEL o CSD");
            return false;
        }
        if (getFacade().existeNumeroCertificado(selected.getNumeroCertificado(), null)) {
            JsfUtil.addErrorMessage("Ya existe un certificado registrado con el número " + selected.getNumeroCertificado());
            return false;
        }
        if (reemplazaOtrasFiel(selected.getTipo(), selected.getEstado(), selected.getFechaVencimiento(), new Date())) {
            inactivarOtrasFielActivas();
        }
        return true;
    }

    /**
     * E6: pasa a Inactivo toda FIEL activa del usuario de {@code selected},
     * excepto la propia (en la edicion). Solo debe quedar una FIEL activa.
     */
    private void inactivarOtrasFielActivas() {
        List<RnGcCertificadosTbl> activas = getFacade().obtenerFielesActivas(selected.getUsuariosId());
        for (RnGcCertificadosTbl fiel : fielesAInactivar(activas, selected.getId())) {
            fiel.setEstado("Inactivo");
            fiel.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            fiel.setUltimaFechaActualizacion(new Date());
            getFacade().edit(fiel);
        }
    }

    /**
     * E6: de las FIEL activas, las que hay que inactivar: todas menos la que
     * se guarda ({@code idPropio}, null en el alta). Nunca incluye CSD.
     */
    static List<RnGcCertificadosTbl> fielesAInactivar(List<RnGcCertificadosTbl> activas, Integer idPropio) {
        List<RnGcCertificadosTbl> aInactivar = new ArrayList<>();
        if (activas == null) {
            return aInactivar;
        }
        for (RnGcCertificadosTbl certificado : activas) {
            if (CertificadoTipoUtil.TIPO_FIEL.equals(certificado.getTipo())
                    && "Activo".equals(certificado.getEstado())
                    && (idPropio == null || !idPropio.equals(certificado.getId()))) {
                aInactivar.add(certificado);
            }
        }
        return aInactivar;
    }

    /**
     * E6: un certificado esta vigente si su fecha de vencimiento es posterior
     * a {@code ahora}. Sin fecha se considera vigente, como en
     * {@link #validarFechaVencimiento()}.
     */
    static boolean estaVigente(Date fechaVencimiento, Date ahora) {
        return fechaVencimiento == null || fechaVencimiento.after(ahora);
    }

    /**
     * E6 (visto bueno del 20/11/2026): una FIEL nueva o editada solo reemplaza a las demás FIEL
     * activas del usuario si queda Activa y vigente. Si se guarda Inactiva o ya vencida, la
     * anterior sigue activa con los días que le queden.
     */
    static boolean reemplazaOtrasFiel(String tipo, String estado, Date fechaVencimiento, Date ahora) {
        return CertificadoTipoUtil.TIPO_FIEL.equals(tipo) && "Activo".equals(estado)
                && estaVigente(fechaVencimiento, ahora);
    }

    /** Días antes del vencimiento en que la columna "Días para vencer" sale en rojo (igual que el aviso de FacturarController). */
    static final int DIAS_ALERTA_VENCIMIENTO = 10;

    /**
     * E6: días que le quedan al certificado, contando el día de hoy como parcial (redondeo hacia
     * arriba); null si no tiene fecha o ya venció. Calculado, no se guarda en la BD.
     */
    static Long diasParaVencer(Date fechaVencimiento, Date ahora) {
        if (fechaVencimiento == null || !estaVigente(fechaVencimiento, ahora)) {
            return null;
        }
        long ms = fechaVencimiento.getTime() - ahora.getTime();
        return (ms + 86_400_000L - 1) / 86_400_000L;
    }

    /** Texto de la columna "Días para vencer": el número de días, "Vencido" o vacío sin fecha. */
    public String textoDiasParaVencer(Date fechaVencimiento) {
        if (fechaVencimiento == null) {
            return "";
        }
        Long dias = diasParaVencer(fechaVencimiento, new Date());
        return dias == null ? "Vencido" : String.valueOf(dias);
    }

    /** true si ya venció o le quedan {@link #DIAS_ALERTA_VENCIMIENTO} días o menos (se pinta en rojo). */
    public boolean alertaVencimiento(Date fechaVencimiento) {
        if (fechaVencimiento == null) {
            return false;
        }
        Long dias = diasParaVencer(fechaVencimiento, new Date());
        return dias == null || dias <= DIAS_ALERTA_VENCIMIENTO;
    }

    /**
     * E6: el estado Activo/Inactivo solo puede cambiarse (en ambos sentidos)
     * mientras el certificado esta vigente.
     */
    static boolean cambioDeEstadoPermitido(String estadoOriginal, String estadoNuevo, Date fechaVencimiento, Date ahora) {
        return Objects.equals(estadoOriginal, estadoNuevo) || estaVigente(fechaVencimiento, ahora);
    }

    /**
     * CTR-13: numeroCertificado y tipo son de solo-lectura una vez creado el
     * registro; se restauran desde BD sin importar lo que llegue del formulario.
     * Si se recarga la llave/contraseña en la edición, se vuelve a validar.
     * E6: el estado solo cambia si el certificado está vigente, y al activar
     * una FIEL se inactivan las demás FIEL activas del usuario.
     */
    private boolean validarAntesDeGuardarEdicion() {
        if (selected == null || selected.getId() == null) {
            return true;
        }
        RnGcCertificadosTbl original = getFacade().find(selected.getId());
        if (original != null) {
            selected.setNumeroCertificado(original.getNumeroCertificado());
            selected.setTipo(original.getTipo());
            if (!cambioDeEstadoPermitido(original.getEstado(), selected.getEstado(), selected.getFechaVencimiento(), new Date())) {
                JsfUtil.addErrorMessage("El certificado está vencido: no se puede cambiar su estado");
                return false;
            }
        }
        if (!contraseniaLlaveValida(selected.getLlavePrivada(), selected.getContraseniaLlavePrivada())) {
            JsfUtil.addErrorMessage("La contraseña de la llave privada es incorrecta");
            return false;
        }
        if (reemplazaOtrasFiel(selected.getTipo(), selected.getEstado(), selected.getFechaVencimiento(), new Date())) {
            inactivarOtrasFielActivas();
        }
        return true;
    }

    public void destroy() {
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcCertificadosTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcCertificadosTbl> getItems() {
        if (items == null) {
            items = getFacade().findAll();
        }
        return items;
    }

    public List<RnGcCertificadosTbl> itemsXUsuario() {
        if (usuarioFirmado.esAdministrador()) {
            itemsUsuarios = getFacade().findAll();
        } else {
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            itemsUsuarios = getFacade().obtenerCertificadosDeUsuario(usuarioId);
        }
        return itemsUsuarios;
    }

    public List<RnGcCertificadosTbl> getItemsUsuarios() {
        if (usuarioFirmado.esAdministrador()) {
            itemsUsuarios = getFacade().findAll();
        } else {
            itemsUsuarios = getFacade().obtenerCreadoPor(usuarioFirmado.obtenerIdUsuario());
        }
        return itemsUsuarios;
    }

    public List<RnGcCertificadosTbl> certificadosCreadoPor() {
        if (usuarioFirmado.esAdministrador()) {
            itemsUsuarios = getFacade().findAll();
        } else {
            itemsUsuarios = getFacade().obtenerCreadoPor(usuarioFirmado.obtenerIdUsuario());
        }
        return itemsUsuarios;
    }

    private void persist(PersistAction persistAction, String successMessage) {
        if (selected != null) {
            setEmbeddableKeys();
            try {
                if (persistAction != PersistAction.DELETE) {
                    getFacade().edit(selected);
                } else {
                    getFacade().remove(selected);
                }
                JsfUtil.addSuccessMessage(successMessage);
            } catch (EJBException ex) {
                String msg = "";
                Throwable cause = ex.getCause();
                if (cause != null) {
                    msg = cause.getLocalizedMessage();
                }
                if (msg.length() > 0) {
                    JsfUtil.addErrorMessage(msg);
                } else {
                    JsfUtil.addErrorMessage(ex, ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
                }
            } catch (Exception ex) {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, null, ex);
                JsfUtil.addErrorMessage(ex, ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
            }
        }
    }

    public RnGcCertificadosTbl getRnGcCertificadosTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcCertificadosTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcCertificadosTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcCertificadosTbl.class)
    public static class RnGcCertificadosTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcCertificadosTblController controller = (RnGcCertificadosTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcCertificadosTblController");
            return controller.getRnGcCertificadosTbl(getKey(value));
        }

        java.lang.Integer getKey(String value) {
            java.lang.Integer key;
            key = Integer.valueOf(value);
            return key;
        }

        String getStringKey(java.lang.Integer value) {
            StringBuilder sb = new StringBuilder();
            sb.append(value);
            return sb.toString();
        }

        @Override
        public String getAsString(FacesContext facesContext, UIComponent component, Object object) {
            if (object == null) {
                return null;
            }
            if (object instanceof RnGcCertificadosTbl) {
                RnGcCertificadosTbl o = (RnGcCertificadosTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcCertificadosTbl.class.getName()});
                return null;
            }
        }

    }

    //Carga y Validación de Certificados CSD
     public void fileUpload(FileUploadEvent event) throws Exception {
        byte[] certificado = null;
        byte[] llave = null;
        if (event != null) {
            // CTR-13.1: se discrimina por extension, no por content-type: cada
            // browser manda content-types distintos (.cer llega como
            // application/x-x509-ca-cert, pkix-cert u octet-stream segun
            // version/SO) y el gate anterior ignoraba el archivo en silencio.
            // El contenido real igual se valida abajo (X.509 y PKCS8).
            String nombreArchivo = event.getFile().getFileName() == null ? "" : event.getFile().getFileName().toLowerCase();
            // El motivo de un rechazo se muestra junto al archivo y no en el growl: el .cer y el
            // .key llegan en peticiones separadas y la segunda borraría el aviso de la primera.
            if (nombreArchivo.endsWith(".cer")) {
                avisoCer = null;
                certificado = IOUtils.toByteArray(event.getFile().getInputstream());
                X509Certificate certificate;
                try {
                    CertificateFactory cf = CertificateFactory.getInstance("X.509");
                    certificate = (X509Certificate) cf.generateCertificate(new java.io.ByteArrayInputStream(certificado));
                } catch (CertificateException ex) {
                    avisoCer = event.getFile().getFileName() + " no se cargó: no es un certificado X.509 válido";
                    return;
                }
                byte[] byteArray = certificate.getSerialNumber().toByteArray();
                String numeroCertificado = new String(byteArray);

                RnGcCertificadosTbl existente = ejbFacade.obtenerPorNumeroCertificado(numeroCertificado);
                if (existente != null && (selected.getId() == null || !existente.getId().equals(selected.getId()))) {
                    avisoCer = event.getFile().getFileName() + " no se cargó: el certificado " + numeroCertificado + " ya está registrado";
                    return;
                }
                selected.setCertificadoSelloDigital(certificado);
                selected.setNumeroCertificado(numeroCertificado);
                selected.setFechaVencimiento(certificate.getNotAfter());
                String tipo = CertificadoTipoUtil.determinarTipo(certificate);
                selected.setTipo(tipo);
                if (tipo == null) {
                    avisoCer = "No se pudo determinar si el certificado es FIEL o CSD";
                }
                nombreArchivoCer = event.getFile().getFileName();
                System.out.println("getNotAfter: " + certificate.getNotAfter() + " | tipo: " + tipo);
            } else if (nombreArchivo.endsWith(".key")) {
                avisoKey = null;
                llave = IOUtils.toByteArray(event.getFile().getInputstream());
                if (!esLlavePrivadaValida(llave)) {
                    avisoKey = event.getFile().getFileName() + " no se cargó: no es una llave privada válida";
                    return;
                }
                selected.setLlavePrivada(llave);
                nombreArchivoKey = event.getFile().getFileName();
            } else {
                JsfUtil.addErrorMessage("Solo se permiten archivos .cer y .key");
                return;
            }
        }
        validarFechaVencimiento();
    }

    /**
     * CTR-13: valida el contenido real del .key (no solo su extensión), sin
     * requerir aún la contraseña: una llave PKCS8 (cifrada o no) es una
     * secuencia ASN.1/DER, así que se descarta cualquier archivo que no
     * arranque con el tag SEQUENCE (0x30).
     */
    private boolean esLlavePrivadaValida(byte[] llave) {
        return llave != null && llave.length > 0 && (llave[0] & 0xFF) == 0x30;
    }

    /**
     * CTR-13: valida la contraseña de la llave privada intentando abrirla
     * (reutiliza PKCS8Key, ya usado en FacturarController para descifrar la
     * llave al timbrar).
     */
    private boolean contraseniaLlaveValida(byte[] llave, String contrasenia) {
        if (llave == null || llave.length == 0 || contrasenia == null) {
            return false;
        }
        try {
            PKCS8Key pkcs8 = new PKCS8Key(llave, contrasenia.toCharArray());
            return pkcs8.getDecryptedBytes() != null;
        } catch (Exception ex) {
            return false;
        }
    }
    
    public boolean validarFechaVencimiento(){
        if(selected != null && selected.getFechaVencimiento() != null){
            return selected.getFechaVencimiento().after(new Date());
        }
        return true; 
    }

    /** E6: en Edit.xhtml el estado solo es editable si el certificado está vigente. */
    public boolean isEstadoEditable() {
        return selected == null || estaVigente(selected.getFechaVencimiento(), new Date());
    }

    // Nuevos metodos para ver los certificados 
    public boolean isTieneCertificado(){
        return selected != null && selected.getCertificadoSelloDigital() != null && selected.getCertificadoSelloDigital().length > 0; 
    }

    public boolean isTieneLlave(){
        return selected != null && selected.getLlavePrivada() != null && selected.getLlavePrivada().length > 0;
    }

    public Date fechaVencimiento() {
        return this.selected.getFechaVencimiento();
    }

    public void prepararItemUsuario(RnGcUsuariosTbl usuarioId) {
        this.usuarioId = usuarioId;
    }

    public List<RnGcCertificadosTbl> itemsUsuario() {
        this.itemsUsuarios = getFacade().obtenerCertificadosDeUsuario(usuarioId);
        return itemsUsuarios;
    }

    public List<RnGcCertificadosTbl> listaCertificados() {
        if(usuarioFirmado.esAdministrador()){
            items = getFacade().findAll();
        }else{
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            items = getFacade().obtenerCertificadosDeUsuario(usuarioId);
        }
        return items;
    }

    public List<RnGcCertificadosTbl> listaCertificadosActivos() {
        if (usuarioFirmado.esAdministrador()) {
            items = getFacade().certificadosActivos();
        } else {
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            items = getFacade().obtenerCertificadosActivosDeUsuario(usuarioId);
        }
        return items;
    }

    /**
     * CTR-13 punto 7: certificados que deben ofrecerse al timbrar. Solo CSD
     * vigentes y Activos; un FIEL nunca debe listarse aqui.
     */
    public List<RnGcCertificadosTbl> listaCertificadosCsdActivos() {
        if (usuarioFirmado.esAdministrador()) {
            return getFacade().certificadosCsdActivos();
        }
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return delRfc(getFacade().obtenerCertificadosCsdActivosDeUsuario(usuarioId), usuarioId.getRfc());
    }

    /**
     * Quita los CSD de otro RFC: el emisor es el RFC de la cuenta y con otro certificado el PAC rechaza.
     * El RFC va en el nombre («CSD - RFC»); si el nombre no lo trae, el certificado se deja.
     */
    static List<RnGcCertificadosTbl> delRfc(List<RnGcCertificadosTbl> certificados, String rfc) {
        List<RnGcCertificadosTbl> propios = new ArrayList<>();
        if (certificados == null) {
            return propios;
        }
        for (RnGcCertificadosTbl certificado : certificados) {
            Matcher enNombre = RFC_EN_NOMBRE.matcher(certificado.getNombreCertificado() == null ? "" : certificado.getNombreCertificado().toUpperCase());
            if (rfc == null || rfc.trim().isEmpty() || !enNombre.find() || enNombre.group().equals(rfc.trim().toUpperCase())) {
                propios.add(certificado);
            }
        }
        return propios;
    }

    private static final Pattern RFC_EN_NOMBRE = Pattern.compile("(?<![A-ZÑ&0-9])[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}(?![A-Z0-9])");

}
