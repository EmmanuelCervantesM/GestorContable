package mx.com.rocketnegocios.web;

import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import mx.com.rocketnegocios.entities.RnGcPolizaHeaderTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcPolizaHeaderTblFacade;

import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.bean.ManagedProperty;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;
import mx.com.rocketnegocios.beans.RnGcCatalogoCuentasTblFacade;
import mx.com.rocketnegocios.beans.RnGcPeriodosTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcCatalogoCuentasTbl;
import mx.com.rocketnegocios.entities.RnGcMonedasTbl;
import mx.com.rocketnegocios.entities.RnGcPeriodosTbl;
import mx.com.rocketnegocios.entities.RnGcPolizaLineasTbl;
import mx.com.rocketnegocios.entities.RnGcTipoPoliza;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.primefaces.event.RowEditEvent;

@Named("rnGcPolizaHeaderTblController")
@SessionScoped
public class RnGcPolizaHeaderTblController implements Serializable {

    @EJB
    private RnGcPolizaHeaderTblFacade ejbFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade usuarioFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcTipoPolizaFacade tipoPolizaFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcMonedasTblFacade monedasFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcPolizaLineasTblFacade polizaLineasFacade;

    @EJB
    private RnGcCatalogoCuentasTblFacade catalogoCuentasFacade;

    @EJB
    private RnGcPeriodosTblFacade periodosFacade;

    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    // ===================================
    // CAMPOS DE ESTADO
    // ===================================

    private List<RnGcPolizaHeaderTbl> items = null;
    private RnGcPolizaHeaderTbl selected;

    // Usuario firmado (siempre lo has usado así)
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();

    // Fechas para cálculo de secuencias, etc.
    private Date fechaActual;
    private Date primerDia;
    private Date ultimoDia;
    
    private RnGcPolizaHeaderTbl polizaDetalle;
    
    private Integer tipoPolizaIdSeleccionado;

    public Integer getTipoPolizaIdSeleccionado() {
        return tipoPolizaIdSeleccionado;
    }

    public void setTipoPolizaIdSeleccionado(Integer tipoPolizaIdSeleccionado) {
        System.out.println("SET tipoPolizaIdSeleccionado = " + tipoPolizaIdSeleccionado);
        this.tipoPolizaIdSeleccionado = tipoPolizaIdSeleccionado;
    }

        // ===== Detalle y PDF de la póliza =====
    @EJB
    private mx.com.rocketnegocios.beans.RnGcImagenesTblFacade imagenesFacade;

    private List<RnGcPolizaLineasTbl> lineasDetalle = new ArrayList<>();
    private transient org.primefaces.model.StreamedContent polizaPdf;

    // El formato se compila una sola vez; después se reutiliza
    private static volatile net.sf.jasperreports.engine.JasperReport formatoPoliza;

    public void prepararDetalle(RnGcPolizaHeaderTbl item) {
        this.polizaDetalle = item;
        this.selected = item;
        this.lineasDetalle = item == null ? new ArrayList<>() : polizaLineasFacade.findByPolizaHeader(item);
    }

    public List<RnGcPolizaLineasTbl> getLineasDetalle() {
        return lineasDetalle;
    }

    public BigDecimal getTotalCargosDetalle() {
        return sumarDetalle(true);
    }

    public BigDecimal getTotalAbonosDetalle() {
        return sumarDetalle(false);
    }

    private BigDecimal sumarDetalle(boolean cargos) {
        BigDecimal total = BigDecimal.ZERO;
        for (RnGcPolizaLineasTbl l : lineasDetalle) {
            total = total.add(importe(cargos ? l.getCargo() : l.getAbono()));
        }
        return total;
    }

