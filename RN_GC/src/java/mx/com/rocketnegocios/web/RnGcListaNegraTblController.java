package mx.com.rocketnegocios.web;

import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcListaNegraTblFacade;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.component.UIComponent;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import mx.com.rocketnegocios.beans.RnGcPersonasTblFacade;
import mx.com.rocketnegocios.entities.RnGcPersonasTbl;
import mx.com.rocketnegocios.entities.personaListaNegra;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import org.primefaces.event.FileUploadEvent;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import mx.com.rocketnegocios.beans.ActualizadorListasNegras;
import mx.com.rocketnegocios.beans.CorreoAvisosListaNegra;
import mx.com.rocketnegocios.beans.ListaNegraService;
import mx.com.rocketnegocios.entities.RnGcListaNegraAvisoTbl;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.util.listanegra.ListaNegraCsv;
import mx.com.rocketnegocios.util.listanegra.TipoListaNegra;

@Named("rnGcListaNegraTblController")
@SessionScoped
public class RnGcListaNegraTblController implements Serializable {

    @EJB
    private mx.com.rocketnegocios.beans.RnGcListaNegraTblFacade ejbFacade;

    @EJB
    private RnGcPersonasTblFacade personasFacade;

    @EJB
    private ListaNegraService listaNegraService;
    @EJB
    private ActualizadorListasNegras actualizadorListasNegras;
    @EJB
    private mx.com.rocketnegocios.beans.ActualizadorCatalogosSat actualizadorCatalogosSat;
    @EJB
    private CorreoAvisosListaNegra correoAvisos;
    private List<RnGcListaNegraRevisionTbl> revisiones = null;

    // CTR-12: carga de CSV del SAT, revisión del DOF (49 Bis X), cruce y avisos
    private String tipoImportar = TipoListaNegra.LISTA_69B.getEtiqueta();
    private Date fecha49BisX;
    private List<CoincidenciaListaNegra> coincidenciasUsuario = null;
    private List<RnGcListaNegraAvisoTbl> avisos = null;

    private List<RnGcListaNegraTbl> items = null;
    private RnGcListaNegraTbl selected;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private List<personaListaNegra> listaPersonaLN = null;
    private personaListaNegra personaLN = new personaListaNegra();
    private String nombre;
    private String rfc;
    private List<CoincidenciaListaNegra> busqeudaManual = null;

    public RnGcListaNegraTblController() {
    }

    public String getNombre() {
        return nombre;
    }

    public List<CoincidenciaListaNegra> getBusqeudaManual() {
        if(busqeudaManual == null)
            busqeudaManual = new ArrayList<>();
        return busqeudaManual;
    }

    public void setBusqeudaManual(List<CoincidenciaListaNegra> busqeudaManual) {
        this.busqeudaManual = busqeudaManual;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRfc() {
        return rfc;
    }

    public void setRfc(String rfc) {
        this.rfc = rfc;
    }

    public RnGcListaNegraTbl getSelected() {
        return selected;
    }

    public personaListaNegra getPersonaLN() {
        return personaLN;
    }

    public void setPersonaLN(personaListaNegra personaLN) {
        this.personaLN = personaLN;
    }

    public List<personaListaNegra> getListaPersonaLN() {
        List<RnGcPersonasTbl> listaPersonas = new ArrayList<>();
        List<RnGcListaNegraTbl> listaListaNegra = new ArrayList<>();
        List<RnGcListaNegraTbl> listaNegra = new ArrayList<>();
        personaListaNegra personaLN = new personaListaNegra();
        listaPersonaLN = new ArrayList<>();

        listaPersonas = personasFacade.obtenerCreadoPor(usuarioFirmado.obtenerIdUsuario());
        for (RnGcPersonasTbl persona : listaPersonas) {
            listaNegra = getFacade().obtenerXRfc(persona.getRfc());
            if (listaNegra != null && !listaNegra.isEmpty()) {
                listaListaNegra.add(listaNegra.get(0));
                personaLN.setPersona(persona);
                personaLN.setListaNegra(listaNegra.get(0));
                listaPersonaLN.add(personaLN);
                listaNegra = new ArrayList<>();
                personaLN = new personaListaNegra();
            }else{
                listaNegra = new ArrayList<>();
                personaLN = new personaListaNegra();
            }
        }
        return listaPersonaLN;
    }

    public void setListaPersonaLN(List<personaListaNegra> listaPersonaLN) {
        this.listaPersonaLN = listaPersonaLN;
    }

    public void setSelected(RnGcListaNegraTbl selected) {
        this.selected = selected;
    }

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
        selected.setEstado("A");
    }

