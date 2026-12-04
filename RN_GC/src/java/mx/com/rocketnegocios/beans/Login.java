package mx.com.rocketnegocios.beans;

import javax.enterprise.context.SessionScoped;
import java.io.Serializable;
import java.util.List;
import java.util.logging.Level;
import javax.annotation.Resource;
import javax.ejb.EJB;
import javax.faces.application.FacesMessage;
//import javax.faces.bean.ManagedBean;
import javax.inject.Named;
import javax.faces.context.FacesContext;
import javax.persistence.EntityManager;
import javax.servlet.http.HttpSession;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.dao.loginDAO;
import mx.com.rocketnegocios.entities.RnGcUsuariosPerfilesTbl;
import mx.com.rocketnegocios.util.TrippleDes;
import org.apache.commons.codec.digest.DigestUtils;
import mx.com.rocketnegocios.entities.RnGcTerminosCondicionesTbl;

//Terminos y condiciones 
import mx.com.rocketnegocios.entities.RnGcAceptacionTerminosTbl;
// Permisos de usuarios 
import java.util.ArrayList;

@Named
@SessionScoped
public class Login implements Serializable {
    
    @EJB
    private ServicioCorreo servicioCorreo;
    @EJB
    private RnGcUsuariosPerfilesTblFacade rnGeUsuarioPerfilesTblFacade;

    @EJB
    private VerificadorDescargaSat verificadorDescargaSat;

    @EJB
    private ListaNegraService listaNegraService;

    // CTR-12 (B1): alerta de listas negras al iniciar sesión, una sola vez por sesión
    private static final String ALERTA_LN_EN_VISTA = "alertaListaNegraEnVista";
    private boolean alertaListaNegraPendiente;
    private int avisosListaNegraSinVer;
    private int cfdiEnProcesoListaNegra;

    private static final long serialVersionUID = 109480182528386363L;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade ejbFacade;
    private RnGcUsuariosTbl usuarioTbl;

    @EJB 
    private RnGcAceptacionTerminosTblFacade rnGcAceptacionTerminosTblFacade;
    private boolean aceptaCheckbox;

    @EJB 
    private RnGcTerminosCondicionesTblFacade rnGcTerminosCondicionesTblFacade;

    private String pwd;
    private String msg;
    private String user;
    private String nombreCompleto;
    private String urlFotoModulo;
    private String menuSeleccionado;
    /*@PersistenceContext(unitName = "RN_GC")*/
    private EntityManager em;
    @Resource
    javax.transaction.UserTransaction utx;
    HttpSession session;

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getPwd() {
        return pwd;
    }

    public void setPwd(String pwd) {
        this.pwd = pwd;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }   
    // Temrinos y condicones 
    public boolean isAceptaCheckbox() {return aceptaCheckbox;}
    public void setAceptaCheckbox(boolean aceptaCheckbox) {this.aceptaCheckbox=aceptaCheckbox;}