    private static BigDecimal importe(Double valor) {
        return BigDecimal.valueOf(valor == null ? 0 : valor).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public org.primefaces.model.StreamedContent getPolizaPdf() {
        return polizaPdf;
    }

    public void exportarPolizaPdf() {
        polizaPdf = null;
        if (polizaDetalle == null) {
            JsfUtil.addErrorMessage("Selecciona una póliza.");
            return;
        }
        RnGcPolizaHeaderTbl p = polizaDetalle;

        List<Map<String, ?>> filas = new ArrayList<>();
        for (RnGcPolizaLineasTbl l : lineasDetalle) {
            RnGcCatalogoCuentasTbl c = l.getCatalogoCuentasId();
            Map<String, Object> f = new HashMap<>();
            f.put("cuenta", c == null ? "" : c.getNumeroCuentaVisible());
            f.put("descripcion", c == null ? "" : c.getDescripcionCuenta());
            f.put("concepto", l.getConcepto());
            f.put("cargo", importe(l.getCargo()));
            f.put("abono", importe(l.getAbono()));
            filas.add(f);
        }

        RnGcUsuariosTbl empresa = usuariosFacade.obtenerUsuarioPorId(p.getCreadoPor());
        String rfc = empresa == null || empresa.getRfc() == null ? "" : empresa.getRfc().trim().toUpperCase();
        String tipo = p.getTipoPolizaId() == null ? "" : p.getTipoPolizaId().getDescripcion();
        boolean cancelada = "C".equals(p.getEstatus());

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("P_EMPRESA", empresa == null ? "" : empresa.getNombreCompleto());
        parametros.put("P_RFC", rfc);
        parametros.put("P_LOGO", logoPoliza(rfc));
        parametros.put("P_FECHA_HORA", new Date());
        parametros.put("P_TIPO", tipo);
        parametros.put("P_NUMERO", String.valueOf(p.getNumeroPoliza()));
        parametros.put("P_FECHA", p.getFecha());
        parametros.put("P_PERIODO", p.getPeriodoId() == null ? "" : p.getPeriodoId().getMes() + "/" + p.getPeriodoId().getAnio());
        parametros.put("P_CONCEPTO", p.getConcepto());
        parametros.put("P_MONEDA", p.getTipoMoneda() == null ? "" : p.getTipoMoneda().getCMoneda()
                + (p.getTipoCambio() == null || p.getTipoCambio() == 1 ? "" : "  (tipo de cambio " + p.getTipoCambio() + ")"));
        parametros.put("P_CANCELADA", !cancelada ? null : "CANCELADA. Motivo: "
                + (p.getAdicional1() == null || p.getAdicional1().trim().isEmpty() ? "sin motivo registrado" : p.getAdicional1()));

        try (java.io.InputStream jrxml = FacesContext.getCurrentInstance().getExternalContext()
                .getResourceAsStream("/resources/Reports/poliza_detalle.jrxml")) {
            if (formatoPoliza == null) {
                formatoPoliza = net.sf.jasperreports.engine.JasperCompileManager.compileReport(jrxml);
            }
            JasperPrint impresion = JasperFillManager.fillReport(formatoPoliza, parametros,
                    filas.isEmpty() ? new net.sf.jasperreports.engine.JREmptyDataSource(0)
                            : new net.sf.jasperreports.engine.data.JRMapCollectionDataSource(filas));
            String nombre = ("Poliza_" + tipo + "_" + p.getNumeroPoliza() + "_" + new SimpleDateFormat("yyyyMMdd").format(p.getFecha()))
                    .replaceAll("[^\\p{Alnum}_-]", "");
            polizaPdf = new org.primefaces.model.DefaultStreamedContent(
                    new java.io.ByteArrayInputStream(JasperExportManager.exportReportToPdf(impresion)), "application/pdf", nombre + ".pdf");
        } catch (Exception ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar el PDF de la póliza", ex);
            JsfUtil.addErrorMessage("No se pudo generar el PDF de la póliza.");
        }
    }

    //logo del RFC si no tiene el del ADMINISTRADOR si tampoco hay el PDF sale sin logo
    private java.io.InputStream logoPoliza(String rfc) {
        mx.com.rocketnegocios.entities.RnGcImagenesTbl img = rfc.isEmpty() ? null : imagenesFacade.obtenerImagenPorRFC(rfc);
        if (img == null || img.getFoto() == null) {
            img = imagenesFacade.obtenerImagenPorRFC("ADMINISTRADOR");
        }
        return img == null || img.getFoto() == null ? null : new java.io.ByteArrayInputStream(img.getFoto());
    }

    public RnGcPolizaHeaderTbl getPolizaDetalle() {
        return polizaDetalle;
    }

    public void setPolizaDetalle(RnGcPolizaHeaderTbl polizaDetalle) {
        this.polizaDetalle = polizaDetalle;
    }

    private RnGcUsuariosTbl usuarioId = null;

    // Líneas de póliza
    private List<RnGcPolizaLineasTbl> itemsPolizaLineas;
    private RnGcPolizaLineasTbl lineaSelected;

    // Línea que se usa en el modal “Nuevo Asiento”
    private RnGcPolizaLineasTbl nuevaLinea;

    // Cuenta por defecto para onAddNew (sigue existiendo)
    private RnGcCatalogoCuentasTbl catalogodeCuentas = new RnGcCatalogoCuentasTbl(1);

    // Totales
    private Double cargos = 0.0, cargo = 0.0;
    private Double abonos = 0.0, abono = 0.0;
    private Double diferencia = 0.0;

    private String concepto = "";

    private List<RnGcPolizaHeaderTbl> listaPolizasPorUsuario = null;

    public RnGcPolizaHeaderTblController() {
    }

    @PostConstruct
    public void init() {
        nuevaLinea = new RnGcPolizaLineasTbl();
    }

    // ===================================
    // GETTERS / SETTERS BÁSICOS
    // ===================================
    
    public RnGcPolizaLineasTbl getNuevaLinea() {
        if (nuevaLinea == null) {
            nuevaLinea = new RnGcPolizaLineasTbl();
        }
        return nuevaLinea;
    }

    public void setNuevaLinea(RnGcPolizaLineasTbl nuevaLinea) {
        this.nuevaLinea = nuevaLinea;
    }

    /** Se llama al dar clic en "Agregar nuevo asiento" */
    public void prepararNuevaLinea() {
        nuevaLinea = new RnGcPolizaLineasTbl();
        nuevaLinea.setAbono(0.0);
        nuevaLinea.setCargo(0.0);

        if (selected != null) {
            nuevaLinea.setConcepto(selected.getConcepto());
            nuevaLinea.setPolizaHeaderId(selected);
        }
    }

    /** Se llama al dar clic en "Aceptar" del modal */
    public void agregarNuevaLinea() {
        String error = validarAsiento(nuevaLinea);
        if (error != null) {
            JsfUtil.addErrorMessage(error);
            FacesContext.getCurrentInstance().validationFailed();
            return;
        }
        getItemsPolizaLineas().add(nuevaLinea);
        calcularSuma();
        nuevaLinea = new RnGcPolizaLineasTbl();
    }

    private double monto(Double valor) {
        return valor == null ? 0.0 : Math.round(valor * 100.0) / 100.0;
    }

    /** Devuelve el error del asiento, o null si es correcto. */
    private String validarAsiento(RnGcPolizaLineasTbl linea) {
        if (linea == null || linea.getCatalogoCuentasId() == null) {
            return "Selecciona la cuenta del asiento.";
        }
        double c = monto(linea.getCargo());
        double a = monto(linea.getAbono());
        linea.setCargo(c);
        linea.setAbono(a);
        if (c < 0 || a < 0) {
            return "El cargo y el abono no pueden ser negativos.";
        }
        if (c > 0 && a > 0) {
            return "Captura solo cargo o solo abono, no los dos.";
        }
        if (c == 0 && a == 0) {
            return "Captura un cargo o un abono mayor a cero.";
        }
        return null;
    }

    /** Se compara con == porque los asientos nuevos todavía no tienen id. */
    public void quitarAsiento(RnGcPolizaLineasTbl linea) {
        getItemsPolizaLineas().removeIf(l -> l == linea);
        calcularSuma();
    }
    // getItemsPolizaLineas debe asegurar que nunca sea null:
    public List<RnGcPolizaLineasTbl> getItemsPolizaLineas() {
        if (itemsPolizaLineas == null) {
            itemsPolizaLineas = new ArrayList<>();
        }
        return itemsPolizaLineas;
    }

    public void setItemsPolizaLineas(List<RnGcPolizaLineasTbl> itemsPolizaLineas) {
        this.itemsPolizaLineas = itemsPolizaLineas;
    }

    public RnGcPolizaHeaderTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcPolizaHeaderTbl selected) {
        this.selected = selected;
    }

