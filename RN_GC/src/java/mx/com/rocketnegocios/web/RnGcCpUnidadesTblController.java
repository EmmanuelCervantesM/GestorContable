package mx.com.rocketnegocios.web;

import mx.com.rocketnegocios.entities.RnGcCpUnidadesTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcCpUnidadesTblFacade;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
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

@Named("rnGcCpUnidadesTblController")
@SessionScoped
public class RnGcCpUnidadesTblController implements Serializable {

    @EJB
    private mx.com.rocketnegocios.beans.RnGcCpUnidadesTblFacade ejbFacade;
    private List<RnGcCpUnidadesTbl> items = null;
    private List<RnGcCpUnidadesTbl> itemsSelectOne = null;
    private RnGcCpUnidadesTbl selected;
    private final UsuarioFirmado usuarioFirmado = new UsuarioFirmado();

    public RnGcCpUnidadesTblController() {
    }

    public RnGcCpUnidadesTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcCpUnidadesTbl selected) {
        this.selected = selected;
    }

    protected void setEmbeddableKeys() {
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    private RnGcCpUnidadesTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcCpUnidadesTbl prepareCreate() {
        selected = new RnGcCpUnidadesTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCpUnidadesTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
            itemsSelectOne = null;
        }
    }

    public void update() {
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCpUnidadesTblUpdated"));
        itemsSelectOne = null;
    }

    public void destroy() {
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcCpUnidadesTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
            itemsSelectOne = null;
        }
    }

    /** El administrador ve todos; las demás cuentas, solo lo suyo (y un despacho, lo de sus contribuyentes). */
    private List<RnGcCpUnidadesTbl> delAlcance() {
        return usuarioFirmado.esAdministrador() ? getFacade().findAll()
                : getFacade().findByCreadoPor(usuarioFirmado.obtenerIdsAlcance());
    }

    public List<RnGcCpUnidadesTbl> getItems() {
        if (items == null) {
            items = delAlcance();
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

    public RnGcCpUnidadesTbl getRnGcCpUnidadesTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcCpUnidadesTbl> getItemsAvailableSelectMany() {
        return delAlcance();
    }

    public List<RnGcCpUnidadesTbl> getItemsAvailableSelectOne() {
        if (itemsSelectOne == null) {
            itemsSelectOne = delAlcance();
        }
        return itemsSelectOne;
    }

    @FacesConverter(forClass = RnGcCpUnidadesTbl.class)
    public static class RnGcCpUnidadesTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcCpUnidadesTblController controller = (RnGcCpUnidadesTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcCpUnidadesTblController");
            return controller.getRnGcCpUnidadesTbl(getKey(value));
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
            if (object instanceof RnGcCpUnidadesTbl) {
                RnGcCpUnidadesTbl o = (RnGcCpUnidadesTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcCpUnidadesTbl.class.getName()});
                return null;
            }
        }

    }

}