    private RnGcListaNegraTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcListaNegraTbl prepareCreate() {
        selected = new RnGcListaNegraTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        if (!soloAdministrador()) {
            return;
        }
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcListaNegraTblCreated"));
        FacesMessage.Severity max = FacesContext.getCurrentInstance().getMaximumSeverity();
        boolean ok = max == null || max.compareTo(FacesMessage.SEVERITY_ERROR) < 0;
        if (!JsfUtil.isValidationFailed() && ok) {
            items = null;    // Invalida la lista de items para forzar un re-query.
            // CTR-12.1: persist() hace merge sin recuperar el nuevo id, por eso un segundo
            // submit (doble clic) del mismo objeto insertaría una fila duplicada.
            selected = null;
        }
    }

    public void update() {
        if (!soloAdministrador()) {
            return;
        }
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcListaNegraTblUpdated"));
    }

    public void destroy() {
        if (!soloAdministrador()) {
            return;
        }
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcListaNegraTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcListaNegraTbl> getItems() {
        // CTR-12: solo registros activos; las cargas viejas y los RFC que salieron quedan inactivos
        if (items == null) {
            items = getFacade().obtenerActivos();
        }
        return items;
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

    public RnGcListaNegraTbl getRnGcListaNegraTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcListaNegraTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcListaNegraTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcListaNegraTbl.class)
    public static class RnGcListaNegraTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcListaNegraTblController controller = (RnGcListaNegraTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcListaNegraTblController");
            return controller.getRnGcListaNegraTbl(getKey(value));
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
            if (object instanceof RnGcListaNegraTbl) {
                RnGcListaNegraTbl o = (RnGcListaNegraTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcListaNegraTbl.class.getName()});
                return null;
            }
        }
    }

    /**
     * CTR-12 (A4): búsqueda manual por RFC o, si no hay RFC, por nombre; con semáforo y ligas
     * al DOF. Sin RFC ni nombre (también si vienen null) queda vacía.
     */
    public List<CoincidenciaListaNegra> busqueda() {
        List<CoincidenciaListaNegra> encontradas;
        if(rfc != null && !rfc.trim().isEmpty()){
            encontradas = listaNegraService.coincidencias(rfc);
            rfc = "";
        }else if(nombre != null && !nombre.trim().isEmpty()){
            encontradas = listaNegraService.coincidenciasPorNombre(nombre);
            nombre = "";
        }else{
            encontradas = new ArrayList<>();
        }
        for (CoincidenciaListaNegra c : encontradas) {
            ListaNegraService.paraBusquedaManual(c);
        }
        busqeudaManual = encontradas;
        return busqeudaManual;
    }


    // ------------------------------------------------------------------ CTR-12

    public String getTipoImportar() {
        return tipoImportar;
    }

    public void setTipoImportar(String tipoImportar) {
        this.tipoImportar = tipoImportar;
    }

    public Date getFecha49BisX() {
        return fecha49BisX;
    }

    public void setFecha49BisX(Date fecha49BisX) {
        this.fecha49BisX = fecha49BisX;
    }

    /** Listas que se cargan desde el CSV del SAT. */
    public List<String> getTiposCsv() {
        List<String> tipos = new ArrayList<>();
        for (TipoListaNegra t : TipoListaNegra.values()) {
            if (t.getUrlCsv() != null) {
                tipos.add(t.getEtiqueta());
            }
        }
        return tipos;
    }

    /** Últimas revisiones de la actualización automática (solo administrador). */
    public List<RnGcListaNegraRevisionTbl> getRevisiones() {
        if (revisiones == null) {
            revisiones = listaNegraService.revisionesRecientes(200);
        }
        return revisiones;
    }

    /**
     * Revisiones automáticas que agotaron sus intentos (solo el administrador las ve). Se
     * consulta en cada página (el bean es de sesión) para que el aviso se quite al corregirse.
     */
    public List<RnGcListaNegraRevisionTbl> getRevisionesAgotadas() {
        FacesContext fc = FacesContext.getCurrentInstance();
        Object enPeticion = fc.getAttributes().get("ctr12.revisionesAgotadas");
        if (enPeticion == null) {
            enPeticion = new UsuarioFirmado().esAdministrador()
                    ? listaNegraService.revisionesAgotadas(ActualizadorListasNegras.MAX_INTENTOS)
                    : new ArrayList<RnGcListaNegraRevisionTbl>();
            fc.getAttributes().put("ctr12.revisionesAgotadas", enPeticion);
        }
        @SuppressWarnings("unchecked")
        List<RnGcListaNegraRevisionTbl> l = (List<RnGcListaNegraRevisionTbl>) enPeticion;
        return l;
    }

    public void refrescarRevisiones() {
        revisiones = null;
    }

    /** Corre en segundo plano la revisión de los CSV, del DOF, el cruce con CFDI y los catálogos del SAT. */
    public void revisarAhora() {
        if (!soloAdministrador()) {
            return;
        }
        actualizadorListasNegras.revisarTodo();
        actualizadorCatalogosSat.revisarAhora();
        revisiones = null;
        JsfUtil.addSuccessMessage("Se inició la revisión en segundo plano. Pulse \"Actualizar tabla\" en unos minutos para ver el resultado.");
    }

    /** Carga el CSV del SAT de la lista elegida (69-B, 69-B Bis o una del artículo 69). */
    public void importarCsv(FileUploadEvent event) {
        if (!soloAdministrador()) {
            return;
        }
        TipoListaNegra tipo = TipoListaNegra.porEtiqueta(tipoImportar);
        if (tipo == null || tipo.getColumnasCsv() == 0) {
            JsfUtil.addErrorMessage("Elija la lista (69-B, 69-B Bis o una del artículo 69) antes de cargar el archivo.");
            return;
        }
        ListaNegraCsv.Resultado lectura;
        try (InputStream in = event.getFile().getInputstream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            lectura = ListaNegraCsv.leer(out.toByteArray(), tipo);
        } catch (Exception ex) {
            Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "CTR-12: error al leer el CSV", ex);
            JsfUtil.addErrorMessage("No se pudo leer el archivo: " + ex.getLocalizedMessage());
            return;
        }
        if (lectura.getError() != null) {
            JsfUtil.addErrorMessage(lectura.getError());
            return;
        }
        if (lectura.getFilas().isEmpty() && lectura.getSinRfc().isEmpty()) {
            JsfUtil.addErrorMessage("El archivo no trae registros con RFC válido; no se cargó nada.");
            return;
        }
        ListaNegraService.Resumen r;
        Date inicio = new Date();
        try {
            // La publicación es la del título del CSV ("Información actualizada al ..."), no el día de la carga.
            Date publicacion = lectura.getActualizadoAl();
            String folio = publicacion != null
                    ? ListaNegraCsv.folio(tipo, publicacion)
                    : "CSV " + tipo.getEtiqueta() + " " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            r = listaNegraService.importar(tipo, lectura.getFilas(), lectura.getSinRfc(), usuarioFirmado.obtenerIdUsuario(), folio,
                    publicacion != null ? publicacion : new Date(), true);
        } catch (Exception ex) {
            Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "CTR-12: error al cargar el CSV", ex);
            JsfUtil.addErrorMessage("La carga falló y no se guardó nada: " + ex.getLocalizedMessage());
            return;
        }
        if (!r.isConfirmada()) {
            Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "CTR-12: la carga del CSV {0} se revirtió", tipo.getEtiqueta());
            JsfUtil.addErrorMessage("La carga se revirtió y no se guardó nada (la transacción no se confirmó, posible timeout). Intente de nuevo.");
            return;
        }
        if (r.getAvisos() > 0) {
            correoAvisos.enviarResumenes(inicio);
        }
        items = null;
        coincidenciasUsuario = null;
        avisos = null;
        JsfUtil.addSuccessMessage("Lista " + tipo.getEtiqueta() + " cargada: " + lectura.getFilas().size() + " RFC ("
                + r.getNuevos() + " nuevos, " + r.getActualizados() + " actualizados, " + r.getSinCambios()
                + " sin cambios, " + r.getCorregidos() + " con Ñ o acentos corregidos, " + r.getCambiosEstado()
                + " con cambio de estado, " + r.getBajas() + " ya no aparecen), " + r.getSinRfc()
                + " sin RFC publicado por el SAT. Avisos generados: " + r.getAvisos() + ".");
        if (!lectura.getErrores().isEmpty()) {
            JsfUtil.addWarningMessage(lectura.getErrores().size() + " registros del archivo no se cargaron. "
                    + resumirLista(lectura.getErrores()));
        }
        if (!lectura.getRepetidos().isEmpty()) {
            JsfUtil.addWarningMessage(lectura.getRepetidos().size() + " renglones repiten un RFC; se tomó el episodio con el último movimiento y los que siguen abiertos se muestran como aviso. "
                    + resumirLista(lectura.getRepetidos()));
        }
    }

    /** Revisa las ediciones MAT y VES de la fecha elegida y carga los oficios de 49 Bis fracción X. */
    public void revisar49BisX() {
        if (!soloAdministrador()) {
            return;
        }
        if (fecha49BisX == null) {
            JsfUtil.addErrorMessage("Elija la fecha del DOF a revisar.");
            return;
        }
        ListaNegraService.Resumen49BisX r;
        Date inicio = new Date();
        try {
            r = listaNegraService.importar49BisX(fecha49BisX, usuarioFirmado.obtenerIdUsuario());
        } catch (Exception ex) {
            Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "CTR-12: error al revisar el DOF", ex);
            JsfUtil.addErrorMessage("La revisión del DOF falló y no se guardó nada: " + ex.getLocalizedMessage());
            return;
        }
        if (r.getAvisos() > 0) {
            correoAvisos.enviarResumenes(inicio);
        }
        items = null;
        coincidenciasUsuario = null;
        avisos = null;
        String fecha = new SimpleDateFormat("dd/MM/yyyy").format(fecha49BisX);
        if (r.getCargados().isEmpty() && r.getOmitidos().isEmpty() && r.getErrores().isEmpty()) {
            JsfUtil.addSuccessMessage("Sin oficios 49 Bis X en las ediciones matutina y vespertina del DOF del " + fecha + ".");
        }
        if (!r.getCargados().isEmpty()) {
            JsfUtil.addSuccessMessage("DOF del " + fecha + ": " + r.getRegistros() + " contribuyentes cargados. "
                    + String.join(" ", r.getCargados()) + " Avisos generados: " + r.getAvisos() + ".");
        }
        if (!r.getOmitidos().isEmpty()) {
            JsfUtil.addWarningMessage(String.join(" ", r.getOmitidos()));
        }
        for (String e : r.getErrores()) {
            JsfUtil.addErrorMessage(e);
        }
    }

    private static String resumirLista(List<String> lineas) {
        int max = 5;
        String muestra = String.join(" ", lineas.subList(0, Math.min(max, lineas.size())));
        return lineas.size() > max ? muestra + " (y " + (lineas.size() - max) + " más)" : muestra;
    }

    /**
     * Clientes y proveedores del usuario (y, si es despacho, de sus contribuyentes) que están
     * en alguna lista, con semáforo y ligas al DOF.
     */
    public List<CoincidenciaListaNegra> getCoincidenciasUsuario() {
        if (coincidenciasUsuario == null) {
            coincidenciasUsuario = listaNegraService.coincidenciasDeUsuarios(usuarioFirmado.obtenerIdsAlcance());
        }
        return coincidenciasUsuario;
    }

    public void refrescarCoincidencias() {
        coincidenciasUsuario = null;
        avisos = null;
    }

    /**
     * El controlador es de sesión: sin esto, al volver a Comparación se veían las
     * coincidencias y avisos de la primera visita, aunque una carga posterior los cambiara.
     */
    public void alEntrarComparacion() {
        if (!FacesContext.getCurrentInstance().isPostback()) {
            refrescarCoincidencias();
        }
    }

    /** Avisos sin ver: clientes o proveedores que entraron, cambiaron de estado o salieron de una lista. */
    public List<RnGcListaNegraAvisoTbl> getAvisos() {
        if (avisos == null) {
            avisos = listaNegraService.avisosNoVistos(usuarioFirmado.obtenerIdUsuario());
        }
        return avisos;
    }

    public void marcarAvisosVistos() {
        listaNegraService.marcarAvisosVistos(usuarioFirmado.obtenerIdUsuario());
        avisos = null;
    }

    /** CTR-12: "No aparece en el listado del SAT desde dd/mm/aaaa", o null si sí aparece. */
    /** CTR-12.2: los episodios abiertos del registro con su liga al DOF. */
    public java.util.List<mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra.Abierto> abiertosDe(RnGcListaNegraTbl registro) {
        return listaNegraService.abiertos(registro);
    }

    /** CTR-12.2: «Tiene 2 episodios abiertos: …»; vacío si no hay. */
    public String avisoAbiertosDe(RnGcListaNegraTbl registro) {
        return mx.com.rocketnegocios.util.listanegra.EpisodioAbierto.aviso(
                mx.com.rocketnegocios.util.listanegra.EpisodioAbierto.deTexto(registro == null ? null : registro.getEpisodiosAbiertos()));
    }

    public String noApareceDe(RnGcListaNegraTbl registro) {
        return registro == null ? null
                : mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra.textoNoAparece(registro.getNoApareceDesde());
    }

    public String colorDe(String situacion) {
        String c = mx.com.rocketnegocios.util.listanegra.SemaforoListaNegra.color(situacion);
        return c == null ? "gris" : c;
    }


    /** CTR-12: cambiar las listas negras es solo del administrador (además del AuthorizationFilter). */
    private boolean soloAdministrador() {
        if (new UsuarioFirmado().esAdministrador()) {
            return true;
        }
        JsfUtil.addErrorMessage("Solo el administrador puede modificar las listas negras.");
        return false;
    }

}