    public List<RnGcPolizaHeaderTbl> getItems() {
        if (usuarioFirmado.esAdministrador()){
            items = getFacade().findAll(); 
        }else {
            items = getFacade().obtenerCreadoPorLista(usuarioFirmado.obtenerIdsAlcance());
        }
        return items;
    }

    private RnGcPolizaHeaderTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcPolizaLineasTbl getLineaSelected() {
        return lineaSelected;
    }

    public void setLineaSelected(RnGcPolizaLineasTbl lineaSelected) {
        this.lineaSelected = lineaSelected;
    }

    public Double getCargos() {
        return cargos;
    }

    public Double getAbonos() {
        return abonos;
    }

    public Double getDiferencia() {
        return diferencia;
    }

    public Double getCargo() {
        return cargo;
    }

    public void setCargo(Double cargo) {
        this.cargo = cargo;
    }

    public Double getAbono() {
        return abono;
    }

    public void setAbono(Double abono) {
        this.abono = abono;
    }

    public String getConcepto() {
        return concepto;
    }

    public void setConcepto(String concepto) {
        this.concepto = concepto;
    }

    public RnGcCatalogoCuentasTbl getCatalogodeCuentas() {
        return catalogodeCuentas;
    }

    public void setCatalogodeCuentas(RnGcCatalogoCuentasTbl catalogodeCuentas) {
        this.catalogodeCuentas = catalogodeCuentas;
    }

    public List<RnGcPolizaHeaderTbl> getListaPolizasPorUsuario() {
        if (listaPolizasPorUsuario == null) {
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            listaPolizasPorUsuario = ejbFacade.obtenerListaPolizas(usuarioId);
        }
        return listaPolizasPorUsuario;
    }

    public void setListaPolizasPorUsuario(List<RnGcPolizaHeaderTbl> listaPolizasPorUsuario) {
        this.listaPolizasPorUsuario = listaPolizasPorUsuario;
    }

