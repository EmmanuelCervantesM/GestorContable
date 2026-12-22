package mx.com.rocketnegocios.web;

import mx.com.rocketnegocios.entities.RnGcTiporelacionTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcTiporelacionTblFacade;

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
import mx.com.rocketnegocios.util.UsuarioFirmado;

@Named("rnGcTiporelacionTblController")
@SessionScoped
public class RnGcTiporelacionTblController implements Serializable {

    @EJB
    private mx.com.rocketnegocios.beans.RnGcTiporelacionTblFacade ejbFacade;
    private List<RnGcTiporelacionTbl> items = null;
    private List<RnGcTiporelacionTbl> itemsSelectOne = null;
    private RnGcTiporelacionTbl selected;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();

    public RnGcTiporelacionTblController() {
    }

    public RnGcTiporelacionTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcTiporelacionTbl selected) {
        this.selected = selected;
    }

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
    }

    private RnGcTiporelacionTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcTiporelacionTbl prepareCreate() {
        selected = new RnGcTiporelacionTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcTiporelacionTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
            itemsSelectOne = null;
        }
    }

    public void update() {
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcTiporelacionTblUpdated"));
        itemsSelectOne = null;
    }

    public void destroy() {
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcTiporelacionTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
            itemsSelectOne = null;
        }
    }

    public List<RnGcTiporelacionTbl> getItems() {
        if (items == null) {
            items = getFacade().findAll();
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

    public RnGcTiporelacionTbl getRnGcTiporelacionTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcTiporelacionTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    /** Solo la clave 04 (Sustitución de los CFDI previos), la única que admite el CFDI de pago. */
    public List<RnGcTiporelacionTbl> getSustitucion() {
        List<RnGcTiporelacionTbl> lista = new java.util.ArrayList<>();
        for (RnGcTiporelacionTbl relacion : getItemsAvailableSelectOne()) {
            if (relacion.getClaveTipoRelacion() != null && relacion.getClaveTipoRelacion().matches("0?4")) {
                lista.add(relacion);
            }
        }
        return lista;
    }

    public List<RnGcTiporelacionTbl> getItemsAvailableSelectOne() {
        if (itemsSelectOne == null) {
            itemsSelectOne = vigentes(getFacade().findAll());
        }
        return itemsSelectOne;
    }

    /** Las relaciones 08 y 09 no están en c_TipoRelacion del CFDI 4.0. */
    static List<RnGcTiporelacionTbl> vigentes(List<RnGcTiporelacionTbl> todos) {
        List<RnGcTiporelacionTbl> lista = new java.util.ArrayList<>(todos);
        lista.removeIf(r -> r.getClaveTipoRelacion() != null && r.getClaveTipoRelacion().matches("0?[89]"));
        return lista;
    }

    @FacesConverter(forClass = RnGcTiporelacionTbl.class)
    public static class RnGcTiporelacionTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcTiporelacionTblController controller = (RnGcTiporelacionTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcTiporelacionTblController");
            return controller.getRnGcTiporelacionTbl(getKey(value));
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
            if (object instanceof RnGcTiporelacionTbl) {
                RnGcTiporelacionTbl o = (RnGcTiporelacionTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcTiporelacionTbl.class.getName()});
                return null;
            }
        }

    }

}