    public String validateUsernamePassword() throws ClassNotFoundException, Exception {
        System.out.println("Entre a validateUsernamePassword");
        pwd = encriptarPwd(pwd);
        boolean valid = loginDAO.validate(user, pwd);
        System.out.println("valid: " + valid);
        if (valid) {
            // Checkbox de terminos y condiciones 
            if (!aceptaCheckbox){
                FacesContext.getCurrentInstance().addMessage("loginButon", new FacesMessage(FacesMessage.SEVERITY_WARN,"Debes acpetar los Términos y Condiciones", "Marca la casilla para continuar"));
                return "login.xhtml";
            }
            System.out.println("Clave de Usuario y Password CORRECTO");
            setNombreCompleto(loginDAO.getNombreUsuario(user, pwd));
            if (session == null)
                session = SessionUtils.getSession();            
            session.setAttribute("username", user);
            session.setAttribute("nombreCompleto", getNombreCompleto());
            System.out.println("Usuario: " + String.valueOf(session.getAttribute("username")));
            System.out.println("NC: " + String.valueOf(session.getAttribute("nombreCompleto")));
            cargarPerfiles();
            registrarAceptacionTerminos();
            prepararAlertaListaNegra();
            return "admin.xhtml?faces-redirect=true";
        } else {
            FacesContext.getCurrentInstance().addMessage(
                    "loginButon",
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                                    "Clave de Usuario y Contraseña incorrectos",
                                    "Por favor ingresa la clave de usuario y contraseña correctos"));
            return "login.xhtml";
        }
    }

    /**
     * CTR-12 (B1): cuenta los avisos de listas negras sin ver y los CFDI "En proceso" con una
     * contraparte vigente en una lista. Si falla no impide el inicio de sesión.
     */
    private void prepararAlertaListaNegra() {
        alertaListaNegraPendiente = false;
        avisosListaNegraSinVer = 0;
        cfdiEnProcesoListaNegra = 0;
        if (usuarioTbl == null) {
            return;
        }
        try {
            int[] conteo = listaNegraService.alertaInicio(usuarioTbl.getId());
            avisosListaNegraSinVer = conteo[0];
            cfdiEnProcesoListaNegra = conteo[1];
            alertaListaNegraPendiente = conteo[0] > 0 || conteo[1] > 0;
        } catch (RuntimeException ex) {
            java.util.logging.Logger.getLogger(getClass().getName()).log(Level.WARNING, "CTR-12: no se pudieron contar los avisos de listas negras", ex);
        }
    }

    /**
     * CTR-12 (B1): true en la primera página con la plantilla después de iniciar sesión. La
     * marca queda en esa vista (sigue en sus peticiones ajax) y no vuelve a salir en la sesión.
     */
    public boolean isMostrarAlertaListaNegra() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc == null || fc.getViewRoot() == null) {
            return false;
        }
        java.util.Map<String, Object> vista = fc.getViewRoot().getViewMap();
        if (alertaListaNegraPendiente) {
            alertaListaNegraPendiente = false;
            vista.put(ALERTA_LN_EN_VISTA, Boolean.TRUE);
        }
        return Boolean.TRUE.equals(vista.get(ALERTA_LN_EN_VISTA));
    }

    /** Al cerrar el diálogo deja de mostrarse también en esta vista. */
    public void cerrarAlertaListaNegra() {
        FacesContext fc = FacesContext.getCurrentInstance();
        if (fc != null && fc.getViewRoot() != null) {
            fc.getViewRoot().getViewMap().remove(ALERTA_LN_EN_VISTA);
        }
    }

    public int getAvisosListaNegraSinVer() {
        return avisosListaNegraSinVer;
    }

    public int getCfdiEnProcesoListaNegra() {
        return cfdiEnProcesoListaNegra;
    }

    public String logout() {
        System.out.println("logout");
        HttpSession session = SessionUtils.getSession();
        session.invalidate();
        return "/login.xhtml?faces-redirect=true";
    }
    // Nuevo metodo para los terminos y condiciones 
    private void registrarAceptacionTerminos(){
        try{
            int usuarioId = loginDAO.getUsuarioId(user);
            RnGcUsuariosTbl usuarioBd = getRnGcUsuariosTbl(usuarioId);
            RnGcTerminosCondicionesTbl vigente = rnGcTerminosCondicionesTblFacade.obtenerVigente();
            RnGcAceptacionTerminosTbl aceptacion = new RnGcAceptacionTerminosTbl();
            aceptacion.setUsuarioId(usuarioBd);
            aceptacion.setVersion(vigente != null ? vigente.getVersion() : "1.0");
            aceptacion.setEstado("ACEPTADO");
            aceptacion.setFechaHora(new java.util.Date());
            rnGcAceptacionTerminosTblFacade.create(aceptacion);
        }   catch (Exception e){
            e.printStackTrace();
        }
    }

    // metodo para poder ver el id en el menu principal 
    private RnGcUsuariosTbl obtenerUsuarioActual(){
        try {
            mx.com.rocketnegocios.util.UsuarioFirmado usuarioFirmado = new mx.com.rocketnegocios.util.UsuarioFirmado();
            int usuarioId = usuarioFirmado.obtenerIdUsuario();
            RnGcUsuariosTbl u = getRnGcUsuariosTbl(usuarioId);
            System.out.println("DEBUG obtenerUsuarioActual -> usuarioId: " + usuarioId + " | encontrado: " + u + " | tipoCuenta: " + (u != null ? u.getTipoCuenta() : "null"));
            return u;
        } catch (Exception e){
            e.printStackTrace();
            return null;
        }
    }

    public boolean isEsDespacho(){
        RnGcUsuariosTbl u = obtenerUsuarioActual();
        return u != null && "DESPACHO".equals(u.getTipoCuenta());
    }
    public Integer getIdDespachoActual(){
        RnGcUsuariosTbl u = obtenerUsuarioActual();
        return u != null ? u.getId() : null;
    }

    public String obtenerRfcParaLogo(){
        RnGcUsuariosTbl u = obtenerUsuarioActual();
        if (u == null){
            return "";
        }
        if (u.getDespachoId() != null) {
            return u.getDespachoId().getRfc();
        }
        return u.getRfc();
    }
    

    public String getTerminosVigentesContenido() {
    RnGcTerminosCondicionesTbl vigente = rnGcTerminosCondicionesTblFacade.obtenerVigente();
    return vigente != null ? vigente.getContenido() : "No hay Términos y Condiciones publicados.";
}




    public String getMenuSeleccionado() {
        System.out.println("getMenuSeleccionado()");
        return menuSeleccionado;
    }

    public void setMenuSeleccionado(String menuSeleccionado) {
        if (session == null)
            session = SessionUtils.getSession();
        session.setAttribute("nombreMenu", menuSeleccionado);
        System.out.println("setAttribute: " + menuSeleccionado);
        this.menuSeleccionado = menuSeleccionado;
    }

    public String getUrlFotoModulo() {
        String urlIcon = "/resources/images/logoAdminContable.png";
        if (session == null)
            session = SessionUtils.getSession();
        String menuSeleccionado = String.valueOf(session.getAttribute("nombreMenu"));
        switch (menuSeleccionado) {
            default:
                urlIcon = "/resources/images/logoAdminContable.png";
                break;
        }
        System.out.println("menuSeleccionado: " + menuSeleccionado);
        this.urlFotoModulo = urlIcon;
        return urlFotoModulo;
    }

    public void setUrlFotoModulo(String urlFotoModulo) {
        this.urlFotoModulo = urlFotoModulo;
    }

    public static String toSHA1(String cadena) {
        return DigestUtils.shaHex(cadena);
    }

    public RnGcUsuariosTbl getRnGcUsuariosTbl(java.lang.Integer id) {
        return ejbFacade.find(id);
    }

    /** Avisa al usuario cómo pedir el cambio de contraseña, con el servicio único de correo. */
    private boolean enviarAvisoContrasenia(String correo) {
        try {
            servicioCorreo.enviar(correo, "Cambio de contraseña",
                    "Envia un correo al administrador del sistema para solicitar tu cambio de contraseña");
            return true;
        } catch (javax.mail.MessagingException | RuntimeException ex) {
            java.util.logging.Logger.getLogger(Login.class.getName()).log(Level.WARNING, "No se pudo enviar el aviso de contraseña", ex);
            return false;
        }
    }

    public String modificarPassword() throws ClassNotFoundException {
        System.out.println("Modificando Password");
        int usuarioId = loginDAO.getUsuarioId(user);
        String paginaCargar = "login.xhtml";
        usuarioTbl = getRnGcUsuariosTbl(usuarioId);
        if (usuarioTbl != null) {
            if (!usuarioTbl.getUsuarioClave().contains("@")) {
                FacesContext.getCurrentInstance().addMessage(
                        "modifpwd",
                        new FacesMessage(FacesMessage.SEVERITY_WARN,
                                "La clave de usuario de " + usuarioTbl.getUsuarioClave() + " no es un correo valido",
                                "Por favor solicita la actualización de tus datos"));
                paginaCargar = "login.xhtml";
                System.out.println("ModificarPassword: " + usuarioTbl.getUsuarioClave() + " No es un correo valido");
            } else {
                if (enviarAvisoContrasenia(usuarioTbl.getUsuarioClave())) {
                    FacesContext.getCurrentInstance().addMessage(
                            "modifPwd",
                            new FacesMessage(FacesMessage.SEVERITY_INFO,
                                    "Se ha enviado al correo " + usuarioTbl.getUsuarioClave() + " las instrucciones para cambiar la contraseña",
                                    "Porfavor revisa tu bandeja de entrada y tu carpeta de spam"));
                    paginaCargar = "postEnvio.xhtml";
                    System.out.println("modificarPassword: Correo enviado a " + usuarioTbl.getUsuarioClave());
                } else {
                    FacesContext.getCurrentInstance().addMessage(
                            "modifPwd",
                            new FacesMessage(FacesMessage.SEVERITY_WARN,
                                    "No fue posible enviar el correo electrónico a la dirección registrada",
                                    "Porfavor solicita al administrador la actualización de tus datos"));
                    System.out.println("modificarPassword: No fue posible enviar el correo a " + usuarioTbl.getUsuarioClave());
                }
            }
        } else {
            FacesContext.getCurrentInstance().addMessage(
                    "modifPwd",
                    new FacesMessage(FacesMessage.SEVERITY_WARN,
                            "No se encuentra usuario con esta clave",
                            "Por favor verifica tu información"));
            System.out.println("El usuario no esta registrado");
        }
        return paginaCargar;
    }

    private void cargarPerfiles() throws ClassNotFoundException {
        System.out.println("Entrando a cargarPerfiles");
        String listaPerfiles = "";
        List<RnGcUsuariosPerfilesTbl> listaUsuarioPerfiles;
        int usuarioId = loginDAO.getUsuarioId(user);
        System.out.println("UsuarioId: " + usuarioId);
        usuarioTbl = getRnGcUsuariosTbl(usuarioId);
        System.out.println("usuarioTbl: " + usuarioTbl);
        if (usuarioTbl != null) {
            listaUsuarioPerfiles = rnGeUsuarioPerfilesTblFacade.obtenerPerfilesPorUsuario(usuarioTbl);
            for (int i = 0; i < listaUsuarioPerfiles.size(); i++) {
                RnGcUsuariosPerfilesTbl get = listaUsuarioPerfiles.get(i);
                // Los perfiles vencidos no dan permisos (antes el menú ya no los mostraba,
                // pero seguían en listaPerfiles y contaban para el filtro y los controladores).
                if (!mx.com.rocketnegocios.util.UsuarioFirmado.perfilVigente(get.getFechaFinal())) {
                    continue;
                }
                listaPerfiles = listaPerfiles + "," + get.getPerfilesId().getPerfilNombre();
            }
            session.setAttribute("usuarioId", usuarioId);
            session.setAttribute("listaPerfiles", listaPerfiles);
            // CTR-06: verificacion en segundo plano de descargas SAT pendientes;
            // no debe impedir el login si falla.
            try {
                verificadorDescargaSat.verificarPendientesAsync(usuarioId);
            } catch (RuntimeException ex) {
                java.util.logging.Logger.getLogger(getClass().getName()).log(Level.WARNING, "CTR-06: no se pudo lanzar la verificacion SAT", ex);
            }
        }
        System.out.println("listaPerfiles: " + usuarioId + listaPerfiles);
        // Metodo para la filtracion de usuarios y que menus pueden ver 
        List<Integer> idsAlcance; 
        if ("DESPACHO".equals(usuarioTbl.getTipoCuenta())){
            idsAlcance = ejbFacade.obtenerIdsGrupoDespacho(usuarioTbl.getId());
        } else {
            idsAlcance = new ArrayList<>();
            idsAlcance.add(usuarioTbl.getId());
        }
        StringBuilder idsTexto = new StringBuilder();
        for (Integer id : idsAlcance){
            if (idsTexto.length() > 0){
                idsTexto.append(",");
            }
            idsTexto.append(id);
        }
        session.setAttribute("idsAlcanceUsuario", idsTexto.toString());
        session.setAttribute("tipoCuenta", usuarioTbl.getTipoCuenta());
    }
    
        public void persist(Object object){
        try{
            utx.begin();
            em.persist(object);
            utx.commit();
        }catch(Exception e){
            java.util.logging.Logger.getLogger(getClass().getName()).log(Level.SEVERE, "exception caught", e);
            throw new RuntimeException (e);
        }
    }
        
         public String encriptarPwd(String plainPwd) throws Exception{
        TrippleDes td;
        td = new TrippleDes();
        String encrypted=td.encrypt(plainPwd);

        // LOGIN.1: comentado para no escribir contrasenas (en claro o cifradas con 3DES reversible) en server.log
        // System.out.println("Texto para Encryptar: "+ plainPwd);
        // System.out.println("Texto Encryptado:" + encrypted);
        // desencriptarPwd();
        
        return encrypted;
    }
         /*temporal*/
         public String desencriptarPwd() throws Exception {
            String encryptedPwd = "8WJDu4FfFn6CWtJYSYXk/A==";
            TrippleDes td;
            td = new TrippleDes();
            String decrypted = td.decrypt(encryptedPwd);
            // LOGIN.1: comentado para no escribir contrasenas (en claro o cifradas con 3DES reversible) en server.log
            // System.out.println("Texto Encryptado:" + decrypted);
            return decrypted;
        }         
         /*temporal*/

}