    // ===================================
    // EMBEDDABLE KEYS (HEADER)
    // ===================================

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
        obtenerMoneda();
    }
    
    // ===================================
    // PREPARE CREATE (HEADER + PERÍODO)
    // ===================================

    public RnGcPolizaHeaderTbl prepareCreate() {
        selected = new RnGcPolizaHeaderTbl();
        lineaSelected = new RnGcPolizaLineasTbl();
        tipoPolizaIdSeleccionado = null;
        itemsPolizaLineas = new ArrayList<>();
        nuevaLinea = new RnGcPolizaLineasTbl();
        cargos = 0.0;
        abonos = 0.0;
        diferencia = 0.0;
        selected.setEstatus("V");
        initializeEmbeddableKey();

        // 1. Obtener el id del usuario firmado
        Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;

        // 2. Obtener el usuario desde la BD
        RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;

        // 3. Obtener el periodo activo para ese usuario
        RnGcPeriodosTbl p = (user != null) ? periodosFacade.findActivo(user) : null;

        // 4. Si existe un periodo activo, setearlo en la póliza y fijar la fecha
        if (p != null) {
            selected.setPeriodoId(p);

            int mes = Integer.parseInt(p.getMes());
            int anio = p.getAnio();

            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.set(anio, mes - 1, 1); // primer día del mes

            selected.setFecha(cal.getTime());
        }

        return selected;
    }

    // ===================================
    // CRUD HEADER
    // ===================================


    public void update() {
        persist(PersistAction.UPDATE,
                ResourceBundle.getBundle("/Bundle").getString("RnGcPolizaHeaderTblUpdated"));
        if (!JsfUtil.isValidationFailed()) {
            //Actualiza Conceptos de poliza Linea
            List<RnGcPolizaLineasTbl> polizaLineasList = polizaLineasFacade.obtenerPolizaLineas(selected);
            if (polizaLineasList != null && !polizaLineasList.isEmpty()) {
                String conceptoLinea = polizaLineasList.get(0).getConcepto();
                String conceptoHeader = selected.getConcepto();
                if (conceptoLinea == null || !conceptoLinea.equals(conceptoHeader)) {
                    for (RnGcPolizaLineasTbl pl : polizaLineasList) {
                        try {
                            pl.setConcepto(conceptoHeader);
                            polizaLineasFacade.edit(pl);
                        } catch (Exception e) {
                            System.out.println("Error al actualizar el concepto en línea de póliza");
                        }
                    }
                }
            }
        }
    }

    public void destroy() {
        persist(PersistAction.DELETE,
                ResourceBundle.getBundle("/Bundle").getString("RnGcPolizaHeaderTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null;
            items = null;
        }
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
                    JsfUtil.addErrorMessage(ex,
                            ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
                }
            } catch (Exception ex) {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, null, ex);
                JsfUtil.addErrorMessage(ex,
                        ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
            }
        }
    }

    // ===================================
    // LÍNEAS EXISTENTES (EDIT / DELETE)
    // ===================================

    protected void initializeEmbeddableKeyLinea() {
        lineaSelected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        lineaSelected.setFechaCreacion(new Date());
    }

    protected void setEmbeddableKeysLinea() {
        lineaSelected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        lineaSelected.setUltimaFechaActualizacion(new Date());
    }

    private void persistLinea(PersistAction persistAction, String successMessage) {
        if (lineaSelected != null) {
            try {
                initializeEmbeddableKeyLinea();
                setEmbeddableKeysLinea();
                if (persistAction != PersistAction.DELETE) {
                    polizaLineasFacade.edit(lineaSelected);
                    lineaSelected = new RnGcPolizaLineasTbl();
                } else {
                    itemsPolizaLineas.remove(lineaSelected);
                    lineaSelected = new RnGcPolizaLineasTbl();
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
                    JsfUtil.addErrorMessage(ex,
                            ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
                }
            } catch (Exception ex) {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, null, ex);
                JsfUtil.addErrorMessage(ex,
                        ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
            }
        }
    }

    public void updateLinea() {
        persistLinea(PersistAction.UPDATE,
                ResourceBundle.getBundle("/Bundle").getString("RnGcPolizaLineasTblUpdated"));
    }

    public void eliminarLinea() {
        persistLinea(PersistAction.DELETE,
                ResourceBundle.getBundle("/Bundle").getString("RnGcPolizaLineasTblDeleted"));
    }

    /** Abre la póliza para editar. Trabaja con una copia: si se cierra sin guardar, no cambia nada. */
    public void prepareEdit() {
        RnGcPolizaHeaderTbl poliza = (selected == null || selected.getId() == null) ? null : ejbFacade.find(selected.getId());
        String motivo = motivoNoEditable(poliza);
        if (motivo != null) {
            JsfUtil.addErrorMessage(motivo);
            FacesContext.getCurrentInstance().validationFailed();
            return;
        }
        selected = poliza;
        tipoPolizaIdSeleccionado = poliza.getTipoPolizaId() == null ? null : poliza.getTipoPolizaId().getId();
        itemsPolizaLineas = new ArrayList<>(polizaLineasFacade.findByPolizaHeader(poliza));
        nuevaLinea = new RnGcPolizaLineasTbl();
        calcularSuma();
    }

    /** Devuelve por qué no se puede editar la póliza, o null si sí se puede. */
    private String motivoNoEditable(RnGcPolizaHeaderTbl poliza) {
        if (poliza == null) {
            return "Selecciona una póliza de la lista.";
        }
        if ("C".equals(poliza.getEstatus())) {
            return "La póliza " + poliza.getNumeroPoliza() + " ya está cancelada.";
        }
        if (poliza.getPeriodoId() == null) {
            // Pólizas viejas sin periodo: se les asigna el activo
            RnGcUsuariosTbl user = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            RnGcPeriodosTbl activo = (user == null) ? null : periodosFacade.findActivo(user);
            if (activo == null) {
                return "Se debe activar un periodo para modificar la póliza.";
            }
            poliza.setPeriodoId(activo);
            return null;
        }
        RnGcPeriodosTbl periodo = periodosFacade.find(poliza.getPeriodoId().getId());
        if (periodo == null || !"A".equals(periodo.getEstatus())) {
            return "El periodo " + poliza.getPeriodoId().getMes() + "/" + poliza.getPeriodoId().getAnio()
                    + " de la póliza " + poliza.getNumeroPoliza() + " está cerrado. Reábrelo para modificarla.";
        }
        return null;
    }

    // ===================================
    // CREAR / EDITAR POLIZA COMPLETA
    // ===================================

       /** Guarda los cambios de la póliza. Conserva su número y guarda todo junto o nada. */
    public void editar() {
        try {
            // Se revisa contra la base: pudo cancelarse o cerrarse el periodo mientras se editaba
            RnGcPolizaHeaderTbl actual = (selected == null || selected.getId() == null) ? null : ejbFacade.find(selected.getId());
            String error = motivoNoEditable(actual);
            if (error == null) {
                error = validarEncabezado(actual.getPeriodoId());
            }
            if (error != null) {
                JsfUtil.addErrorMessage(error);
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }
            if (!validarPolizaCuadrada()) {
                return;
            }
            RnGcTipoPoliza tipo = tipoPolizaFacade.find(tipoPolizaIdSeleccionado);
            selected.setTipoPolizaId(tipo);
            selected.setTipoPoliza(tipo.getTipoPoliza());
            selected.setPeriodoId(actual.getPeriodoId());

            int numero = ejbFacade.actualizarConLineas(selected, itemsPolizaLineas, usuarioFirmado.obtenerIdUsuario());

            JsfUtil.addSuccessMessage("Póliza " + numero + " actualizada.");
            obtenerpolizasPorUsuario();
            itemsPolizaLineas = new ArrayList<>();
            selected = null;
        } catch (Exception e) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al editar la póliza", e);
            Throwable causa = e;
            while (causa.getCause() != null && !(causa instanceof IllegalStateException)) {
                causa = causa.getCause();
            }
            JsfUtil.addErrorMessage(causa instanceof IllegalStateException
                    ? causa.getMessage()
                    : "No se pudo guardar la póliza. No se aplicó ningún cambio.");
            FacesContext.getCurrentInstance().validationFailed();
        }
    }
    //cancela la poliza seleccionada en la lista solo si esta vigente y su periodo esta abierto
        public void cancelar() {
        try {
            RnGcPolizaHeaderTbl actual = (selected == null || selected.getId() == null) ? null : ejbFacade.find(selected.getId());
            String error = motivoNoEditable(actual);
            String motivo = motivoCancelacion == null ? "" : motivoCancelacion.trim();
            int usuario = usuarioFirmado.obtenerIdUsuario();
            if (error == null && motivo.isEmpty()) {
                error = "Escribe el motivo de la cancelación.";
            }
            if (error == null && motivo.length() > 45) {
                error = "El motivo no puede pasar de 45 caracteres.";
            }
            if (error == null && !usuariosFacade.contraseniaCorrecta(usuario, contraseniaCancelacion)) {
                error = "La contraseña no es correcta. No se canceló la póliza.";
            }
            if (error != null) {
                JsfUtil.addErrorMessage(error);
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }
            int numero = ejbFacade.cancelar(actual.getId(), usuario, motivo);
            JsfUtil.addSuccessMessage("Póliza " + numero + " cancelada. Ya no suma en los reportes.");
            obtenerpolizasPorUsuario();
            selected = null;
        } catch (Exception e) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al cancelar la póliza", e);
            Throwable causa = e;
            while (causa.getCause() != null && !(causa instanceof IllegalStateException)) {
                causa = causa.getCause();
            }
            JsfUtil.addErrorMessage(causa instanceof IllegalStateException
                    ? causa.getMessage()
                    : "No se pudo cancelar la póliza.");
            FacesContext.getCurrentInstance().validationFailed();
        } finally {
            contraseniaCancelacion = null;
        }
    }

    private String motivoCancelacion;
    private String contraseniaCancelacion;

    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }
    public String getContraseniaCancelacion() { return contraseniaCancelacion; }
    public void setContraseniaCancelacion(String contraseniaCancelacion) { this.contraseniaCancelacion = contraseniaCancelacion; }

    //revisa que la poliza se pueda cancelar antes de abrir la ventana que pide motivo y contraseña
    public void prepararCancelacion() {
        motivoCancelacion = null;
        contraseniaCancelacion = null;
        RnGcPolizaHeaderTbl actual = (selected == null || selected.getId() == null) ? null : ejbFacade.find(selected.getId());
        String error = motivoNoEditable(actual);
        if (error != null) {
            JsfUtil.addErrorMessage(error);
            FacesContext.getCurrentInstance().validationFailed();
            return;
        }
        selected = actual;
    }

    //nombre de quien cancelo la poliza que se ve en detalle una cancelada ya no se modifica asi que es el ultimo usuario
    public String getCanceladaPor() {
        if (polizaDetalle == null || !"C".equals(polizaDetalle.getEstatus())) {
            return "";
        }
        RnGcUsuariosTbl u = usuariosFacade.obtenerUsuarioPorId(polizaDetalle.getUltimaActualizacionPor());
        return u == null || u.getNombreCompleto() == null ? "" : u.getNombreCompleto();
    }

    private String validarEncabezado(RnGcPeriodosTbl periodo) {
        if (tipoPolizaIdSeleccionado == null) {
            return "Selecciona el tipo de póliza.";
        }
        if (selected.getTipoMoneda() == null) {
            return "Selecciona la moneda.";
        }
        if (selected.getTipoCambio() == null || selected.getTipoCambio() <= 0) {
            return "El tipo de cambio debe ser mayor a cero.";
        }
        if (!"V".equals(selected.getEstatus()) && !"C".equals(selected.getEstatus())) {
            return "Selecciona el estatus de la póliza.";
        }
        if (!fechaDentroDePeriodo(selected.getFecha(), periodo)) {
            return "La fecha de la póliza debe estar dentro de su periodo (" + periodo.getMes() + "/" + periodo.getAnio() + ").";
        }
        return null;
    }

    public void crear() {
        try {
            if (!validarPolizaCuadrada()) {
                return;
            }
            Date ahora = new Date();
            Integer uid = usuarioFirmado.obtenerIdUsuario();
            setEmbeddableKeys();
            selected.setFechaCreacion(ahora);
            selected.setCreadoPor(uid);
            for (RnGcPolizaLineasTbl linea : itemsPolizaLineas) {
                linea.setSucursal("-");
                linea.setCreadoPor(uid);
                linea.setFechaCreacion(ahora);
                linea.setUltimaActualizacionPor(uid);
                linea.setUltimaFechaActualizacion(ahora);
            }
            RnGcPolizaHeaderTbl guardada = ejbFacade.guardarConLineas(selected, itemsPolizaLineas);
            JsfUtil.addSuccessMessage("Póliza " + guardada.getNumeroPoliza() + " guardada.");
            obtenerpolizasPorUsuario();
            itemsPolizaLineas = new ArrayList<>();
            selected = new RnGcPolizaHeaderTbl();
        } catch (Exception e) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al crear la póliza", e);
            JsfUtil.addErrorMessage("No se pudo guardar la póliza: " + e.getLocalizedMessage());
            FacesContext.getCurrentInstance().validationFailed();
        }
    }
    public void guardarAciento() {
        if (itemsPolizaLineas != null && !itemsPolizaLineas.isEmpty()) {
            for (RnGcPolizaLineasTbl linea : itemsPolizaLineas) {
                linea.setSucursal("-");
                linea.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                linea.setFechaCreacion(new Date());
                linea.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                linea.setUltimaFechaActualizacion(new Date());
                linea.setPolizaHeaderId(selected);
                linea = polizaLineasFacade.refreshFromDB(linea);
            }
        }
    }

    // ===================================
    // UTILIDADES: SUMAS, EVENTOS TABLA
    // ===================================

    public void calcularSuma() {
        cargos = 0.0;
        abonos = 0.0;
        diferencia = 0.0;

        if (itemsPolizaLineas == null) {
            return;
        }

        for (RnGcPolizaLineasTbl item : itemsPolizaLineas) {
            cargos = cargos + monto(item.getCargo());
            abonos = abonos + monto(item.getAbono());
        }
        diferencia = cargos - abonos;
    }

    public void onRowCancel(RowEditEvent event) {
        FacesMessage msg = new FacesMessage("Edición Cancelada");
        FacesContext.getCurrentInstance().addMessage(null, msg);
    }

    public void onRowEdit(RowEditEvent event) {
        FacesMessage msg = new FacesMessage("Editado Correctamente");
        FacesContext.getCurrentInstance().addMessage(null, msg);
        calcularSuma();
    }

    // ===================================
    // PERÍODO ACTIVO (LABEL Y CALENDARIO)
    // ===================================

    public String getPeriodoActivoDescripcion() {
        Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;
        RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;
        RnGcPeriodosTbl p = (user != null) ? periodosFacade.findActivo(user) : null;

        if (p != null) {
            String mesStr = p.getMes();
            int anioStr = p.getAnio();
            int mesNum;
            try {
                mesNum = Integer.parseInt(mesStr);
            } catch (NumberFormatException e) {
                return mesStr + " " + anioStr;
            }
            return nombreMesEnEsp(mesNum) + " " + anioStr;
        }
        return "Sin periodo activo";
    }

    private String nombreMesEnEsp(int mes) {
        switch (mes) {
            case 1:  return "ENERO";
            case 2:  return "FEBRERO";
            case 3:  return "MARZO";
            case 4:  return "ABRIL";
            case 5:  return "MAYO";
            case 6:  return "JUNIO";
            case 7:  return "JULIO";
            case 8:  return "AGOSTO";
            case 9:  return "SEPTIEMBRE";
            case 10: return "OCTUBRE";
            case 11: return "NOVIEMBRE";
            case 12: return "DICIEMBRE";
            default: return "";
        }
    }

    public Date getMinFechaPeriodo() {
        if (selected == null || selected.getPeriodoId() == null) {
            return null;
        }
        RnGcPeriodosTbl p = selected.getPeriodoId();
        int mes = Integer.parseInt(p.getMes());
        int anio = p.getAnio();

        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes - 1, 1);
        return cal.getTime();
    }

    public Date getMaxFechaPeriodo() {
        if (selected == null || selected.getPeriodoId() == null) {
            return null;
        }
        RnGcPeriodosTbl p = selected.getPeriodoId();
        int mes = Integer.parseInt(p.getMes());
        int anio = p.getAnio();

        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes - 1, 1);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return cal.getTime();
    }

    // ===================================
    // OTRAS UTILIDADES (MONEDA, SECUENCIA)
    // ===================================

    public void obtenerMoneda() {
        RnGcMonedasTbl tipoMoneda = monedasFacade.obtenerMoneda();
        selected.setTipoMoneda(tipoMoneda);
        selected.setTipoCambio(1.0);
    }

    public List<RnGcPolizaHeaderTbl> obtenerpolizasPorUsuario() {
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        listaPolizasPorUsuario = ejbFacade.obtenerListaPolizas(usuarioId);
        return listaPolizasPorUsuario;
    }

    public void obtenerNumeroPoliza() throws ParseException {
        RnGcTipoPoliza tipopoliza = null;
        obtenerFechas();
        if (selected.getTipoPolizaId() != null) {
            tipopoliza = tipoPolizaFacade.tipoPoliza(selected.getTipoPolizaId());
            if (tipopoliza.getFechaFinSecuencia().before(fechaActual)) {
                tipopoliza.setNumeroSecuencia(0);
                tipopoliza.setFechaFinSecuencia(ultimoDia);
                tipoPolizaFacade.edit(tipopoliza);
                tipopoliza = tipoPolizaFacade.tipoPoliza(selected.getTipoPolizaId());
            }
            selected.setNumeroPoliza(tipopoliza.getNumeroSecuencia() + 1);
        } else if ("".equals(selected.getTipoPolizaId())) {
            selected.setNumeroPoliza(0);
        }
    }

    public void obtenerFechas() throws ParseException {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Calendar calendar = Calendar.getInstance();

        String hoy = sdf.format(calendar.getTime());
        fechaActual = sdf.parse(hoy);

        calendar.set(Calendar.DAY_OF_MONTH, 1);
        String diaUno = sdf.format(calendar.getTime());
        primerDia = sdf.parse(diaUno);

        calendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH));
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
        String ultimo = sdf.format(calendar.getTime());
        ultimoDia = sdf.parse(ultimo);
    }

    public void obtenerCatalogoCuenta() {
        catalogodeCuentas =
                catalogoCuentasFacade.obtenerCuentasCreadoPor(usuarioFirmado.obtenerIdUsuario()).get(0);
    }

    /**
     * Método antiguo que agrega una línea “rápida” sin modal. Lo puedes seguir
     * usando o eliminar si ya no se usa.
     */
    public void onAddNew() {
        System.out.println("Preparando para agregar asiento (onAddNew)");
        try {
            RnGcPolizaLineasTbl polizaLinea = new RnGcPolizaLineasTbl();
            obtenerCatalogoCuenta();
            polizaLinea.setAbono(0.0);
            polizaLinea.setCargo(0.0);
            polizaLinea.setCatalogoCuentasId(catalogodeCuentas);
            polizaLinea.setConcepto(selected.getConcepto());
            polizaLinea.setId((int) (Math.random() * 999999999));
            getItemsPolizaLineas().add(polizaLinea);
            FacesMessage msg = new FacesMessage("Nuevo asiento agregado correctamente");
            FacesContext.getCurrentInstance().addMessage(null, msg);
        } catch (Exception e) {
            System.out.println("Error en añadir asiento: " + e.getLocalizedMessage());
        }
    }

    // Converter se queda igual que ya lo tenías...
    @FacesConverter(forClass = RnGcPolizaHeaderTbl.class)
    public static class RnGcPolizaHeaderTblControllerConverter implements Converter {
        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcPolizaHeaderTblController controller =
                    (RnGcPolizaHeaderTblController) facesContext.getApplication().getELResolver()
                            .getValue(facesContext.getELContext(), null, "rnGcPolizaHeaderTblController");
            return controller.getRnGcPolizaHeaderTbl(Integer.valueOf(value));
        }

        @Override
        public String getAsString(FacesContext facesContext, UIComponent component, Object object) {
            if (object == null) {
                return null;
            }
            if (object instanceof RnGcPolizaHeaderTbl) {
                RnGcPolizaHeaderTbl o = (RnGcPolizaHeaderTbl) object;
                return String.valueOf(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE,
                        "object {0} is of type {1}; expected type: {2}",
                        new Object[]{object, object.getClass().getName(), RnGcPolizaHeaderTbl.class.getName()});
                return null;
            }
        }
    }

    public RnGcPolizaHeaderTbl getRnGcPolizaHeaderTbl(Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcPolizaHeaderTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcPolizaHeaderTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    
    private boolean validarPolizaCuadrada() {
        // Aseguramos que los totales estén actualizados
        calcularSuma();

        // Validar que haya al menos un asiento
        if (itemsPolizaLineas == null || itemsPolizaLineas.isEmpty()) {
            FacesMessage msg = new FacesMessage(
                    FacesMessage.SEVERITY_ERROR,
                    "Sin asientos",
                    "Debes capturar al menos un asiento en la póliza."
            );
            FacesContext.getCurrentInstance().addMessage(null, msg);
            FacesContext.getCurrentInstance().validationFailed();
            return false;
        }
        // nuevo 2026 
        if (itemsPolizaLineas.size() < 2) {
            JsfUtil.addErrorMessage("La póliza debe tener al menos dos asientos.");
            FacesContext.getCurrentInstance().validationFailed();
            return false;
        }
        for (RnGcPolizaLineasTbl linea : itemsPolizaLineas) {
            String error = validarAsiento(linea);
            if (error != null) {
                JsfUtil.addErrorMessage(error);
                FacesContext.getCurrentInstance().validationFailed();
                return false;
            }
        }
        // Diferencia entre cargos y abonos
        diferencia = cargos - abonos;

        // Tolerancia por si después usas decimales
        double tolerancia = 0.005;
        if (Math.abs(diferencia) > tolerancia) {
            String detalle = String.format("Cargos: %.2f | Abonos: %.2f | Diferencia: %.2f",
                                           cargos, abonos, diferencia);
            FacesMessage msg = new FacesMessage(
                    FacesMessage.SEVERITY_ERROR,
                    "Póliza descuadrada",
                    "El total de cargos debe ser igual al total de abonos. " + detalle
            );
            FacesContext.getCurrentInstance().addMessage(null, msg);
            FacesContext.getCurrentInstance().validationFailed();
            return false;
        }

        return true;
    }

    
    public void guardarPoliza() {
        System.out.println("=== guardarPoliza() INICIO ===");

        try {
            calcularSuma();

            if (cargos == null) cargos = 0.0;
            if (abonos == null) abonos = 0.0;

            if (Math.abs(cargos - abonos) > 0.0001) {
                JsfUtil.addErrorMessage("Los cargos ($" + cargos +
                        ") y abonos ($" + abonos +
                        ") no cuadran. Verifique los montos antes de guardar.");
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }

            if (selected == null) {
                JsfUtil.addErrorMessage("No existe una póliza seleccionada.");
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }

            // Re-query del periodo activo al guardar (no confiar en prepareCreate)
            Integer uid = usuarioFirmado.obtenerIdUsuario();
            RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;
            RnGcPeriodosTbl periodo = (user != null) ? periodosFacade.findActivo(user) : null;
            if (periodo == null) {
                JsfUtil.addErrorMessage("Se debe activar un periodo");
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }
            selected.setPeriodoId(periodo);
            if (!fechaDentroDePeriodo(selected.getFecha(), periodo)) {
                SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy");
                JsfUtil.addErrorMessage("La fecha de la póliza debe estar dentro del periodo activo ("
                        + fmt.format(periodo.getFechaInicioPeriodo()) + " - "
                        + fmt.format(periodo.getFechaFinPeriodo()) + ").");
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }

            if (tipoPolizaIdSeleccionado != null) {
                RnGcTipoPoliza tipoPoliza = tipoPolizaFacade.find(tipoPolizaIdSeleccionado);
                selected.setTipoPolizaId(tipoPoliza);
                selected.setTipoPoliza(tipoPoliza.getTipoPoliza());

                System.out.println("tipoPolizaIdSeleccionado: " + tipoPolizaIdSeleccionado);
                System.out.println("tipoPoliza seleccionado: " + tipoPoliza.getTipoPoliza());
            } else {
                System.out.println("ERROR: tipoPolizaIdSeleccionado viene NULL");
                JsfUtil.addErrorMessage("Debe seleccionar un tipo de póliza");
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }

            RnGcTipoPoliza tipoPoliza = tipoPolizaFacade.find(tipoPolizaIdSeleccionado);
            selected.setTipoPolizaId(tipoPoliza);
            selected.setTipoPoliza(tipoPoliza.getTipoPoliza());

            setEmbeddableKeys();
            selected.setFechaCreacion(new Date());
            selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());

            System.out.println("tipoPolizaIdSeleccionado: " + tipoPolizaIdSeleccionado);
            System.out.println("tipoPoliza seleccionado: " + tipoPoliza.getTipoPoliza());
            System.out.println("selected.getTipoPolizaId(): " + selected.getTipoPolizaId());
            
            crear();

            System.out.println("=== guardarPoliza() FIN OK ===");
            
        } catch (Exception e) {
            System.out.println("=== ERROR EN guardarPoliza() ===");
            e.printStackTrace();
            System.out.println("Mensaje: " + e.getMessage());
            JsfUtil.addErrorMessage("No se pudo guardar la póliza.");
            FacesContext.getCurrentInstance().validationFailed();
        }
    }

    // Compares calendar dates only (time ignored)
    private boolean fechaDentroDePeriodo(Date fecha, RnGcPeriodosTbl p) {
        if (fecha == null || p.getFechaInicioPeriodo() == null || p.getFechaFinPeriodo() == null) {
            return false;
        }
        long f = soloFecha(fecha);
        return f >= soloFecha(p.getFechaInicioPeriodo()) && f <= soloFecha(p.getFechaFinPeriodo());
    }

    private long soloFecha(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
   
    private void actualizarSaldoCatalogo(RnGcPolizaLineasTbl linea) {
        if (linea == null || linea.getCatalogoCuentasId() == null) {
            return;
        }

        Integer idCuenta = linea.getCatalogoCuentasId().getId();

        BigDecimal cargo = BigDecimal.ZERO;
        BigDecimal abono = BigDecimal.ZERO;

        if (linea.getCargo() != null) {
            cargo = BigDecimal.valueOf(linea.getCargo());   // si cargo es Double
        }
        if (linea.getAbono() != null) {
            abono = BigDecimal.valueOf(linea.getAbono());   // si abono es Double
        }

        System.out.println("[ASIENTO] Cuenta=" + linea.getCatalogoCuentasId().getNumeroCuenta()
                + " saldoActual (antes) se actualizará con cargo=" + cargo + ", abono=" + abono);

        catalogoCuentasFacade.aplicarMovimientoCuenta(idCuenta, cargo, abono);
    }
    
   
   
}

