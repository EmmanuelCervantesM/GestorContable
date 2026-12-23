package mx.com.rocketnegocios.web;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import mx.com.rocketnegocios.entities.RnGcCatalogoCuentasTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcCatalogoCuentasTblFacade;

import java.io.Serializable;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import javax.faces.event.ActionEvent;
import javax.faces.view.ViewScoped;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import mx.com.rocketnegocios.beans.RnGcCodigoAgrupadorSatTblFacade;
import mx.com.rocketnegocios.beans.RnGcMonedasTblFacade;
import mx.com.rocketnegocios.beans.RnGcPeriodosTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.ListaCuentas;
import mx.com.rocketnegocios.entities.RnGcCodigoAgrupadorSatTbl;
import mx.com.rocketnegocios.entities.RnGcMonedasTbl;
import mx.com.rocketnegocios.entities.RnGcPeriodosTbl;
import mx.com.rocketnegocios.entities.RnGcPolizaLineasTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.JRXlsExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsExporterConfiguration;
import net.sf.jasperreports.export.SimpleXlsReportConfiguration;
import net.sf.jasperreports.export.SimpleXlsxExporterConfiguration;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.primefaces.PrimeFaces;
import org.primefaces.context.RequestContext;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.primefaces.model.UploadedFile;
import org.w3c.dom.Attr;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Text;
import java.io.ByteArrayOutputStream; 
// Nuevo para la plantilla
import java.text.Normalizer;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.usermodel.HorizontalAlignment;

@Named("rnGcCatalogoCuentasTblController")
@SessionScoped
public class RnGcCatalogoCuentasTblController implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @PersistenceContext
    private EntityManager em;
    
    @EJB
    private RnGcMonedasTblFacade monedaFacade;
    
    @EJB
    private RnGcCatalogoCuentasTblFacade ejbFacade;
    
    @EJB
    private RnGcMonedasTblFacade ejbMonedas;
    
    @EJB
    private RnGcCodigoAgrupadorSatTblFacade ejbCodigoAgrupadorSat;
    
    @EJB 
    private RnGcPeriodosTblFacade periodosFacade;
    
    @EJB 
    private RnGcUsuariosTblFacade usuariosFacade;
    
    @EJB
    private RnGcCatalogoCuentasTblFacade catalogoCuentasFacade;

    private List<RnGcCatalogoCuentasTbl> items = null;
    private RnGcCatalogoCuentasTbl selected;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private UploadedFile file;
    private StreamedContent downLoadFile, downLoadFileP, downLoadFile1, downLoadFile2, downLoadFile3;
    private byte[] xml = null;
    private List<RnGcPolizaLineasTbl> itemsPolizaLineas = null;
    private List<String> rfcSeleccionado;
    private List<String> listaRfc;
    private boolean valid = true;
    private String motivo = "", nCuenta="",dCuenta="",nivel="",codigo="",natur="",tipo="",subtipo="",rfc="";
    private String motivoVal = "", ndCuentas="",rfcs="";
    private Date periodoActivoInicio;   
    private Date periodoActivoFin;      
    private String periodoActivoLabel; 
    private List<RnGcCatalogoCuentasTbl> prevalidas;
    private List<RnGcCatalogoCuentasTbl> rechazadas;
    private List<Object> rechazadasDetalladas; 
    private int totalLeidas, totPrevalidas, totRechazadas;
    public List<RnGcCatalogoCuentasTbl> getPrevalidas() { return prevalidas; }
    public List<RnGcCatalogoCuentasTbl> getRechazadas() { return rechazadas; }
    public int getTotalLeidas() { return totalLeidas; }
    public int getTotPrevalidas() { return totPrevalidas; }
    public int getTotRechazadas() { return totRechazadas; }
    private Set<String> codigosMonedaValidos = new HashSet<>();
    private static final String REQ_CUENTA      = "cuenta";
    private static final String REQ_DESCRIPCION = "descripción";
    private static final String REQ_TIPO        = "tipo";
    private static final String REQ_SUBTIPO     = "subtipo";
    private static final String REQ_AGRUPADOR   = "agrupador";
    private static final String REQ_MONEDA      = "moneda";
    private static final String REQ_DIOT        = "diot";
    private static final String REQ_RFC         = "rfc";
    private static final String REQ_INICIAL         = "saldo";
    private Map<String, Integer> mapaMonedas = new HashMap<>();
    private Map<String, Integer> idMonedaPorCodigo;
    private Map<String, Integer> idAgrupadorPorCodigo = new HashMap<>();
    private Set<String> codigosAgrupadorValidos = new HashSet<>();
    private boolean agrupadoresCargados = false;
    private RnGcPeriodosTbl periodoActivo;
    private Integer idPeriodoActivo;
    private static final Set<String> CONCEPTOS_DEUDORA = new HashSet<>(Arrays.asList(
        "ACTIVO", "COSTO", "GASTO"
    ));
    private static final Set<String> CONCEPTOS_ACREEDORA = new HashSet<>(Arrays.asList(
        "PASIVO", "CAPITAL", "INGRESO"
    ));
    private String normaliza(String s) {
        return (s == null) ? null : s.trim().toUpperCase(Locale.ROOT);
    }
    
    @EJB
    private RnGcPeriodosTblFacade rnGcPeriodosTblFacade;

    public RnGcPeriodosTbl getPeriodoActivo() {
        if (periodoActivo == null) {
            Integer idUsuario = null;
            try {
                idUsuario = usuarioFirmado != null ? usuarioFirmado.obtenerIdUsuario() : null;
            } catch (Exception e) {
            }
            if (idUsuario != null) {
                periodoActivo = rnGcPeriodosTblFacade.obtenerPeriodoActivo(idUsuario);
            }
        }
        return periodoActivo;
    }

    public String getPeriodoActivoDescripcion() {
        RnGcPeriodosTbl p = getPeriodoActivo();
        if (p == null) {
            return "Sin periodo activo";
        }

        String mesStr = p.getMes();
        int mesNum = Integer.parseInt(mesStr);
        String nombreMes = nombreMesEnEsp(mesNum);

        return nombreMes + " " + p.getAnio();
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
        RnGcPeriodosTbl p = getPeriodoActivo();
        if (p == null) {
            return null;
        }

        int mes = Integer.parseInt(p.getMes());
        int anio = p.getAnio();

        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes - 1, 1);
        return cal.getTime();
    }

    public Date getMaxFechaPeriodo() {
        RnGcPeriodosTbl p = getPeriodoActivo();
        if (p == null) {
            return null;
        }

        int mes = Integer.parseInt(p.getMes());
        int anio = p.getAnio();

        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes - 1, 1);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        return cal.getTime();
    }

    
    @PostConstruct
    public void init() {
        cargarPeriodoActivo();  
        idMonedaPorCodigo = new HashMap<String, Integer>();
        codigosMonedaValidos = new HashSet<String>();

        try {
            cargarMonedasValidas();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(">>> Error cargando monedas válidas en init(): " + e.getMessage());
        }
    }
    
    public void prepararCargaMasiva() {
        RequestContext rc = RequestContext.getCurrentInstance();

        try {
            Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;
            RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;
            RnGcPeriodosTbl p   = (user != null) ? periodosFacade.findActivo(user) : null;

            if (p == null) {
                
                JsfUtil.addErrorMessage("Se debe activar un periodo");
                rc.addCallbackParam("periodoActivo", false);
                return;
            }

            rc.addCallbackParam("periodoActivo", true);

        } catch (Exception e) {
            JsfUtil.addErrorMessage("Ocurrió un error al validar el periodo activo.");
            rc.addCallbackParam("periodoActivo", false);
        }
    }

    public void cargarPeriodoActivo() {
        try {
            Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;
            RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;

            RnGcPeriodosTbl p = (user != null) ? periodosFacade.findActivo(user) : null;
            if (p != null) {
                this.periodoActivo = p;
                this.idPeriodoActivo = p.getId();

                this.periodoActivoInicio = primerDiaMes(p.getFechaInicioPeriodo());
                this.periodoActivoFin    = ultimoDiaMes(p.getFechaInicioPeriodo());

                java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("MMMM yyyy", new java.util.Locale("es","MX"));
                this.periodoActivoLabel = df.format(p.getFechaInicioPeriodo()).toUpperCase(new java.util.Locale("es","MX"));
            } else {
                 this.periodoActivo = null;
                this.idPeriodoActivo = null;
                this.periodoActivoInicio = null;
                this.periodoActivoFin    = null;
                this.periodoActivoLabel  = "Se debe activar un periodo";
            }
        } catch (Exception e) {
            this.periodoActivoInicio = null;
            this.periodoActivoFin    = null;
            this.periodoActivoLabel  = "Se debe activar un periodo";
        }
    }

    private Date primerDiaMes(Date d) {
        if (d == null) return null;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTime(d);
        c.set(java.util.Calendar.DAY_OF_MONTH, 1);
        resetHora(c);
        return c.getTime();
    }
    private Date ultimoDiaMes(Date d) {
        if (d == null) return null;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTime(d);
        c.set(java.util.Calendar.DAY_OF_MONTH, c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
        // último día a 23:59:59.999 para permitir seleccionarlo
        c.set(java.util.Calendar.HOUR_OF_DAY, 23);
        c.set(java.util.Calendar.MINUTE, 59);
        c.set(java.util.Calendar.SECOND, 59);
        c.set(java.util.Calendar.MILLISECOND, 999);
        return c.getTime();
    }
    private void resetHora(java.util.Calendar c) {
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
    }

    public Date getPeriodoActivoInicio() { return periodoActivoInicio; }
    public Date getPeriodoActivoFin()    { return periodoActivoFin; }
    public String getPeriodoActivoLabel(){ return periodoActivoLabel; }

    public void refrescarPeriodoActivo() {
        cargarPeriodoActivo();
    }

    public String getMotivoVal() {
        return motivoVal;
    }

    public void setMotivoVal(String motivoVal) {
        this.motivoVal = motivoVal;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public List<String> getListaRfc() {
        return listaRfc;
    }

    public void setListaRfc(List<String> listaRfc) {
        this.listaRfc = listaRfc;
    }

    public List<String> getRfcSeleccionado() {
        return rfcSeleccionado;
    }

    public void setRfcSeleccionado(List<String> rfcSeleccionado) {
        this.rfcSeleccionado = rfcSeleccionado;
    }

    @EJB
    private mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade usuarioFacade;
    private RnGcUsuariosTbl usuarioId = null;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcCodigoAgrupadorSatTblFacade codigoAgrupadorFacade;

    List<RnGcCatalogoCuentasTbl> listaCuentasSinRegistrar = new ArrayList<>();

    public List<RnGcCatalogoCuentasTbl> getListaCuentasSinRegistrar() {
        return listaCuentasSinRegistrar;
    }

    public void setListaCuentasSinRegistrar(List<RnGcCatalogoCuentasTbl> listaCuentasSinRegistrar) {
        this.listaCuentasSinRegistrar = listaCuentasSinRegistrar;
    }

    public UploadedFile getFile() {
        return file;
    }

    public void setFile(UploadedFile file) {
        this.file = file;
    }

    public RnGcCatalogoCuentasTblController() {
    }

    public RnGcCatalogoCuentasTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcCatalogoCuentasTbl selected) {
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
    
    private RnGcCatalogoCuentasTblFacade getFacade() {
        return ejbFacade;
    }

    public void prepareCreate() {
        RequestContext rc = RequestContext.getCurrentInstance();

        try {
            Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;
            RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;
            RnGcPeriodosTbl p   = (user != null) ? periodosFacade.findActivo(user) : null;

            if (p == null) {
                // NO hay periodo activo
                JsfUtil.addErrorMessage("Se debe activar un periodo");
                rc.addCallbackParam("periodoActivo", false);
                return;
            }

            // SÍ hay periodo activo preparas el selected
            selected = new RnGcCatalogoCuentasTbl();
            initializeEmbeddableKey();

            //saldos en cero se registran despues con una poliza de apertura 
            selected.setSaldoInicial(BigDecimal.ZERO);
            selected.setSaldoActual(BigDecimal.ZERO);
            //liga la cuenta al periodo activo, igual que la carga masiva 
            selected.setIdPeriodo(p.getPeriodoId());

            // Usas el periodoActivoInicio si ya lo traes calculado en @PostConstruct
            if (periodoActivoInicio != null) {
                selected.setInicioVigencia(periodoActivoInicio);
            } else if (p.getFechaInicioPeriodo() != null) {
                selected.setInicioVigencia(p.getFechaInicioPeriodo());
            }

            rc.addCallbackParam("periodoActivo", true);

        } catch (Exception e) {
            JsfUtil.addErrorMessage("Ocurrió un error al validar el periodo activo.");
            rc.addCallbackParam("periodoActivo", false);
        }
    }
    
    public int contarCaracteres(String cadena) {
        char caracter = '-';
        int posicion, contador = 0;
        int nivel = 0;
        //se busca la primera vez que aparece
        posicion = cadena.indexOf(caracter);
        while (posicion != -1) { //mientras se encuentre el caracter
            contador++;           //se cuenta
            //se sigue buscando a partir de la posición siguiente a la encontrada                                 
            posicion = cadena.indexOf(caracter, posicion + 1);
        }
        if (contador == 0)
        {nivel = 1;}
        if (contador == 1)
        {nivel = 2;}
        if (contador == 2)
        {nivel = 3;}
        if (contador == 3)
        {nivel = 4;}
        if (contador == 4)
        {nivel = 5;}
        return nivel;
    }
    
    public void create() {
        String error = validarNomenclatura(selected, true);
        if (error != null){
            JsfUtil.addErrorMessage(error);
            return;
        }
        if(validarCuenta().equals("si")){
            persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCatalogoCuentasTblCreated"));
            if (!JsfUtil.isValidationFailed()) {
                items = null;    // Invalidate list of items to trigger re-query.
            }
        } 
    }

    public void update() {
        String error = validarNomenclatura(selected, false);
        if (error != null){
            JsfUtil.addErrorMessage(error);
            return;
        }
        if (selected.getNumeroCuenta() == null || selected.getDescripcionCuenta() == null || selected.getAdicional2() == null 
                ||selected.getCodigoAgrupadorSatId() == null || selected.getTipo() == null || selected.getSubtipo() == null || selected.getNaturaleza() == null) {
            RequestContext.getCurrentInstance().execute("PF('CuentasDlgErrorDialogo').show();");
        }else{
            persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCatalogoCuentasTblUpdated"));
            RequestContext.getCurrentInstance().execute("PF('RnGcCatalogoCuentasTblEditDialog').hide();");
        }
    }

    public void destroy() {
        if (selected == null) {
            return;
        }
        long movimientos = ejbFacade.contarMovimientos(selected);
        if (movimientos > 0) {
            JsfUtil.addErrorMessage("No se puede eliminar la cuenta " + selected.getNumeroCuentaVisible()
                    + ": tiene " + movimientos + " movimiento(s) en pólizas.");
            return;
        }
        RnGcUsuariosTbl user = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<RnGcCatalogoCuentasTbl> todas = ejbFacade.obtenerListaCuentas(user);
        String prefijo = selected.getNumeroCuenta() + "-";
        if (todas != null) {
            for (RnGcCatalogoCuentasTbl c : todas) {
                if (c.getNumeroCuenta() != null && c.getNumeroCuenta().startsWith(prefijo)) {
                    JsfUtil.addErrorMessage("No se puede eliminar la cuenta " + selected.getNumeroCuentaVisible() + ": tiene subcuentas (por ejemplo " + c.getNumeroCuentaVisible() + "). Elimina primero las subcuentas.");
                    return;
                }
            }
        }
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcCatalogoCuentasTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcCatalogoCuentasTbl> getItems() {
       if (usuarioFirmado.esAdministrador()){
        items = getFacade().findAll();
       }else {
        items = getFacade().obtenerCreadoPorLista(usuarioFirmado.obtenerIdsAlcance());
       }
       return items;
    }

    private void persist(PersistAction persistAction, String successMessage) {
        cuentasUsuario = null; // se vuelve a leer la lista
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
    public RnGcCatalogoCuentasTbl getRnGcCatalogoCuentasTbl (java.lang.Integer id){
        return getFacade().find(id);
    }

    public List<RnGcCatalogoCuentasTbl> getItemsAvailableSelectMany() {
        if (usuarioFirmado.esAdministrador()) {
            return getFacade().findAll();
        }
        return getFacade().obtenerCreadoPorLista(usuarioFirmado.obtenerIdsAlcance());
    }

    public List<RnGcCatalogoCuentasTbl> getItemsAvailableSelectOne() {
        if (usuarioFirmado.esAdministrador()){
            return getFacade().findAll();
        }
        return getFacade().obtenerCreadoPorLista(usuarioFirmado.obtenerIdsAlcance());
    }
    
    public void moverRechazadasAValidas() {
        try {
            // aquí metes la lógica para mover de listaRechazadas a listaValidas
            // por ejemplo:
            // catalogoService.moverRechazadasAValidas(usuarioFirmado, periodoActual);

            JsfUtil.addSuccessMessage("Las cuentas rechazadas fueron movidas a válidas correctamente.");
        } catch (Exception e) {
            JsfUtil.addErrorMessage("Ocurrió un error al mover las cuentas rechazadas a válidas.");
            // log.error("error...", e);
        }
    }

    public void revalidarRechazadas() {
        try {
            // lógica para revalidar las rechazadas
            // catalogoService.revalidarRechazadas(usuarioFirmado, periodoActual);

            JsfUtil.addSuccessMessage("Las cuentas rechazadas fueron revalidadas correctamente.");
        } catch (Exception e) {
            JsfUtil.addErrorMessage("Ocurrió un error al revalidar las cuentas rechazadas.");
            // log.error("error...", e);
        }
    }

        // Normaliza mínimamente (quita espacios extremos)
     private static String safeTrim(String s) {
         return s == null ? "" : s.trim();
     }

     private static String canonicalCodeKey(String raw) {
         if (raw == null) return null;
         raw = raw.trim();
         String digits = raw.replaceAll("\\D", "");
         return digits.isEmpty() ? raw : digits;
     }


    @FacesConverter(forClass = RnGcCatalogoCuentasTbl.class)
    public static class RnGcCatalogoCuentasTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcCatalogoCuentasTblController controller = (RnGcCatalogoCuentasTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcCatalogoCuentasTblController");
            return controller.getRnGcCatalogoCuentasTbl(getKey(value));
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
            if (object instanceof RnGcCatalogoCuentasTbl) {
                RnGcCatalogoCuentasTbl o = (RnGcCatalogoCuentasTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcCatalogoCuentasTbl.class.getName()});
                return null;
            }
        }

    }

    public List<String> completarTexto(String consulta){
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<String> cuentasLista = new ArrayList<>();
        List<RnGcCatalogoCuentasTbl> cuentas = ejbFacade.obtenerCuentasCreadoPor(usuarioId.getId());
        for(RnGcCatalogoCuentasTbl cuenta : cuentas){
                       cuentasLista.add(cuenta.getNumeroCuentaVisible());
        }
        String buscado = RnGcCatalogoCuentasTbl.sinCeros(consulta);
        return cuentasLista.stream().filter(t -> t != null && t.startsWith(buscado)).collect(Collectors.toList());
    }

    //Campo Numero de cuenta de crear y editar el usuario ve 102-1 y se guarda 000102-0000001
    public String getCuentaCapturada() {
        return selected == null ? null : selected.getNumeroCuentaVisible();
    }

    public void setCuentaCapturada(String texto) {
        if (selected == null) {
            return;
        }
        String numero = normalizarNumeroCuenta(texto);
        selected.setNumeroCuenta(numero != null ? numero : texto);
    }

    // Al salir del campo Número de cuenta: completa ceros, calcula el nivel y avisa si ya existe
    public void mostrarNivel(){
        if (selected == null || selected.getNumeroCuenta() == null || selected.getNumeroCuenta().trim().isEmpty()) {
            return;
        }
        String numero = normalizarNumeroCuenta(selected.getNumeroCuenta());
        if (numero == null) {
            JsfUtil.addErrorMessage("Número de cuenta inválido. " + MENSAJE_FORMATO_CUENTA);
            selected.setAdicional2(null);
            return;
        }
        selected.setNumeroCuenta(numero);
        selected.setAdicional2(String.valueOf(calcularNivelCuenta(numero)));

        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<RnGcCatalogoCuentasTbl> cuenta = ejbFacade.obtenerListadeNumerosCuentas(numero, usuarioId);
        if (cuenta != null && !cuenta.isEmpty()) {
            JsfUtil.addErrorMessage("Número de cuenta existente: " + RnGcCatalogoCuentasTbl.sinCeros(numero));
        }
    }

    public void validarDescripcion(){
        if (selected.getDescripcionCuenta() != null) {
            System.out.println("La descripcion de Cuenta ingresado es: " + selected.getDescripcionCuenta());
            List<RnGcCatalogoCuentasTbl> cuenta = new ArrayList<>();
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            cuenta = ejbFacade.obtenerListadeCuentasDescripcion(selected.getDescripcionCuenta(), usuarioId);
            if(!cuenta.isEmpty()){
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "", "Descripción de cuenta existente"));
                System.out.println("Descripción de cuenta existente");
                selected.setDescripcionCuenta("");
            }
        }
    }

    // Casilla DIOT: si se quita, se borra el RFC
    public void addMessage() {
        if (selected == null) {
            return;
        }
        if ("true".equalsIgnoreCase(selected.getAdicional1())) {
            JsfUtil.addWarningMessage("Con DIOT marcado, el RFC es obligatorio.");
        } else {
            selected.setRfc("");
        }
    }

    // Campo RFC: lo pasa a mayúsculas y revisa el formato
    public void validarRFC() {
        if (selected == null || selected.getRfc() == null) {
            return;
        }
        String rfc = selected.getRfc().trim().toUpperCase();
        selected.setRfc(rfc);
        if (!rfc.isEmpty() && !esRfcValido(rfc)) {
            JsfUtil.addErrorMessage("El RFC " + rfc + " no tiene un formato válido.");
        }
    }
    
    public void ingresarTipos(){
        if (selected == null) {
            return;
        }
        if (selected.getCodigoAgrupadorSatId() == null
                || selected.getCodigoAgrupadorSatId().getCodigoAgrupador() == null) {
            selected.setTipo(null);
            selected.setSubtipo(null);
            selected.setNaturaleza(null);
            return;
        }
        String codigo = selected.getCodigoAgrupadorSatId().getCodigoAgrupador();
        System.out.print(codigo);
        int cod;
        String[] parts = codigo.split("\\.");
        /*char caracter = '.';
        int posicion, contador = 0;
        posicion = codigo.indexOf(caracter);
        while (posicion != -1) {
            contador++;                               
            posicion = codigo.indexOf(caracter, posicion + 1);
        }
        if (contador == 0)
            cod = Integer.parseInt(codigo);
        else{
            System.out.print(parts[0]);
            cod = Integer.parseInt(parts[0]);
        }*/
        cod = Integer.parseInt(parts[0]);
        System.out.print(cod);
        if(cod > 99 && cod < 200){
            selected.setTipo("1");
            selected.setNaturaleza("D");
            if(cod == 100 && parts.length > 1){
                if(Integer.parseInt(parts[1]) == 01)
                    selected.setSubtipo("1");
                if(Integer.parseInt(parts[1]) == 02)
                    selected.setSubtipo("2");
            }
            if(cod > 100 && cod < 151)
                selected.setSubtipo("1");
            if(cod > 150 && cod < 200)
                selected.setSubtipo("2");
        }
        if(cod > 199 && cod < 300){
            selected.setTipo("2");
            selected.setNaturaleza("A");
            if(cod == 200 && parts.length > 1){
                if(Integer.parseInt(parts[1]) == 01)
                    selected.setSubtipo("1");
                if(Integer.parseInt(parts[1]) == 02)
                    selected.setSubtipo("2");
            }
            if(cod > 200 && cod < 251)
                selected.setSubtipo("1");
            if(cod > 250 && cod < 300)
                selected.setSubtipo("2");
        }
        if(cod > 299 && cod < 400){
            selected.setTipo("3");
            selected.setSubtipo("3");
            selected.setNaturaleza("A");
        }
        if(cod > 399 && cod < 500){
            selected.setTipo("4");
            selected.setSubtipo("3");
            selected.setNaturaleza("A");
        }
        if(cod > 499 && cod < 600){
            selected.setTipo("5");
            selected.setSubtipo("3");
            selected.setNaturaleza("D");
        }
        if(cod > 599 && cod < 700){
            selected.setTipo("6");
            selected.setSubtipo("3");
            selected.setNaturaleza("D");
        }
        if(cod > 699 && cod < 800){
            selected.setTipo("7");
            selected.setSubtipo("3");
        }
        if(cod > 799 && cod < 900){
            selected.setTipo("8");
            selected.setSubtipo("3");
        }
    }
    
    public void validacionCancelar() {
        this.valid = false;
    }
    
    public RnGcCatalogoCuentasTbl preparaCrear(RnGcCatalogoCuentasTbl catalogo) {
        System.out.println("**** Entro a preparar para crear ***");
        selected = new RnGcCatalogoCuentasTbl();
        System.out.println("Catalogo de Cuenta Rfc" + catalogo.getRfc());
        selected.setRfc(catalogo.getRfc());
        initializeEmbeddableKey();
        // selected.setRfc(rfcReceptor);
        return selected;
    }

        // ---------------------- EXPORTAR CATÁLOGO EN PDF Y EXCEL (CTR17) ----------------------
    // Los dos usan el reporte /resources/Reports/catalogo_cuentas.jrxml con todas las cuentas
    // del usuario ordenadas por número de cuenta, así el PDF y el Excel muestran lo mismo.
    @EJB
    private mx.com.rocketnegocios.beans.RnGcImagenesTblFacade imagenesFacade;

    private StreamedContent downLoadFilePdf;
    private StreamedContent downLoadFileExcel;

    public StreamedContent getDownLoadFilePdf() {
        return downLoadFilePdf;
    }

    public StreamedContent getDownLoadFileExcel() {
        return downLoadFileExcel;
    }

    private static final String[] NOMBRES_TIPO = {"", "Activo", "Pasivo", "Capital", "Ingresos", "Costos", "Gastos", "Resultado integral de financiamiento", "Cuentas de orden"};
    private static final String[] NOMBRES_SUBTIPO = {"", "Corto plazo", "Largo plazo", "Resultados"};

    public void exportarPdf() {
        downLoadFilePdf = null;
        JasperPrint jp = llenarReporteCatalogo(false);
        if (jp == null) {
            return;
        }
        try {
            byte[] pdf = JasperExportManager.exportReportToPdf(jp);
            downLoadFilePdf = new DefaultStreamedContent(new ByteArrayInputStream(pdf), "application/pdf", nombreArchivoCatalogo("pdf"));
        } catch (Exception ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar el PDF del catálogo", ex);
            JsfUtil.addErrorMessage("No se pudo generar el PDF del catálogo.");
        }
    }

    public void exportarExcel() {
        downLoadFileExcel = null;
        JasperPrint jp = llenarReporteCatalogo(true);
        if (jp == null) {
            return;
        }
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            JRXlsxExporter exporter = new JRXlsxExporter();
            exporter.setExporterInput(new SimpleExporterInput(jp));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(salida));
            SimpleXlsxReportConfiguration config = new SimpleXlsxReportConfiguration();
            config.setOnePagePerSheet(false);            // todo en una sola hoja
            config.setDetectCellType(true);              // nivel y saldo como números reales
            config.setRemoveEmptySpaceBetweenRows(true);
            config.setRemoveEmptySpaceBetweenColumns(true);
            config.setWhitePageBackground(false);
            config.setCollapseRowSpan(true);
            config.setSheetNames(new String[]{"Catálogo de cuentas"});
            exporter.setConfiguration(config);
            exporter.exportReport();
            downLoadFileExcel = new DefaultStreamedContent(new ByteArrayInputStream(salida.toByteArray()),
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", nombreArchivoCatalogo("xlsx"));
        } catch (Exception ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar el Excel del catálogo", ex);
            JsfUtil.addErrorMessage("No se pudo generar el Excel del catálogo.");
        }
    }

    /** Arma y llena el reporte. Para Excel va en una sola página (sin cortes ni pie de página). Si algo falta, avisa y devuelve null. */
    private JasperPrint llenarReporteCatalogo(boolean paraExcel) {
        List<RnGcCatalogoCuentasTbl> cuentas = obtenerCuentasPorUsuario(); // también llena usuarioId
        if (usuarioId == null) {
            JsfUtil.addErrorMessage("No se pudo identificar al usuario. Vuelve a iniciar sesión.");
            return null;
        }
        if (cuentas == null || cuentas.isEmpty()) {
            JsfUtil.addErrorMessage("No hay cuentas para exportar.");
            return null;
        }
        List<RnGcCatalogoCuentasTbl> lista = ordenarPorCuenta(cuentas);

        Map<Integer, String> monedas = new HashMap<>();
        for (RnGcMonedasTbl m : monedaFacade.findAll()) {
            monedas.put(m.getId(), m.getCMoneda());
        }

        List<Map<String, ?>> filas = new ArrayList<>();
        for (RnGcCatalogoCuentasTbl c : lista) {
            Map<String, Object> f = new HashMap<>();
            f.put("cuenta", c.getNumeroCuentaVisible());
            f.put("nivel", calcularNivelCuenta(c.getNumeroCuenta()));
            f.put("descripcion", c.getDescripcionCuenta());
            f.put("codigoAgrupador", c.getCodigoAgrupadorSatId() == null ? null : c.getCodigoAgrupadorSatId().getCodigoAgrupador());
            f.put("naturaleza", "D".equals(c.getNaturaleza()) ? "Deudora" : "A".equals(c.getNaturaleza()) ? "Acreedora" : c.getNaturaleza());
            f.put("tipo", nombreDeCatalogo(NOMBRES_TIPO, c.getTipo()));
            f.put("subtipo", nombreDeCatalogo(NOMBRES_SUBTIPO, c.getSubtipo()));
            f.put("moneda", c.getMoneda() == null ? null : monedas.get(c.getMoneda()));
            f.put("diot", "true".equalsIgnoreCase(c.getAdicional1()) ? "Sí" : "No");
            f.put("rfc", c.getRfc());
            f.put("saldoInicial", c.getSaldoInicial());
            filas.add(f);
        }

        String rfc = rfcUsuarioCatalogo();
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("P_EMPRESA", usuarioId.getNombreCompleto());
        parametros.put("P_RFC", rfc);
        parametros.put("P_FECHA_HORA", new Date());
        parametros.put("P_LOGO", logoDelUsuario(rfc));
        parametros.put("P_EXCEL", paraExcel);
        if (paraExcel) {
            parametros.put(net.sf.jasperreports.engine.JRParameter.IS_IGNORE_PAGINATION, Boolean.TRUE);
        }

        try (InputStream jrxml = FacesContext.getCurrentInstance().getExternalContext()
                .getResourceAsStream("/resources/Reports/catalogo_cuentas.jrxml")) {
            if (jrxml == null) {
                JsfUtil.addErrorMessage("No se encontró el reporte catalogo_cuentas.jrxml.");
                return null;
            }
            net.sf.jasperreports.engine.JasperReport reporte = net.sf.jasperreports.engine.JasperCompileManager.compileReport(jrxml);
            return JasperFillManager.fillReport(reporte, parametros,
                    new net.sf.jasperreports.engine.data.JRMapCollectionDataSource(filas));
        } catch (Exception ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al llenar el reporte del catálogo", ex);
            JsfUtil.addErrorMessage("No se pudo generar el reporte del catálogo.");
            return null;
        }
    }

    private String rfcUsuarioCatalogo() {
        return (usuarioId == null || usuarioId.getRfc() == null) ? "" : usuarioId.getRfc().trim().toUpperCase();
    }

    /** CatalogoCuentas_RFC_20261208_1430.pdf / .xlsx */
    private String nombreArchivoCatalogo(String extension) {
        return "CatalogoCuentas_" + rfcUsuarioCatalogo() + "_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmm").format(new Date()) + "." + extension;
    }

    /** Convierte el código guardado ("1", "2"...) en su nombre; si no lo reconoce, deja el valor tal cual. */
    private String nombreDeCatalogo(String[] nombres, String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return null;
        }
        try {
            int i = Integer.parseInt(codigo.trim());
            if (i > 0 && i < nombres.length) {
                return nombres[i];
            }
        } catch (NumberFormatException e) {
            // no es número: se muestra como viene
        }
        return codigo;
    }

    /** Logo del RFC del usuario; si no tiene, el del ADMINISTRADOR; si tampoco existe, el PDF sale sin logo. */
    private InputStream logoDelUsuario(String rfc) {
        try {
            mx.com.rocketnegocios.entities.RnGcImagenesTbl img = rfc.isEmpty() ? null : imagenesFacade.obtenerImagenPorRFC(rfc);
            if (img == null || img.getFoto() == null) {
                img = imagenesFacade.obtenerImagenPorRFC("ADMINISTRADOR");
            }
            return (img == null || img.getFoto() == null) ? null : new ByteArrayInputStream(img.getFoto());
        } catch (Exception e) {
            return null;
        }
    }
    
    
    public StreamedContent getDownLoadFile() throws IOException {
        return downLoadFile;
    }
    public StreamedContent getDownLoadFileP() throws IOException {
        return downLoadFileP;
    }
    public StreamedContent getDownLoadFile1()  {
        return downLoadFile1;
    }
    /*public StreamedContent getDownLoadFile2() throws IOException {
        balanzaComprobacionXML();
        return downLoadFile2;
    }
    public StreamedContent getDownLoadFile3() throws IOException {
        //polizasXML();
        return downLoadFile3;
    }*/
    
    // 2026 :p Hola si estas aqui, Soy un antepasado jsjsjsjs 
    public void catalogoCuentasXML() throws IOException {
        downLoadFile1 = null;
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcPeriodosTbl p = (usuarioId != null) ? periodosFacade.findActivo(usuarioId) : null;
        if (p == null) {
            JsfUtil.addErrorMessage("Se debe activar un periodo para generar el XML del catálogo.");
            return;
        }
        String rfcEmisor = usuarioId.getRfc() == null ? "" : usuarioId.getRfc().trim().toUpperCase();
        if (!esRfcValido(rfcEmisor)) {
            JsfUtil.addErrorMessage("El RFC del usuario (" + rfcEmisor + ") no es válido. " + "Corrige el RFC del contribuyente antes de generar el XML para el SAT.");
            return;
        }
        String anio = String.valueOf(p.getAnio());
        String mes = String.format("%02d", Integer.parseInt(p.getMes().trim()));

        List<RnGcCatalogoCuentasTbl> lista = obtenerCuentasPorUsuario();
        if (lista == null || lista.isEmpty()) {
            JsfUtil.addErrorMessage("No hay cuentas para generar el XML.");
            return;
        }
        lista.sort(Comparator.comparing(RnGcCatalogoCuentasTbl::getNumeroCuenta, Comparator.nullsLast(String::compareTo)));

        // El SAT exige código agrupador, descripción y naturaleza en cada cuenta
        List<String> incompletas = new ArrayList<>();
        for (RnGcCatalogoCuentasTbl c : lista) {
            if (c.getNumeroCuenta() == null || c.getCodigoAgrupadorSatId() == null || c.getCodigoAgrupadorSatId().getCodigoAgrupador() == null || c.getDescripcionCuenta() == null || c.getNaturaleza() == null) {
                incompletas.add(String.valueOf(c.getNumeroCuentaVisible()));
            }
        }
        if (!incompletas.isEmpty()) {
            JsfUtil.addErrorMessage("Completa código agrupador, descripción y naturaleza de: "
                    + String.join(", ", incompletas));
            return;
        }
        try {
            String ns = "http://www.sat.gob.mx/esquemas/ContabilidadE/1_3/CatalogoCuentas";
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element raiz = doc.createElementNS(ns, "catalogocuentas:Catalogo");
            raiz.setAttributeNS("http://www.w3.org/2000/xmlns/", "xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
            raiz.setAttributeNS("http://www.w3.org/2001/XMLSchema-instance", "xsi:schemaLocation", ns + " " + ns + "/CatalogoCuentas_1_3.xsd");
            raiz.setAttribute("Version", "1.3");
            raiz.setAttribute("RFC", rfcEmisor);
            raiz.setAttribute("Mes", mes);
            raiz.setAttribute("Anio", anio);
            doc.appendChild(raiz);

            for (RnGcCatalogoCuentasTbl c : lista) {
                String numero = c.getNumeroCuenta().trim();
                Element cta = doc.createElementNS(ns, "catalogocuentas:Ctas");
                cta.setAttribute("CodAgrup", c.getCodigoAgrupadorSatId().getCodigoAgrupador().trim());
                cta.setAttribute("NumCta", numero);
                cta.setAttribute("Desc", c.getDescripcionCuenta().trim());
                String padre = obtenerCuentaPadre(numero);
                if (padre != null) {
                    cta.setAttribute("SubCtaDe", padre);
                }
                cta.setAttribute("Nivel", String.valueOf(calcularNivelCuenta(numero)));
                cta.setAttribute("Natur", c.getNaturaleza().trim());
                raiz.appendChild(cta);
            }
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            transformer.transform(new DOMSource(doc), new StreamResult(salida));
            downLoadFile1 = new DefaultStreamedContent(new ByteArrayInputStream(salida.toByteArray()), "application/xml", rfcEmisor + anio + mes + "CT.xml");
        } catch (ParserConfigurationException | TransformerException ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar XML del catálogo", ex);
            JsfUtil.addErrorMessage("No se pudo generar el XML del catálogo.");
        }
    }

    // balanza de comprabación en XML del periodo activo 
    // N = normal; C = complementaria, que pide la fecha en que se modifico la contabilidad 
    private String tipoEnvioBalanza = "N";
    private Date fechaModBalanza;

    public String getTipoEnvioBalanza(){
        return tipoEnvioBalanza;
    }

    public void setTipoEnvioBalanza(String tipoEnvioBalanza){
        this.tipoEnvioBalanza = tipoEnvioBalanza;
    }
    public Date getFechaModBalanza(){
        return fechaModBalanza; 
    }
    public void setFechaModBalanza(Date fechaModBalanza){
        this.fechaModBalanza = fechaModBalanza;
    }
    public StreamedContent getDownLoadFile2(){
        return downLoadFile2;
    }

    public void balanzaComprobacionXML(){
        downLoadFile2 = null;
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcPeriodosTbl p = (usuarioId != null) ? periodosFacade.findActivo(usuarioId) : null;
        if (p == null){
            JsfUtil.addErrorMessage("Se debe activar un periodo para generar la balanza");
            return;
        }
        String rfcEmisor = usuarioId.getRfc() == null ? "" : usuarioId.getRfc().trim().toUpperCase();
        if (!esRfcValido(rfcEmisor)){
            JsfUtil.addErrorMessage("El RFC del usuario (" + rfcEmisor + ") no es válido." + "Corrige el RFC del contribuyente antes de generar el XML para el SAT.");
            return;
        }
        boolean complementaria = "C".equals(tipoEnvioBalanza);
        if (complementaria && fechaModBalanza == null){
            JsfUtil.addErrorMessage("La balanza complementaria necesita la fecha de la última modificación");
            return;
        }
        int mesNumero = Integer.parseInt(p.getMes().trim());
        String anio = String.valueOf(p.getAnio());
        String mes = String.format("%02d", mesNumero);

        List<Object[]> filas = ejbFacade.balanzaComprobacion(p.getAnio(), mesNumero, usuarioId.getId());
        if (filas.isEmpty()){
            JsfUtil.addErrorMessage("No hay saldos ni movimientos para generar la balanza de " + mes + "/" + anio + ".");
            return; 
        }
        try {
            String ns = "http://www.sat.gob.mx/esquemas/ContabilidadE/1_3/BalanzaComprobacion";
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element raiz = doc.createElementNS(ns, "BCE:Balanza");
            raiz.setAttributeNS("http://www.w3.org/2000/xmlns/", "xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance");
            raiz.setAttributeNS("http://www.w3.org/2001/XMLSchema-instance", "xsi:schemaLocation", ns + " " + ns + "/BalanzaComprobacion_1_3.xsd");
            raiz.setAttribute("Version", "1.3");
            raiz.setAttribute("RFC", rfcEmisor); 
            raiz.setAttribute("Mes", mes);
            raiz.setAttribute("Anio", anio);
            raiz.setAttribute("TipoEnvio", complementaria ? "C" : "N");
            if (complementaria){
                raiz.setAttribute("FechaModBal", new SimpleDateFormat("yyyy-MM-dd").format(fechaModBalanza));
            }
            doc.appendChild(raiz);

            for (Object[] f : filas){
                Element cta= doc.createElementNS(ns, "BCE:Ctas");
                cta.setAttribute("NumCta", (String) f[0]);
                cta.setAttribute("SaldoIni", ((BigDecimal) f[1]).toPlainString());
                cta.setAttribute("Debe", ((BigDecimal) f[2]).toPlainString());
                cta.setAttribute("Haber", ((BigDecimal) f[3]).toPlainString());
                cta.setAttribute("SaldoFin", ((BigDecimal) f[4]).toPlainString());
                raiz.appendChild(cta);
            }

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            transformer.transform(new DOMSource(doc), new StreamResult(salida));
            downLoadFile2 = new DefaultStreamedContent(new ByteArrayInputStream(salida.toByteArray()), "application/xml",
                    rfcEmisor + anio + mes + (complementaria ? "BC" : "BN") + ".xml");
        } catch (ParserConfigurationException | TransformerException ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar XML de la balanza", ex);
            JsfUtil.addErrorMessage("No se pudo generar el XML de la balanza.");
        }
    }
    
    //public void balanzaComprobacionXML() throws IOException
    /*{
        List<RnGcCatalogoCuentasTbl> lista = null;
        lista = obtenerCuentasPorUsuario();
        List<RnGcPolizaLineasTbl> lista1 = null;
        lista1 = getItemsPolizaLineas();
        String rfcs, anios, mess;
        
        try
        {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            
            Document doc = docBuilder.newDocument();
            doc.setXmlVersion("1.0");
            
            Element raiz = doc.createElement("BCE:Balanza");
            Attr xmlxsi = doc.createAttribute("xmlns:xsi");
            xmlxsi.setValue("http://www.w3.org/2001/XMLSchema-instance");
            Attr xmlcuentas = doc.createAttribute("xmlns:BCE");
            xmlcuentas.setValue("http://www.sat.gob.mx/esquemas/ContabilidadE/1_3/BalanzaComprobacion");
            Attr xsischema = doc.createAttribute("xsi:schemaLocation");
            xsischema.setValue("http://www.sat.gob.mx/esquemas/ContabilidadE/1_3/BalanzaComprobacion http://www.sat.gob.mx/esquemas/ContabilidadE/1_3/BalanzaComprobacion/BalanzaComprobacion_1_3.xsd");
            Attr rfc = doc.createAttribute("RFC");
            rfc.setValue(String.valueOf(usuarioId.getRfc()));
            Attr version = doc.createAttribute("Version");
            version.setValue("1.3");
            Attr anio = doc.createAttribute("Anio");
            anio.setValue("2020");//Se toma desde la pantalla, es el periodo
            Attr mes = doc.createAttribute("Mes");
            mes.setValue("10");//Se toma desde la pantalla, es el periodo
            Attr tipoEnvio = doc.createAttribute("TipoEnvio");//lo elige el usuario desde la pantalla
            tipoEnvio.setValue("N");//puede ser N(normal) o C(complementaria)
            raiz.setAttributeNode(anio);
            raiz.setAttributeNode(mes);
            raiz.setAttributeNode(rfc);
            raiz.setAttributeNode(version);
            raiz.setAttributeNode(tipoEnvio);
            raiz.setAttributeNode(xsischema);
            raiz.setAttributeNode(xmlcuentas);
            raiz.setAttributeNode(xmlxsi);
            
            for (int i = 0; i < lista.size(); i++)
            {               
                Element cuenta = doc.createElement("BCE:Ctas");
                raiz.appendChild(cuenta);
                
                cuenta.setAttribute("NumCta", String.valueOf(lista1.get(i).getCatalogoCuentasId().getNumeroCuenta()));
                cuenta.setAttribute("SaldoIni", "0");
                cuenta.setAttribute("Debe", String.valueOf(lista1.get(i).getCargo()));
                cuenta.setAttribute("Haber", String.valueOf(lista1.get(i).getAbono()));
                cuenta.setAttribute("SaldoFin", ""+(0+lista1.get(i).getCargo()-lista1.get(i).getAbono()));
            }
            
            doc.appendChild(raiz);

            StringWriter writer = new StringWriter();
            Source source = new DOMSource(doc);
            Result result = new StreamResult(writer);
            
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.transform(source, result);
            
            xml = writer.getBuffer().toString().getBytes();
            InputStream streamPlantilla = new ByteArrayInputStream(xml);
            
            rfcs = String.valueOf(usuarioId.getRfc());
            anios = "2020";
            mess = "10";
            downLoadFile = new DefaultStreamedContent(streamPlantilla, "document/xml", rfcs+anios+mess+"BN.xml");
            
            System.out.println("Fichero creado correctamente");
        }
        catch(ParserConfigurationException | TransformerException ex)
        {
            System.out.print(ex.getMessage());
        }
    }*/
    // ----------------------PLANTILLA PARA LA CARGA MASIVA CTR17 ------------------------------
    // Se genera al momento con los códigos SAT y monedas de la base
    // así siempre coincide con lo que valida la carga
    private static final String[] COLUMNAS_PLANTILLA = {
        "Cuenta", "Nivel", "Descripción", "Código agrupador", "Naturaleza", "Tipo", "Subtipo",
        "Moneda", "DIOT", "RFC", "Saldo inicial"
    };
    // Posición de cada columna en la hoja Cuentas
    private static final int COL_CUENTA = 0, COL_NIVEL = 1, COL_DESCRIPCION = 2, COL_AGRUPADOR = 3,
            COL_NATURALEZA = 4, COL_TIPO = 5, COL_SUBTIPO = 6, COL_MONEDA = 7, COL_DIOT = 8,
            COL_RFC = 9, COL_SALDO = 10;
    private static final int FILAS_PLANTILLA = 3000;

    private static boolean esObligatoria(int columna) {
        return columna == COL_CUENTA || columna == COL_DESCRIPCION || columna == COL_AGRUPADOR;
    }

    public void decargarPlantilla1() {
        downLoadFileP = null;
        try (XSSFWorkbook libro = new XSSFWorkbook()) {
            DataFormat formato = libro.createDataFormat();

            Font negritas = libro.createFont();
            negritas.setBold(true);

            CellStyle estiloObligatorio = libro.createCellStyle();
            estiloObligatorio.setFont(negritas);
            estiloObligatorio.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            estiloObligatorio.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle estiloOpcional = libro.createCellStyle();
            estiloOpcional.setFont(negritas);
            estiloOpcional.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            estiloOpcional.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Título azul = lo calcula el sistema (no se llena)
            CellStyle estiloCalculadoTitulo = libro.createCellStyle();
            estiloCalculadoTitulo.setFont(negritas);
            estiloCalculadoTitulo.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            estiloCalculadoTitulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle estiloCalculado = libro.createCellStyle();
            estiloCalculado.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            estiloCalculado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            estiloCalculado.setAlignment(HorizontalAlignment.CENTER);

            CellStyle estiloTexto = libro.createCellStyle();
            estiloTexto.setDataFormat(formato.getFormat("@"));

            CellStyle estiloImporte = libro.createCellStyle();
            estiloImporte.setDataFormat(formato.getFormat("#,##0.00"));

            // ---- Hoja Cuentas (la que se llena) ----
            XSSFSheet hoja = libro.createSheet("Cuentas");
            Row encabezado = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS_PLANTILLA.length; i++) {
                Cell celda = encabezado.createCell(i);
                celda.setCellValue(COLUMNAS_PLANTILLA[i]);
                celda.setCellStyle(i == COL_NIVEL ? estiloCalculadoTitulo
                        : esObligatoria(i) ? estiloObligatorio : estiloOpcional);
                hoja.setDefaultColumnStyle(i, i == COL_SALDO ? estiloImporte : estiloTexto);
                int ancho = (i == COL_CUENTA || i == COL_DESCRIPCION) ? 45 : (i == COL_NIVEL ? 8 : 18);
                hoja.setColumnWidth(i, ancho * 256);
            }
            for (int fila = 1; fila <= FILAS_PLANTILLA; fila++) {
                Row row = hoja.createRow(fila);
                for (int columna = 0; columna < COLUMNAS_PLANTILLA.length; columna++) {
                    Cell c = row.createCell(columna);
                    if (columna == COL_NIVEL) {
                        // Nivel = número de bloques de la cuenta (102 = 1, 102-1 = 2, 102-1-1 = 3)
                        int n = fila + 1;
                        c.setCellFormula("IF(TRIM(A" + n + ")=\"\",\"\",LEN(TRIM(A" + n + "))-LEN(SUBSTITUTE(TRIM(A" + n + "),\"-\",\"\"))+1)");
                        c.setCellStyle(estiloCalculado);
                    } else {
                        c.setCellStyle(columna == COL_SALDO ? estiloImporte : estiloTexto);
                    }
                }
            }
            libro.setForceFormulaRecalculation(true);
            hoja.createFreezePane(0, 1);

            // ---- Hoja CodigosSAT ----
            List<RnGcCodigoAgrupadorSatTbl> codigos = new ArrayList<>(ejbCodigoAgrupadorSat.findAll());
            codigos.removeIf(c -> c.getCodigoAgrupador() == null);
            codigos.sort(Comparator.comparing(c -> c.getCodigoAgrupador().trim()));
            XSSFSheet hojaSat = libro.createSheet("CodigosSAT");
            Row encSat = hojaSat.createRow(0);
            encSat.createCell(0).setCellValue("Código agrupador");
            encSat.createCell(1).setCellValue("Nombre");
            encSat.createCell(2).setCellValue("Nivel");
            for (int i = 0; i < codigos.size(); i++) {
                RnGcCodigoAgrupadorSatTbl c = codigos.get(i);
                Row fila = hojaSat.createRow(i + 1);
                fila.createCell(0).setCellValue(c.getCodigoAgrupador().trim());
                fila.createCell(1).setCellValue(c.getNombreCuenta() == null ? "" : c.getNombreCuenta());
                fila.createCell(2).setCellValue(c.getNivel() == null ? "" : c.getNivel());
            }
            hojaSat.setColumnWidth(0, 18 * 256);
            hojaSat.setColumnWidth(1, 70 * 256);

            // ---- Hoja Monedas ----
            List<RnGcMonedasTbl> monedas = new ArrayList<>(ejbMonedas.findAll());
            monedas.removeIf(m -> m.getCMoneda() == null);
            monedas.sort(Comparator.comparing(m -> "MXN".equalsIgnoreCase(m.getCMoneda().trim()) ? "" : m.getCMoneda().trim()));
            XSSFSheet hojaMon = libro.createSheet("Monedas");
            Row encMon = hojaMon.createRow(0);
            encMon.createCell(0).setCellValue("Clave");
            encMon.createCell(1).setCellValue("Descripción");
            for (int i = 0; i < monedas.size(); i++) {
                Row fila = hojaMon.createRow(i + 1);
                fila.createCell(0).setCellValue(monedas.get(i).getCMoneda().trim());
                fila.createCell(1).setCellValue(monedas.get(i).getDescripcion() == null ? "" : monedas.get(i).getDescripcion());
            }
            hojaMon.setColumnWidth(1, 40 * 256);

            // ---- Ayudas (mensaje con ejemplo al pararse en la celda) y listas desplegables ----
            DataValidationHelper ayuda = hoja.getDataValidationHelper();
            agregarAyuda(hoja, ayuda, COL_CUENTA,
                    ayuda.createTextLengthConstraint(DataValidationConstraint.OperatorType.BETWEEN, "1", "45"),
                    "Cuenta (obligatoria)",
                    "Solo números y guiones. Ej.: 102 (nivel 1), 102-1 (nivel 2), 102-1-1 (nivel 3). "
                    + "No hace falta escribir ceros a la izquierda.");
            agregarAyuda(hoja, ayuda, COL_NIVEL,
                    ayuda.createIntegerConstraint(DataValidationConstraint.OperatorType.BETWEEN, "1", "5"),
                    "Nivel (se calcula solo)",
                    "No lo escribas: sale de los guiones de la cuenta. 102 = 1, 102-1 = 2, 102-1-1 = 3. Máximo 5 niveles.");
            agregarAyuda(hoja, ayuda, COL_DESCRIPCION,
                    ayuda.createTextLengthConstraint(DataValidationConstraint.OperatorType.BETWEEN, "1", "255"),
                    "Descripción (obligatoria)",
                    "Nombre de la cuenta. Ej.: Bancos (102), Bancos nacionales (102-1), Banco BBVA cuenta 1234 (102-1-1). Máximo 255 caracteres.");
            agregarLista(hoja, ayuda, COL_AGRUPADOR, ayuda.createFormulaListConstraint("CodigosSAT!$A$2:$A$" + (codigos.size() + 1)),
                    "Código agrupador", "Elige un código de la hoja CodigosSAT. Debe ser de la misma familia que la cuenta. Ej.: cuenta 102-1 usa 102.01.");
            agregarLista(hoja, ayuda, COL_NATURALEZA, ayuda.createExplicitListConstraint(new String[]{"D", "A"}),
                    "Naturaleza", "D = Deudora, A = Acreedora. Vacío = se calcula del código agrupador.");
            agregarLista(hoja, ayuda, COL_TIPO, ayuda.createExplicitListConstraint(new String[]{"1", "2", "3", "4", "5", "6", "7", "8"}),
                    "Tipo", "Del 1 al 8 (ver hoja Instrucciones). Vacío = se calcula del código agrupador.");
            agregarLista(hoja, ayuda, COL_SUBTIPO, ayuda.createExplicitListConstraint(new String[]{"1", "2", "3"}),
                    "Subtipo", "1 corto plazo, 2 largo plazo, 3 resultados. Vacío = se calcula.");
            agregarLista(hoja, ayuda, COL_MONEDA, ayuda.createFormulaListConstraint("Monedas!$A$2:$A$" + (monedas.size() + 1)),
                    "Moneda", "Clave de la hoja Monedas. Vacío = MXN.");
            agregarLista(hoja, ayuda, COL_DIOT, ayuda.createExplicitListConstraint(new String[]{"SI", "NO"}),
                    "DIOT", "SI si la cuenta va en la DIOT (entonces el RFC es obligatorio).");
            agregarAyuda(hoja, ayuda, COL_RFC,
                    ayuda.createTextLengthConstraint(DataValidationConstraint.OperatorType.BETWEEN, "12", "13"),
                    "RFC",
                    "Obligatorio solo si DIOT = SI. 12 caracteres (persona moral) o 13 (persona física). Ej.: EKU9003173C9.");
            agregarAyuda(hoja, ayuda, COL_SALDO,
                    ayuda.createDecimalConstraint(DataValidationConstraint.OperatorType.BETWEEN, "-999999999999", "999999999999"),
                    "Saldo inicial (opcional)",
                    "Solo números. Ej.: 15000.50. En una cuenta padre déjalo vacío: se suma de sus subcuentas.");

            // ---- Hoja Instrucciones ----
            XSSFSheet hojaInst = libro.createSheet("Instrucciones");
            String[] instrucciones = {
                "INSTRUCCIONES PARA LA CARGA MASIVA DEL CATÁLOGO DE CUENTAS",
                "",
                "1. Llena la hoja \"Cuentas\" a partir de la fila 2. No cambies ni muevas los títulos de la fila 1.",
                "2. Títulos en amarillo = obligatorios. Títulos en gris = opcionales. Título en azul = lo calcula el sistema.",
                "   Al pararte en una celda aparece un mensaje con un ejemplo de cómo llenarla.",
                "3. Cuenta: solo números, hasta 5 niveles separados por guion, de hasta 6-7-7-7-7 dígitos. Ej.: 102-2-1.",
                "   No hace falta escribir ceros a la izquierda. Los de la derecha sí cuentan: 102-1 y 102-10 son distintas.",
                "4. Nivel: no lo escribas. Se calcula con los guiones de la cuenta: 102 = 1, 102-1 = 2, 102-1-1 = 3.",
                "5. Descripción: el nombre de la cuenta. Ej.: Bancos, Bancos nacionales, Banco BBVA cuenta 1234.",
                "6. El primer bloque es la familia del código agrupador. Ej.: 102 usa 102 o 102.xx; 105 usa 105 o 105.xx.",
                "7. Cada subcuenta necesita a su cuenta padre (102-1 necesita 102), ya sea en el archivo o ya registrada en el sistema.",
                "8. Código agrupador: elige de la lista (hoja CodigosSAT).",
                "9. Naturaleza: D (deudora) o A (acreedora). Si la dejas vacía se calcula del código agrupador. En 700 y 800 es obligatoria.",
                "10. Tipo: 1 Activo, 2 Pasivo, 3 Capital, 4 Ingresos, 5 Costos, 6 Gastos, 7 Resultado integral de financiamiento, 8 Cuentas de orden. Opcional.",
                "11. Subtipo: 1 Corto plazo, 2 Largo plazo, 3 Resultados. Opcional.",
                "12. Moneda: clave de la hoja Monedas. Si la dejas vacía se usa MXN.",
                "13. DIOT: SI o NO. Si pones SI, el RFC es obligatorio y no se puede repetir en otra cuenta DIOT.",
                "14. RFC: 12 caracteres (persona moral) o 13 (persona física).",
                "15. Saldo inicial: opcional. Si una cuenta padre va vacía o en 0, se suma de sus subcuentas. Si trae saldo, debe ser igual a esa suma.",
                "16. Al subir el archivo primero se revisa todo. No se guarda nada hasta que confirmes, y las filas con error no se guardan.",
                "",
                "EJEMPLO"
            };
            for (int i = 0; i < instrucciones.length; i++) {
                hojaInst.createRow(i).createCell(0).setCellValue(instrucciones[i]);
            }
            String[][] ejemplo = {
            COLUMNAS_PLANTILLA,
                {"102", "1", "Bancos", "102", "D", "", "", "MXN", "NO", "", ""},
                {"102-1", "2", "Bancos nacionales", "102.01", "D", "", "", "MXN", "NO", "", ""},
                {"102-1-1", "3", "Banco cuenta 1234", "102.01", "D", "", "", "MXN", "NO", "", "15000.00"},
                {"201", "1", "Proveedores", "201", "A", "", "", "MXN", "NO", "", ""},
                {"201-1", "2", "Proveedores nacionales", "201.01", "A", "", "", "MXN", "NO", "", ""},
                {"201-1-1", "3", "Proveedor Ejemplo SA de CV", "201.01", "A", "", "", "MXN", "SI", "EKU9003173C9", "0"}
            };
            int base = instrucciones.length;
            for (int i = 0; i < ejemplo.length; i++) {
                Row fila = hojaInst.createRow(base + i);
                for (int j = 0; j < ejemplo[i].length; j++) {
                    Cell celda = fila.createCell(j);
                    celda.setCellValue(ejemplo[i][j]);
                    if (i == 0) {
                        celda.setCellStyle(j == COL_NIVEL ? estiloCalculadoTitulo
                                : esObligatoria(j) ? estiloObligatorio : estiloOpcional);
                    }
                }
            }
            hojaInst.setColumnWidth(0, 24 * 256);
            hojaInst.setColumnWidth(2, 30 * 256);

            libro.setActiveSheet(0);
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            libro.write(salida);
            downLoadFileP = new DefaultStreamedContent(new ByteArrayInputStream(salida.toByteArray()),
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "Plantilla_Catalogo_Cuentas.xlsx");
        } catch (IOException | RuntimeException ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al generar la plantilla", ex);
            JsfUtil.addErrorMessage("No se pudo generar la plantilla.");
        }
    }

    private void agregarLista(XSSFSheet hoja, DataValidationHelper ayuda, int columna,
                              DataValidationConstraint lista, String titulo, String mensaje) {
        DataValidation validacion = ayuda.createValidation(lista,
                new CellRangeAddressList(1, FILAS_PLANTILLA, columna, columna));
        validacion.setSuppressDropDownArrow(true); // en .xlsx esto MUESTRA la flecha
        validacion.setShowErrorBox(true);
        validacion.createErrorBox(titulo, "Valor no válido. " + mensaje);
        validacion.setShowPromptBox(true);
        validacion.createPromptBox(titulo, mensaje);
        hoja.addValidationData(validacion);
    }

    // Igual que agregarLista pero sin flecha: muestra el mensaje con ejemplo y revisa el dato
    private void agregarAyuda(XSSFSheet hoja, DataValidationHelper ayuda, int columna,
                              DataValidationConstraint regla, String titulo, String mensaje) {
        DataValidation validacion = ayuda.createValidation(regla,
                new CellRangeAddressList(1, FILAS_PLANTILLA, columna, columna));
        validacion.setEmptyCellAllowed(true);
        validacion.setShowErrorBox(true);
        validacion.createErrorBox(titulo, "Valor no válido. " + mensaje);
        validacion.setShowPromptBox(true);
        validacion.createPromptBox(titulo, mensaje);
        hoja.addValidationData(validacion);
    }



    public void leerxls(FileUploadEvent event) {
        prevalidas = new ArrayList<>();
        rechazadas = new ArrayList<>();
        filasRechazadas = new ArrayList<>();
        selectedPrevalidas = new ArrayList<>();
        totalLeidas = 0;
        totPrevalidas = 0;
        totRechazadas = 0;

        RnGcUsuariosTbl user = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcPeriodosTbl p = (user != null) ? periodosFacade.findActivo(user) : null;
        if (p == null) {
            JsfUtil.addErrorMessage("Se debe activar un periodo.");
            return;
        }

        try (InputStream in = event.getFile().getInputstream();
             XSSFWorkbook libro = new XSSFWorkbook(in)) {

            DataFormatter fmt = new DataFormatter();
            Sheet hoja = libro.getSheet("Cuentas");
            if (hoja == null) {
                hoja = libro.getSheetAt(0);
            }

            // 1) Encabezado y columnas
            int[] filaEncabezado = {-1};
            List<String> repetidas = new ArrayList<>();
            Map<String, Integer> col = localizarColumnas(hoja, fmt, filaEncabezado, repetidas);
            if (col == null) {
                JsfUtil.addErrorMessage("No se encontró la fila de títulos (Cuenta, Descripción...). "
                        + "Descarga la plantilla y llena la hoja Cuentas.");
                return;
            }
            if (!repetidas.isEmpty()) {
                JsfUtil.addErrorMessage("Hay columnas repetidas: " + String.join(", ", repetidas));
                return;
            }
            if (!col.containsKey("agrupador")) {
                JsfUtil.addErrorMessage("Falta la columna Código agrupador.");
                return;
            }

            cargarAgrupadoresValidos();
            cargarMonedasValidas();
            if (idMonedaPorCodigo == null || idMonedaPorCodigo.isEmpty()) {
                JsfUtil.addErrorMessage("No se pudieron cargar las monedas del catálogo.");
                return;
            }

            // 2) Lo que este usuario ya tiene registrado
            Set<String> cuentasSistema = new HashSet<>();
            Set<String> rfcDiotSistema = new HashSet<>();
            List<RnGcCatalogoCuentasTbl> existentes = ejbFacade.obtenerListaCuentas(user);
            if (existentes != null) {
                for (RnGcCatalogoCuentasTbl e : existentes) {
                    if (e.getNumeroCuenta() != null) {
                        cuentasSistema.add(e.getNumeroCuenta().trim().toUpperCase());
                    }
                    if ("TRUE".equalsIgnoreCase(e.getAdicional1()) && e.getRfc() != null && !e.getRfc().trim().isEmpty()) {
                        rfcDiotSistema.add(e.getRfc().trim().toUpperCase());
                    }
                }
            }

            Integer uid = user.getId();
            Date ahora = new Date();
            Map<Integer, RnGcCodigoAgrupadorSatTbl> agrupadores = new HashMap<>();
            List<FilaCarga> filas = new ArrayList<>();
            Map<String, List<Integer>> filasPorCuenta = new HashMap<>();
            Map<String, List<Integer>> filasPorRfc = new HashMap<>();

            // 3) Validación de cada fila
            for (int r = filaEncabezado[0] + 1; r <= hoja.getLastRowNum(); r++) {
                Row row = hoja.getRow(r);
                if (row == null || filaVacia(row, col, fmt)) {
                    continue;
                }
                totalLeidas++;

                RnGcCatalogoCuentasTbl c = new RnGcCatalogoCuentasTbl();
                FilaCarga f = new FilaCarga(r + 1, c);
                filas.add(f);

                // Cuenta
                String cuenta = celda(row, col, "cuenta", fmt).toUpperCase().replaceAll("\\s+", "");
                boolean cuentaOk = false;
                if (esFecha(row, col.get("cuenta"))) {
                    f.error("Excel convirtió la cuenta en fecha (" + cuenta + "). Pon la columna Cuenta en formato Texto y escríbela de nuevo");
                } else if (cuenta.isEmpty()) {
                    f.error("Cuenta requerida");
                } else if (normalizarNumeroCuenta(cuenta) == null) {
                    f.error("Número de cuenta inválido: " + cuenta + ". " + MENSAJE_FORMATO_CUENTA);
                } else {
                    cuenta = normalizarNumeroCuenta(cuenta);
                    cuentaOk = true;
                }
                if (!cuenta.isEmpty()) {
                    c.setNumeroCuenta(cuenta);
                    filasPorCuenta.computeIfAbsent(cuenta, k -> new ArrayList<>()).add(f.getFila());
                    Integer nivel = calcularNivelCuenta(cuenta);
                    c.setAdicional2(nivel == null ? null : nivel.toString());
                    if (cuentasSistema.contains(cuenta)) {
                        f.error("La cuenta ya existe en tu catálogo");
                    }
                }

                // Descripción
                String desc = celda(row, col, "descripcion", fmt);
                if (desc.isEmpty()) {
                    f.error("Descripción requerida");
                } else if (desc.length() > 255) {
                    f.error("La descripción pasa de 255 caracteres");
                }
                c.setDescripcionCuenta(desc.isEmpty() ? null : desc);

                // Código agrupador
                String agr = normalizarAgrupadorCelda(celda(row, col, "agrupador", fmt));
                if (agr == null) {
                    f.error("Código agrupador requerido");
                } else {
                    Integer idAgr = idAgrupadorPorCodigo.get(agr);
                    if (idAgr == null) {
                        f.error("El código agrupador " + agr + " no existe en el catálogo del SAT");
                    } else {
                        c.setCodigoAgrupadorSatId(agrupadores.computeIfAbsent(idAgr, ejbCodigoAgrupadorSat::find));
                        String familia = agr.split("\\.")[0];
                        if (cuentaOk && !familiaDeCuenta(cuenta).equals(familia)) {
                            f.error("La cuenta " + RnGcCatalogoCuentasTbl.sinCeros(cuenta) + " es de la familia " + familiaDeCuenta(cuenta) + " y el código agrupador " + agr + " es de la familia " + familia);
                    }
                }
                }
                String[] calculado = tiposPorAgrupador(agr);

                // Naturaleza (del archivo; si viene vacía se calcula)
                String natTxt = celda(row, col, "naturaleza", fmt);
                String nat = natTxt.isEmpty() ? calculado[2] : normalizaNaturaleza(natTxt);
                if (nat == null) {
                    f.error("Naturaleza requerida (D o A) para el código agrupador " + agr);
                } else if (!"D".equals(nat) && !"A".equals(nat)) {
                    f.error("Naturaleza inválida: " + natTxt + " (usa D o A)");
                }
                c.setNaturaleza(nat);

                // Tipo y subtipo (del archivo; si vienen vacíos se calculan)
                String tipo = celda(row, col, "tipo", fmt);
                if (tipo.isEmpty()) tipo = calculado[0];
                if (tipo == null) {
                    f.error("Tipo requerido (1 al 8)");
                } else if (!tipo.matches("[1-8]")) {
                    f.error(mensajeFamiliaIncorrecta(cuenta, agr));
                }
                c.setTipo(tipo);

                String subtipo = celda(row, col, "subtipo", fmt);
                if (subtipo.isEmpty()) subtipo = calculado[1];
                if (subtipo == null) {
                    f.error("Subtipo requerido (1, 2 o 3)");
                } else if (!subtipo.matches("[1-3]")) {
                    f.error("Subtipo inválido: " + subtipo + " (1, 2 o 3)");
                }
                c.setSubtipo(subtipo);

                // Moneda (vacía = MXN)
                String monTxt = celda(row, col, "moneda", fmt);
                String mon = extraerCodigoMoneda(monTxt);
                if (mon == null) mon = "MXN";
                Integer idMon = idMonedaPorCodigo.get(mon);
                if (idMon == null) {
                    f.error("Moneda no registrada: " + monTxt);
                }
                c.setMoneda(idMon);

                // DIOT y RFC
                String diotTxt = celda(row, col, "diot", fmt);
                String diot = "DIOT".equalsIgnoreCase(diotTxt) ? "TRUE" : normalizaDiot(diotTxt);
                c.setAdicional1(diot);

                String rfc = celda(row, col, "rfc", fmt).toUpperCase().replaceAll("\\s+", "");
                if (!rfc.isEmpty()) {
                    if (!esRfcValido(rfc)) {
                        f.error("RFC con formato inválido: " + rfc);
                    }
                    c.setRfc(rfc.length() > 13 ? rfc.substring(0, 13) : rfc);
                }
                if ("TRUE".equals(diot)) {
                    if (rfc.isEmpty()) {
                        f.error("RFC requerido porque DIOT = SI");
                    } else {
                        filasPorRfc.computeIfAbsent(rfc, k -> new ArrayList<>()).add(f.getFila());
                        if (rfcDiotSistema.contains(rfc)) {
                            f.error("El RFC " + rfc + " ya está en otra cuenta DIOT de tu catálogo");
                        }
                    }
                }

                // Saldo inicial (vacío = 0)
                BigDecimal saldo = BigDecimal.ZERO;
                String saldoTxt = celda(row, col, "saldo", fmt).replace(",", "").replace("$", "").replace(" ", "");
                if (saldoTxt.startsWith("(") && saldoTxt.endsWith(")")) {
                    saldoTxt = "-" + saldoTxt.substring(1, saldoTxt.length() - 1);
                }
                if (!saldoTxt.isEmpty()) {
                    try {
                        saldo = new BigDecimal(saldoTxt).setScale(2, java.math.RoundingMode.HALF_UP);
                    } catch (NumberFormatException ex) {
                        f.error("Saldo inicial inválido: " + saldoTxt);
                    }
                }
                c.setSaldoInicial(saldo);
                c.setSaldoActual(saldo);

                // Datos que pone el sistema
                if (c.getRfc() == null) c.setRfc("");
                c.setIdPeriodo(p.getPeriodoId());
                c.setIdPeriodo(p.getPeriodoId());
                c.setCreadoPor(uid);
                c.setUltimaActualizacionPor(uid);
                c.setFechaCreacion(ahora);
                c.setUltimaFechaActualizacion(ahora);
                c.setInicioVigencia(ahora);
            }

            if (filas.isEmpty()) {
                JsfUtil.addErrorMessage("El archivo no tiene cuentas debajo de la fila de títulos.");
                return;
            }

            // 4) Repetidas dentro del archivo
            Map<String, FilaCarga> porCuenta = new HashMap<>();
            Map<String, List<FilaCarga>> hijosPorPadre = new HashMap<>();
            for (FilaCarga f : filas) {
                String n = f.getCuenta().getNumeroCuenta();
                if (n == null) continue;
                List<Integer> mismas = filasPorCuenta.get(n);
                if (mismas.size() > 1) {
                    f.error("Cuenta repetida en el archivo (filas " + mismas + ")");
                }
                String rfc = f.getCuenta().getRfc();
                if ("TRUE".equals(f.getCuenta().getAdicional1()) && rfc != null) {
                    List<Integer> mismoRfc = filasPorRfc.get(rfc);
                    if (mismoRfc != null && mismoRfc.size() > 1) {
                        f.error("RFC DIOT repetido en el archivo (filas " + mismoRfc + ")");
                    }
                }
                if (porCuenta.putIfAbsent(n, f) == null) {
                    String padre = obtenerCuentaPadre(n);
                    if (padre != null) {
                        hijosPorPadre.computeIfAbsent(padre, k -> new ArrayList<>()).add(f);
                    }
                }
            }

            // 5) Cuenta padre: debe venir en el archivo o estar ya registrada
            for (FilaCarga f : filas) {
                String padre = obtenerCuentaPadre(f.getCuenta().getNumeroCuenta());
                if (padre != null && !porCuenta.containsKey(padre) && !cuentasSistema.contains(padre)) {
                    f.error("Falta la cuenta padre " + RnGcCatalogoCuentasTbl.sinCeros(padre) + " (agrégala al archivo o regístrala antes)");
                }
            }

            // 6) Saldos: de la cuenta más profunda hacia arriba
            List<FilaCarga> ordenadas = new ArrayList<>(porCuenta.values());
            ordenadas.sort(Comparator.comparingInt(this::nivelDe).reversed());
            for (FilaCarga padre : ordenadas) {
                List<FilaCarga> hijos = hijosPorPadre.get(padre.getCuenta().getNumeroCuenta());
                if (hijos == null) continue;
                BigDecimal suma = BigDecimal.ZERO;
                for (FilaCarga h : hijos) {
                    if (!h.getErrores().isEmpty()){
                            if (h.getCuenta().getSaldoInicial().signum() != 0){
                                padre.error("Su subcuenta " + h.getCuenta().getNumeroCuentaVisible() + " tiene errores y trae saldo; corrígela para que el saldo cuadre");
                            }
                            continue;
                        }
                        suma = suma.add(h.getCuenta().getSaldoInicial());
                    }
                BigDecimal saldoPadre = padre.getCuenta().getSaldoInicial();
                if (saldoPadre.signum() == 0) {
                    padre.getCuenta().setSaldoInicial(suma);
                    padre.getCuenta().setSaldoActual(suma);
                } else if (saldoPadre.compareTo(suma) != 0) {
                    padre.error("El saldo inicial (" + saldoPadre + ") no es igual a la suma de sus subcuentas (" + suma + ")");
                }
            }

            // 7) Si la cuenta padre tiene errores, sus subcuentas tampoco se guardan
            ordenadas.sort(Comparator.comparingInt(this::nivelDe));
            for (FilaCarga f : ordenadas) {
                String numPadre = obtenerCuentaPadre(f.getCuenta().getNumeroCuenta());
                FilaCarga padre = (numPadre == null) ? null : porCuenta.get(numPadre);
                if (padre != null && !padre.getErrores().isEmpty()) {
                    f.error("Su cuenta padre " + padre.getCuenta().getNumeroCuentaVisible() + " tiene errores");
                }
            }
            for (FilaCarga f : filas) {
                String n = f.getCuenta().getNumeroCuenta();
                if (n != null && porCuenta.get(n) != f && f.getErrores().isEmpty()) {
                    f.error("Cuenta repetida en el archivo");
                }
            }

            // 8) Separar válidas y con errores
            for (FilaCarga f : filas) {
                if (f.getErrores().isEmpty()) {
                    prevalidas.add(f.getCuenta());
                } else {
                    filasRechazadas.add(f);
                }
            }
            prevalidas.sort(Comparator.comparing(RnGcCatalogoCuentasTbl::getNumeroCuenta));
            totPrevalidas = prevalidas.size();
            totRechazadas = filasRechazadas.size();

            JsfUtil.addSuccessMessage("Leídas: " + totalLeidas + " | Válidas: " + totPrevalidas
                    + " | Con errores: " + totRechazadas);
            RequestContext.getCurrentInstance().execute("PF('CargaMasivaDialog').hide(); PF('ResultadoCargaDlg').show();");

        } catch (Exception e) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al leer la carga masiva", e);
            JsfUtil.addErrorMessage("No se pudo leer el archivo. Verifica que sea la plantilla en formato .xlsx.");
        }
    }
    
    // ====== NORMALIZACIÓN ======
    private static String norm(String s) {
        if (s == null) return "";
        s = s.trim()
             .replace('á','a').replace('Á','A')
             .replace('é','e').replace('É','E')
             .replace('í','i').replace('Í','I')
             .replace('ó','o').replace('Ó','O')
             .replace('ú','u').replace('Ú','U')
             .replace('ü','u').replace('Ü','U')
             .replace('ñ','n').replace('Ñ','N');
        s = s.replaceAll("\\s+", " "); // colapsa espacios (incluye NBSP)
        return s.toLowerCase();
    }


    // ====== REGLAS DE NATURALEZA (ajústalas) ======
    private static class NaturaRules {
        final Map<String,String> exact = new HashMap<>();
        final List<Map.Entry<String,String>> prefixes = new ArrayList<>();
    }
    private static NaturaRules buildNaturalezaRules() {
        NaturaRules rules = new NaturaRules();
        // Exactos ejemplo:
        // rules.exact.put("101", "D");

        // Prefijos (ajusta a tu operación / SAT)
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("1", "D"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("2", "A"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("3", "A"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("4", "A"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("5", "D"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("6", "D"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("7", "D"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("8", "D"));
        rules.prefixes.add(new AbstractMap.SimpleEntry<>("9", "D"));
        // prefijo más largo gana
        java.util.Collections.sort(rules.prefixes, new Comparator<Map.Entry<String,String>>() {
            public int compare(Map.Entry<String,String> a, Map.Entry<String,String> b) {
                return Integer.compare(b.getKey().length(), a.getKey().length());
            }
        });
        return rules;
    }
    private static String resolveNaturaleza(String codeKey, NaturaRules rules) {
        if (codeKey == null || codeKey.isEmpty() || rules == null) return null;
        String ex = rules.exact.get(codeKey);
        if (ex != null) return ex;
        for (Map.Entry<String,String> e : rules.prefixes) {
            if (codeKey.startsWith(e.getKey())) return e.getValue();
        }
        return null;
    }


    // Lee 1 vez el catálogo desde Excel y llena el mapa
    private Map<String,Integer> loadCatalogNivelFromExcel(java.io.InputStream in) throws IOException {
        Map<String,Integer> map = new HashMap<>();
        org.apache.poi.xssf.usermodel.XSSFWorkbook wb = null;
        try {
            wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook(in);
            XSSFSheet sh = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter();

            // Detectar cabeceras del catálogo
            List<String> dups = new ArrayList<>();
            AbstractMap.SimpleEntry<Integer, Map<Integer,String>> hi = findHeaderRow(sh, fmt, dups);
            if (hi == null) throw new IOException("Catálogo: no se encontró fila de cabeceras.");
            Map<Integer,String> header = hi.getValue();

            // Columnas candidatas del catálogo:
            Integer colCodigo = null, colNivel = null;
            // "Código agrupador" suele venir con NBSP, por eso usamos norma general
            for (Map.Entry<Integer,String> e : header.entrySet()) {
                String h = norm(e.getValue());
                if (colCodigo == null && (h.contains("codigo") && h.contains("agrupador"))) colCodigo = e.getKey();
                if (colNivel == null && (h.equals("nivel") || h.contains("nivel"))) colNivel = e.getKey();
            }
            if (colCodigo == null || colNivel == null)
                throw new IOException("Catálogo: faltan columnas 'Código agrupador' y/o 'Nivel'.");

            // Recorrer filas de datos del catálogo
            for (int r = hi.getKey() + 1; r <= sh.getLastRowNum(); r++) {
                Row row = sh.getRow(r);
                if (row == null) continue;
                String codigoRaw = fmt.formatCellValue(row.getCell(colCodigo)).trim();
                String nivelRaw  = fmt.formatCellValue(row.getCell(colNivel)).trim();
                if (codigoRaw.isEmpty() || nivelRaw.isEmpty()) continue;

                String key = canonicalCodeKey(codigoRaw); // “101.0” -> “101”
                // parse nivel (acepta "3", "3.0")
                Integer nivel;
                try {
                    if (nivelRaw.matches("\\d+")) nivel = Integer.valueOf(nivelRaw);
                    else nivel = Integer.valueOf((int) Double.parseDouble(nivelRaw.replace(",", ".")));
                } catch (Exception ex) {
                    continue;
                }
                if (!key.isEmpty() && !map.containsKey(key)) {
                    map.put(key, nivel);
                }
            }
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignore) {}
        }
        return map;
    }
 
    public String validarCuenta() {
        String validacion = "";
        if (selected.getNumeroCuenta() == null || selected.getDescripcionCuenta() == null || selected.getAdicional2() == null 
                ||selected.getCodigoAgrupadorSatId() == null || selected.getTipo() == null || selected.getSubtipo() == null || selected.getNaturaleza() == null) {
            RequestContext.getCurrentInstance().execute("PF('CuentasDlgErrorDialogo').show();");
            validacion = "no";
            /*System.out.println("el numero de Cuenta ingresado es: " + selected.getNumeroCuenta());
            List<RnGcCatalogoCuentasTbl> cuenta = new ArrayList<>();
            usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            cuenta = ejbFacade.obtenerListadeNumerosCuentas(selected.getNumeroCuenta(), usuarioId);
            if(!cuenta.isEmpty()){
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "", "La cuenta"+ selected.getNumeroCuenta() +" ya existe con el usuario" + usuarioId.getNombreCompleto()));
            }*/
        }else{
            if (selected.getInicioVigencia() == null) {
                selected.setInicioVigencia(new Date());
            }
            RequestContext.getCurrentInstance().execute("PF('RnGcCatalogoCuentasTblCreateDialog').hide();");
            validacion = "si";
        }
        return validacion;
    }
    
   
    public List<RnGcCatalogoCuentasTbl> obtenerCuentasNoRegistradas(){
        List<RnGcCatalogoCuentasTbl> lista = listaCuentasSinRegistrar;
        if(lista != null){
            for(int i = 0; i < lista.size(); i++)
                System.out.println("lista sin registrar: " + lista.get(i).getNumeroCuenta() + " " + lista.get(i).getDescripcionCuenta()); 
        }
        return lista;
    }

    public void obtenerCodigoAgrupador(String codigoAgrupador) {
        System.out.println("Entro a obtener codigo agrupador del SAT");
        RnGcCodigoAgrupadorSatTbl codigoSAT = new RnGcCodigoAgrupadorSatTbl();
        if (codigoAgrupador != null) {
            String[] parts = codigoAgrupador.split("\\.");
            //System.out.println("parts " + parts[0]);
            if(parts.length == 1){
                //System.out.println("codigo " + parts[0]);
                codigoAgrupador = parts[0];
                //System.out.println("---------");
            }
            //System.out.println("codigoAgrupador " + codigoAgrupador);
            codigoSAT = codigoAgrupadorFacade.getCodigoAgrupador(codigoAgrupador);
            selected.setCodigoAgrupadorSatId(codigoSAT);
        }
    }
    
    public void obtenerMoneda(String moneda) {
        System.out.println("Entro a obtener moneda");
        RnGcMonedasTbl monedaId = new RnGcMonedasTbl();
        if (moneda != null) {
            monedaId = monedaFacade.obtenerMonedas(moneda);
            //selected.setMonedaId(monedaId);
            System.out.println("La moneda es " + monedaId.getCMoneda());
        }
    }

    public List<RnGcCatalogoCuentasTbl> obtenerCuentasPorUsuario() {
        usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        //System.out.println("Entró a obtenerPolizasPorUsuario con el usuario: " + usuarioId.getNombreCompleto());
        List<RnGcCatalogoCuentasTbl> listaCuentasPorUsuario = new ArrayList<>();
        listaCuentasPorUsuario = null;
        listaCuentasPorUsuario = ejbFacade.obtenerListaCuentas(usuarioId);
        //System.out.println("El tamaño de la listacuentasPorUsuario es: " + listaCuentasPorUsuario.size());
        return listaCuentasPorUsuario;

    }
    
    // === NUEVO: selección múltiple de la tabla de válidas ===
    private List<RnGcCatalogoCuentasTbl> selectedPrevalidas = new ArrayList<>();

    public List<RnGcCatalogoCuentasTbl> getSelectedPrevalidas() {
        return selectedPrevalidas;
    }
    public void setSelectedPrevalidas(List<RnGcCatalogoCuentasTbl> selectedPrevalidas) {
        this.selectedPrevalidas = selectedPrevalidas;
    }

    private boolean editarRechazadas; 
    private List<RnGcCatalogoCuentasTbl> selectedRechazadas;       // seleccionadas en tabla rechazadas
    public void toggleEditarRechazadas() { this.editarRechazadas = !this.editarRechazadas; }

    // === (Opcional) habilitar/deshabilitar edición por celda ===
    private boolean editar = false;
    public boolean isEditar() { return editar; }
    public void setEditar(boolean editar) { this.editar = editar; }
    public void toggleEditar() { this.editar = !this.editar; }

    // Eliminar seleccionadas en válidas (solo memoria)
    public void eliminarSeleccionPrevalidas() {
        if (selectedPrevalidas != null && !selectedPrevalidas.isEmpty()) {
            prevalidas.removeAll(new ArrayList<>(selectedPrevalidas));
            selectedPrevalidas.clear();
            totPrevalidas = prevalidas.size();
            JsfUtil.addSuccessMessage("Registros válidos eliminados de la lista temporal.");
        }
    }

    // Eliminar seleccionadas en rechazadas (solo memoria)
    public void eliminarSeleccionRechazadas() {
        if (selectedRechazadas != null && !selectedRechazadas.isEmpty()) {
            rechazadas.removeAll(new ArrayList<>(selectedRechazadas));
            selectedRechazadas.clear();
            totRechazadas = rechazadas.size();
            JsfUtil.addSuccessMessage("Registros rechazados eliminados de la lista temporal.");
        }
    }

    // Guarda TODAS las cuentas válidas en una sola transacción: o se guardan todas o ninguna
    public void guardarCorrecto() {
        if (prevalidas == null || prevalidas.isEmpty()) {
            JsfUtil.addErrorMessage("No hay cuentas válidas para guardar.");
            return;
        }
        RnGcUsuariosTbl user = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        if (user == null) {
            JsfUtil.addErrorMessage("No se encontró el usuario firmado.");
            return;
        }

        // Se revisa otra vez contra la base por si se registraron mientras se revisaba el archivo
        Set<String> existentes = new HashSet<>();
        List<RnGcCatalogoCuentasTbl> actuales = ejbFacade.obtenerListaCuentas(user);
        if (actuales != null) {
            for (RnGcCatalogoCuentasTbl e : actuales) {
                if (e.getNumeroCuenta() != null) {
                    existentes.add(e.getNumeroCuenta().trim().toUpperCase());
                }
            }
        }
        List<String> yaRegistradas = new ArrayList<>();
        for (RnGcCatalogoCuentasTbl c : prevalidas) {
            if (existentes.contains(c.getNumeroCuenta())) {
                yaRegistradas.add(c.getNumeroCuentaVisible());
            }
        }
        if (!yaRegistradas.isEmpty()) {
            JsfUtil.addErrorMessage("No se guardó nada. Estas cuentas ya se registraron: "
                    + String.join(", ", yaRegistradas) + ". Vuelve a cargar el archivo.");
            return;
        }

        List<RnGcCatalogoCuentasTbl> aGuardar = new ArrayList<>(prevalidas);
        aGuardar.sort(Comparator.comparingInt((RnGcCatalogoCuentasTbl c) -> calcularNivelCuenta(c.getNumeroCuenta()))
                .thenComparing(RnGcCatalogoCuentasTbl::getNumeroCuenta));
        try {
            ejbFacade.crearVarias(aGuardar);
            int total = aGuardar.size();
            limpiarCarga();
            cuentasUsuario = null;
            JsfUtil.addSuccessMessage("Se guardaron " + total + " cuentas.");
            RequestContext.getCurrentInstance().execute("PF('ResultadoCargaDlg').hide();");
        } catch (EJBException ex) {
            Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al guardar la carga masiva", ex);
            Throwable causa = ex;
            while (causa.getCause() != null) {
                causa = causa.getCause();
            }
            JsfUtil.addErrorMessage("No se guardó ninguna cuenta. Detalle: " + causa.getMessage());
        }
    }
    //cancelar (limpia y cierra)
    public void cancelarCarga() {
        limpiarCarga();
        JsfUtil.addSuccessMessage("Carga cancelada. No se guardó ninguna cuenta.");
    }
    private void limpiarCarga() {
        if (prevalidas != null) prevalidas.clear();
        if (rechazadas != null) rechazadas.clear();
        if (filasRechazadas != null) filasRechazadas.clear();
        if (selectedPrevalidas != null) selectedPrevalidas.clear();
        if (selectedRechazadas != null) selectedRechazadas.clear();
        totalLeidas = 0;
        totPrevalidas = 0;
        totRechazadas = 0;
        this.editar = false;
        this.editarRechazadas = false;
    }

    

    private boolean diotEsTrueEstricto(String s) {
        if (s == null) return false;
        String v = s.trim().toLowerCase();
        return v.equals("true") || v.equals("si") || v.equals("sí") || v.equals("1");
    }
    private String parseDiot(String s) {
        return diotEsTrueEstricto(s) ? "TRUE" : "FALSE";
    }
    private int inferNivelDesdeAgrupador(String agr) {
        // Ejemplo: regresa dígitos iniciales o longitud, ajusta a tu regla real
        String onlyDigits = agr.replaceAll("\\D", "");
        if (onlyDigits.isEmpty()) return -1;
        return Math.min(onlyDigits.length(), 9);
    }
    private String resolveNaturalezaDesdeAgrupador(String agr) {
        // Ejemplo: pon tu mapeo real; por ahora “D”/“A” según heurística simple
        return agr != null && agr.startsWith("1") ? "D" : "A";
    }
    private RnGcCatalogoCuentasTbl copiaLigera(RnGcCatalogoCuentasTbl c) {
        RnGcCatalogoCuentasTbl x = new RnGcCatalogoCuentasTbl();
        x.setNumeroCuenta(c.getNumeroCuenta());
        x.setDescripcionCuenta(c.getDescripcionCuenta());
        x.setTipo(c.getTipo());
        x.setSubtipo(c.getSubtipo());
        x.setAdicional2(c.getAdicional2());
        x.setNaturaleza(c.getNaturaleza());
        x.setRfc(c.getRfc());
        x.setMoneda(c.getMoneda());
        x.setAdicional1(c.getAdicional1());
        x.setSaldoInicial(c.getSaldoInicial());
        x.setSaldoActual(c.getSaldoActual());
        return x;
    }
    private AbstractMap.SimpleEntry<Integer, Map<Integer,String>> findHeaderRow(
            XSSFSheet sheet, DataFormatter fmt, List<String> duplicadas) {
        // Busca cabecera en primeras 16 filas (ajusta)
        for (int r=0; r<=Math.min(sheet.getLastRowNum(), 15); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;
            Map<Integer,String> idx2name = new LinkedHashMap<>();
            Set<String> seen = new HashSet<>();
            boolean ok = false;
            for (int c=0; c<row.getLastCellNum(); c++) {
                String val = fmt.formatCellValue(row.getCell(c)).trim().toLowerCase();
                if (!val.isEmpty()) {
                    ok = true;
                    if (!seen.add(val)) duplicadas.add(val);
                    idx2name.put(c, val);
                }
            }
            if (ok) return new AbstractMap.SimpleEntry<>(r, idx2name);
        }
        return null;
    }
    private Integer findColIndex(Map<Integer,String> headerByIndex, String keyLike) {
        if (headerByIndex == null) return null;
        String k = keyLike.toLowerCase();
        for (Map.Entry<Integer,String> e: headerByIndex.entrySet()) {
            String h = e.getValue();
            if (h.contains(k)) return e.getKey();
        }
        return null;
    }
    // true = YA EXISTE/NO insertar; false = OK para insertar en preview
    private boolean validarRegistroParaInsertarPreview(RnGcCatalogoCuentasTbl cand) {
        // Implementación real tuya. Aquí un ejemplo contra número de cuenta:
        if (cand.getNumeroCuenta() == null) return true;
        Long cnt = em.createQuery(
                "select count(c) from RnGcCatalogoCuentasTbl c where c.numeroCuenta = :n",
                Long.class)
            .setParameter("n", cand.getNumeroCuenta())
            .getSingleResult();
        return cnt != null && cnt > 0;
    }
    
    private String normalizaDiot(String raw) {
        if (raw == null) return "FALSE";
        String v = raw.trim().toUpperCase();

        if ("TRUE".equals(v) || "1".equals(v) || "SI".equals(v) || "SÍ".equals(v) || "X".equals(v)) {
            return "TRUE";
        }
        if ("FALSE".equals(v) || "0".equals(v) || "NO".equals(v) || v.isEmpty()) {
            return "FALSE";
        }
        // Si viene algo raro, lo tratamos como FALSE (o podrías agregar error si quieres)
        return "FALSE";
    }

    private boolean esRfcValido(String rfc) {
        if (rfc == null) return false;
        String v = rfc.trim().toUpperCase();
        // RFC (simplificado): PM o PF con homoclave
        return v.matches("^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$");
    }
    
    private boolean rfcYaRegistradoEnCatalogo(String rfc) {
        try {
            return catalogoCuentasFacade.existeRfcEnCatalogo(rfc);
        } catch (Exception e) {
            // si quieres, logueas y por seguridad consideras que sí está
            // LOG.error("Error al validar RFC en catálogo", e);
            return true;
        }
    }
    
    private void cargarMonedasValidas() {

        if (idMonedaPorCodigo == null) {
            idMonedaPorCodigo = new HashMap<String, Integer>();
        }
        if (codigosMonedaValidos == null) {
            codigosMonedaValidos = new HashSet<String>();
        }

        idMonedaPorCodigo.clear();
        codigosMonedaValidos.clear();

        // Si el EJB no se inyectó, evita NPE y avisa en log
        if (ejbMonedas == null) {
            System.out.println(">>> ejbMonedas es NULL, no se inyectó RnGcMonedasTblFacade");
            return;
        }

        List<RnGcMonedasTbl> lista = ejbMonedas.findAll();
        if (lista == null || lista.isEmpty()) {
            System.out.println(">>> No se encontraron registros en rn_gc_monedas_tbl");
            return;
        }

        for (RnGcMonedasTbl m : lista) {
            if (m == null) {
                continue;
            }

            String codigo = m.getCMoneda(); 
            Integer id    = m.getId();    

            if (codigo == null || id == null) {
                continue;
            }

            codigo = codigo.trim().toUpperCase();
            if (codigo.isEmpty()) {
                continue;
            }

            codigosMonedaValidos.add(codigo);
            idMonedaPorCodigo.put(codigo, id);
        }

        System.out.println(">>> Monedas válidas cargadas: " + codigosMonedaValidos);
    }
    
    private void cargarAgrupadoresValidos() {
        if (agrupadoresCargados) return;

        idAgrupadorPorCodigo.clear();
        codigosAgrupadorValidos.clear();

        List<RnGcCodigoAgrupadorSatTbl> lista = ejbCodigoAgrupadorSat.findAll();
        for (RnGcCodigoAgrupadorSatTbl a : lista) {
            if (a.getCodigoAgrupador() != null) {
                String cod = normalizaCodigoAgrupador(a.getCodigoAgrupador());
                codigosAgrupadorValidos.add(cod);
                idAgrupadorPorCodigo.put(cod, a.getId());
            }
        }

        agrupadoresCargados = true;
        System.out.println(">>> Agrupadores SAT válidos cargados: " + codigosAgrupadorValidos.size());
    }
    
    private String normalizaCodigoAgrupador(String s) {
        if (s == null) return null;
        s = s.trim().toUpperCase();
        s = s.replaceAll("[^0-9A-Z\\.\\-]", "");
        return s.isEmpty() ? null : s;
    }
    
    private String extraerCodigoMoneda(String celda) {
        if (celda == null) return null;
        String t = celda.trim().toUpperCase();
        if (t.isEmpty()) return null;

        // si viene "MXN Pesos" -> nos quedamos con "MXN"
        int space = t.indexOf(' ');
        if (space > 0) {
            t = t.substring(0, space);
        }

        // si viene algo tipo "Pesos (MXN)" -> sacamos lo que va entre paréntesis
        int par = t.indexOf('(');
        if (par >= 0) {
            int fin = t.indexOf(')', par + 1);
            if (fin > par + 1) {
                t = t.substring(par + 1, fin).trim();
            }
        }

        return t.isEmpty() ? null : t;
    }
    
    private String normalizaNaturaleza(String s){
        if (s == null) return null;
        s = s.trim().toUpperCase();

        // unifica variantes comunes
        if (s.equals("DEUDORA") || s.equals("D")) return "D";
        if (s.equals("ACREEDORA") || s.equals("A")) return "A";

        return s.isEmpty() ? null : s;
    }

    private String calcularNaturalezaPorCodigoAgrupador(String codigoAgrupadorTxt, List<String> errs) {
        Integer code = extraeCodigoBase(codigoAgrupadorTxt);
        if (code == null) {
            errs.add("Código agrupador SAT inválido para calcular naturaleza: " + codigoAgrupadorTxt);
            return null;
        }

        // Reglas no ambiguas
        if (code >= 100 && code <= 199) return "D"; // Activo
        if (code >= 200 && code <= 499) return "A"; // Pasivo/Capital/Ingreso
        if (code >= 500 && code <= 699) return "D"; // Costo/Gasto

        // Rangos ambiguos en tu tabla
        if ((code >= 700 && code <= 799) || (code >= 800 && code <= 899)) {
            errs.add("Naturaleza requerida manualmente para código agrupador " + code +
                     " (700–899 es ambiguo sin concepto).");
            return null;
        }

        errs.add("Código agrupador fuera de rango esperado para naturaleza: " + code);
        return null;
    }

    private Integer extraeCodigoBase(String codigoTxt) {
        if (codigoTxt == null) return null;
        String t = codigoTxt.trim();
        if (t.isEmpty()) return null;

        // deja números y puntos (por si viene 101.01, 200-01, etc.)
        t = t.replaceAll("[^0-9.]", "");
        if (t.isEmpty()) return null;

        try {
            double d = Double.parseDouble(t);
            return (int) Math.floor(d);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    private Integer calcularNivelCuenta(String numeroCuenta) {
        if (numeroCuenta == null || numeroCuenta.trim().isEmpty()) {
            return null;
        }
        return numeroCuenta.trim().split("-").length;
    }
   
    public void validarSaldosJerarquia() {

        if (prevalidas == null || prevalidas.isEmpty()) {
            return;
        }

        if (rechazadas == null) {
            rechazadas = new ArrayList<>();
        }

        // Normalizar saldos nulos a 0
        for (RnGcCatalogoCuentasTbl cta : prevalidas) {
            if (cta.getSaldoInicial() == null) {
                cta.setSaldoInicial(BigDecimal.ZERO);
            }
        }

        List<RnGcCatalogoCuentasTbl> padresRechazados = new ArrayList<>();

        for (RnGcCatalogoCuentasTbl padre : prevalidas) {
            String numPadre = padre.getNumeroCuenta();
            if (numPadre == null || numPadre.isEmpty()) {
                continue;
            }

            // Sólo consideramos como "padres" a las cuentas sin guiones: 101, 102, 103...
            if (numPadre.contains("-")) {
                continue;
            }

            BigDecimal sumaHijos = BigDecimal.ZERO;
            boolean tieneHijos = false;

            for (RnGcCatalogoCuentasTbl posibleHijo : prevalidas) {
                String numHijo = posibleHijo.getNumeroCuenta();
                if (numHijo == null) {
                    continue;
                }

                // Hijo si empieza con "padre-"
                if (numHijo.startsWith(numPadre + "-")) {
                    tieneHijos = true;
                    if (posibleHijo.getSaldoInicial() != null) {
                        sumaHijos = sumaHijos.add(posibleHijo.getSaldoInicial());
                    }
                }
            }

            if (!tieneHijos) {
                continue; // no es padre en esta estructura, no se valida
            }

            BigDecimal saldoPadre = padre.getSaldoInicial() == null
                    ? BigDecimal.ZERO
                    : padre.getSaldoInicial();

            // CASO 1: Padre sin saldo pero hijos sí tienen → completar saldo padre
            if (saldoPadre.compareTo(BigDecimal.ZERO) == 0
                    && sumaHijos.compareTo(BigDecimal.ZERO) > 0) {

                padre.setSaldoInicial(sumaHijos);
                padre.setSaldoActual(sumaHijos); // si quieres arrancar saldo_actual igual

            // CASO 2: Padre con saldo que NO cuadra con la suma de sus hijos → rechazar
            } else if (saldoPadre.compareTo(sumaHijos) != 0) {

                padresRechazados.add(padre);
            }
        }

        // Mover padres no válidos de prevalidas → rechazadas
        if (!padresRechazados.isEmpty()) {
            prevalidas.removeAll(padresRechazados);
            rechazadas.addAll(padresRechazados);
        }
    }

    private void acumularSaldoPorCuentaPadre(Map<String, BigDecimal> mapa, String numeroCuenta, BigDecimal saldoInicial) {
        if (numeroCuenta == null || saldoInicial == null) return;

        String padre = obtenerCuentaPadre(numeroCuenta);
        if (padre == null) return; // no es subcuenta

        mapa.merge(padre, saldoInicial, BigDecimal::add);
    }

    private String obtenerCuentaPadre(String cuenta) {
        if (cuenta == null || cuenta.trim().isEmpty()) {
            return null;
        }

        int idx = cuenta.lastIndexOf("-");
        if (idx == -1) {
            return null;
        }

        return cuenta.substring(0, idx);
    }
    

    private void acumularSaldoSoloPadreInmediato(Map<String, BigDecimal> sumaPorPadre, String cuenta, BigDecimal saldo) {
        if (cuenta == null || cuenta.trim().isEmpty() || saldo == null) {
            return;
        }

        String padre = obtenerCuentaPadre(cuenta);
        if (padre == null || padre.trim().isEmpty()) {
            return;
        }

        BigDecimal actual = sumaPorPadre.get(padre);
        if (actual == null) {
            actual = BigDecimal.ZERO;
        }

        sumaPorPadre.put(padre, actual.add(saldo));
    }
    
    // car masiva 17 

    //una lista en excel con su cuenta y la lista de errores que se encuentren 
    public static class FilaCarga implements Serializable {
        private static final long serialVersionUID = 1L;
        private final int fila;
        private final RnGcCatalogoCuentasTbl cuenta;
        private final List<String> errores = new ArrayList<>();

        FilaCarga(int fila, RnGcCatalogoCuentasTbl cuenta) {
            this.fila = fila;
            this.cuenta = cuenta;
        }

        void error(String mensaje) {
            if (!errores.contains(mensaje)) {
                errores.add(mensaje);
            }
        }

        public int getFila() { return fila; }
        public RnGcCatalogoCuentasTbl getCuenta() { return cuenta; }
        public List<String> getErrores() { return errores; }
        public String getMotivo() { return String.join("; ", errores); }
    }

    private List<FilaCarga> filasRechazadas = new ArrayList<>();

    public List<FilaCarga> getFilasRechazadas() {
        return filasRechazadas;
    }

    // Títulos aceptados por columna (sin acentos y en minúsculas)
    private static final Map<String, String> ALIAS_COLUMNAS = new HashMap<>();
    static {
        String[][] alias = {
            {"cuenta", "cuenta", "numero de cuenta", "numero cuenta", "no. cuenta", "no cuenta"},
            {"descripcion", "descripcion", "descripcion cuenta", "descripcion de cuenta"},
            {"agrupador", "codigo agrupador", "codigo agrupador sat", "agrupador sat", "agrupador"},
            {"naturaleza", "naturaleza"},
            {"tipo", "tipo"},
            {"subtipo", "subtipo", "sub tipo"},
            {"moneda", "moneda"},
            {"diot", "diot"},
            {"rfc", "rfc"},
            {"saldo", "saldo inicial", "saldo"}
        };
        for (String[] a : alias) {
            for (int i = 1; i < a.length; i++) {
                ALIAS_COLUMNAS.put(a[i], a[0]);
            }
        }
    }

    private static String normalizarEncabezado(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return t.replace(' ', ' ').replace("*", "").trim().replaceAll("\\s+", " ").toLowerCase();
    }

    /** Busca en las primeras 30 filas la que tiene los títulos Cuenta y Descripción. */
    private Map<String, Integer> localizarColumnas(Sheet hoja, DataFormatter fmt,
                                                   int[] filaEncabezado, List<String> repetidas) {
        for (int r = 0; r <= Math.min(hoja.getLastRowNum(), 29); r++) {
            Row row = hoja.getRow(r);
            if (row == null || row.getLastCellNum() < 0) continue;
            Map<String, Integer> columnas = new HashMap<>();
            List<String> rep = new ArrayList<>();
            for (int c = 0; c < row.getLastCellNum(); c++) {
                String clave = ALIAS_COLUMNAS.get(normalizarEncabezado(fmt.formatCellValue(row.getCell(c))));
                if (clave == null) continue;
                if (columnas.containsKey(clave)) {
                    rep.add(clave);
                } else {
                    columnas.put(clave, c);
                }
            }
            if (columnas.containsKey("cuenta") && columnas.containsKey("descripcion")) {
                filaEncabezado[0] = r;
                repetidas.addAll(rep);
                return columnas;
            }
        }
        return null;
    }

    private String celda(Row row, Map<String, Integer> columnas, String clave, DataFormatter fmt) {
        Integer c = columnas.get(clave);
        if (c == null) return "";
        String v = fmt.formatCellValue(row.getCell(c));
        return v == null ? "" : v.replace(' ', ' ').trim();
    }

    private boolean filaVacia(Row row, Map<String, Integer> columnas, DataFormatter fmt) {
        for (String clave : columnas.keySet()) {
            if (!celda(row, columnas, clave, fmt).isEmpty()) return false;
        }
        return true;
    }

    private boolean esFecha(Row row, Integer col) {
        if (col == null) return false;
        Cell cell = row.getCell(col);
        if (cell == null) return false;
        try {
            return DateUtil.isCellDateFormatted(cell);
        } catch (RuntimeException e) {
            return false; // celda de texto
        }
    }

    // "102.01 - Bancos" -> "102.01";  "102.1" (Excel quitó el cero) -> "102.10". 
    private String normalizarAgrupadorCelda(String txt) {
        if (txt == null || txt.trim().isEmpty()) return null;
        String a = normalizaCodigoAgrupador(txt.trim().split("\\s+")[0]);
        if (a == null) return null;
        if (a.matches("^\\d{3}\\.\\d$")) a = a + "0";
        return a;
    }

    private int nivelDe(FilaCarga f) {
        Integer n = calcularNivelCuenta(f.getCuenta().getNumeroCuenta());
        return n == null ? 0 : n;
    }

    /** {tipo, subtipo, naturaleza} según el código agrupador (mismas reglas que ingresarTipos). */
    private static String[] tiposPorAgrupador(String codigo) {
        String[] r = new String[3];
        if (codigo == null) return r;
        String[] partes = codigo.split("\\.");
        int cod;
        int sub = -1;
        try {
            cod = Integer.parseInt(partes[0]);
            if (partes.length > 1) sub = Integer.parseInt(partes[1]);
        } catch (NumberFormatException e) {
            return r;
        }
        if (cod >= 100 && cod < 200) {
            r[0] = "1"; r[2] = "D";
            r[1] = (cod == 100) ? (sub == 1 ? "1" : sub == 2 ? "2" : null) : (cod <= 150 ? "1" : "2");
        } else if (cod >= 200 && cod < 300) {
            r[0] = "2"; r[2] = "A";
            r[1] = (cod == 200) ? (sub == 1 ? "1" : sub == 2 ? "2" : null) : (cod <= 250 ? "1" : "2");
        } else if (cod >= 300 && cod < 400) {
            r[0] = "3"; r[1] = "3"; r[2] = "A";
        } else if (cod >= 400 && cod < 500) {
            r[0] = "4"; r[1] = "3"; r[2] = "A";
        } else if (cod >= 500 && cod < 600) {
            r[0] = "5"; r[1] = "3"; r[2] = "D";
        } else if (cod >= 600 && cod < 700) {
            r[0] = "6"; r[1] = "3"; r[2] = "D";
        } else if (cod >= 700 && cod < 800) {
            r[0] = "7"; r[1] = "3"; // naturaleza: la indica el archivo
        } else if (cod >= 800 && cod < 900) {
            r[0] = "8"; r[1] = "3"; // naturaleza: la indica el archivo
        }
        return r;
    }

    // ================== NOMENCLATURA DEL CONTADOR (CTR17) ==================
    // 000000-0000000-0000000-0000000-0000000 
    private static final int[] DIGITOS_POR_NIVEL = {6, 7, 7, 7, 7};
    private static final String MENSAJE_FORMATO_CUENTA =
            "Usa solo números, hasta 5 niveles separados por guion, de hasta 6-7-7-7-7 dígitos. Ejemplo: 102-2-1.";


    // Completa con ceros cada bloque: "102-2-1" -> "000102-0000002-0000001".
    //Devuelve null si no cumple: letras, más de 5 niveles, bloque muy largo o bloque en 0.
    static String normalizarNumeroCuenta(String txt) {
        if (txt == null) return null;
        String t = txt.trim().replaceAll("\\s+", "");
        if (!t.matches("^\\d+(-\\d+)*$")) return null;
        String[] bloques = t.split("-");
        if (bloques.length > DIGITOS_POR_NIVEL.length) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bloques.length; i++) {
            String b = bloques[i].replaceFirst("^0+(?=\\d)", "");
            int ancho = DIGITOS_POR_NIVEL[i];
            if (b.length() > ancho || Long.parseLong(b) == 0) return null;
            if (i > 0) sb.append('-');
            for (int k = b.length(); k < ancho; k++) sb.append('0');
            sb.append(b);
        }
        return sb.toString();
    }
    //siguiente subcuenta libre con "102-3" busca la que sigue en 102 con "102" busca su primera libre
    static String siguienteCuenta(String base, List<RnGcCatalogoCuentasTbl> existentes) {
        String numero = normalizarNumeroCuenta(base);
        int guion = numero.lastIndexOf('-');
        String padre = guion == -1 ? numero : numero.substring(0, guion);
        long mayor = 0;
        for (RnGcCatalogoCuentasTbl c : existentes) {
            String n = normalizarNumeroCuenta(c.getNumeroCuenta());
            if (n != null && n.startsWith(padre + "-")) {
                mayor = Math.max(mayor, Long.parseLong(n.substring(padre.length() + 1).split("-")[0]));
            }
        }
        return normalizarNumeroCuenta(padre + "-" + (mayor + 1));
    }
    //Familia SAT del primer bloque: "000102-0000002" -> "102". 
    static String familiaDeCuenta(String cuenta) {
        String primero = cuenta.split("-")[0];
        return String.format("%03d", Integer.parseInt(primero));
    }

    /// Reglas de Crear y Editar. Devuelve el mensaje de error o null si todo está bien. 
    private String validarNomenclatura(RnGcCatalogoCuentasTbl c, boolean esNueva) {
        if (c == null || c.getNumeroCuenta() == null || c.getNumeroCuenta().trim().isEmpty()) {
            return null; // lo reporta validarCuenta() como campo obligatorio
        }
        String numero = normalizarNumeroCuenta(c.getNumeroCuenta());
        if (numero == null) {
            return "Número de cuenta inválido: " + c.getNumeroCuenta() + ". " + MENSAJE_FORMATO_CUENTA;
        }
        c.setNumeroCuenta(numero);
        c.setAdicional2(String.valueOf(calcularNivelCuenta(numero)));

        if (c.getCodigoAgrupadorSatId() != null && c.getCodigoAgrupadorSatId().getCodigoAgrupador() != null) {
            String codigo = c.getCodigoAgrupadorSatId().getCodigoAgrupador().trim();
            String familia = codigo.split("\\.")[0];
            if (!familiaDeCuenta(numero).equals(familia)) {
                return mensajeFamiliaIncorrecta(numero, codigo);
            }
        }

        RnGcUsuariosTbl user = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<RnGcCatalogoCuentasTbl> mismas = ejbFacade.obtenerListadeNumerosCuentas(numero, user);
        if (mismas != null) {
            for (RnGcCatalogoCuentasTbl m : mismas) {
                if (esNueva || c.getId() == null || !c.getId().equals(m.getId())) {
                    return "El número de cuenta " + RnGcCatalogoCuentasTbl.sinCeros(numero) + " ya existe en tu catálogo.";
                }
            }
        }
        String padre = obtenerCuentaPadre(numero);
        if (padre != null) {
            List<RnGcCatalogoCuentasTbl> cuentaPadre = ejbFacade.obtenerListadeNumerosCuentas(padre, user);
            if (cuentaPadre == null || cuentaPadre.isEmpty()) {
                return "Primero da de alta la cuenta padre " + RnGcCatalogoCuentasTbl.sinCeros(padre) + ".";
            }
        }
        return null;
    }
    //Explica con un ejemplo cómo debe empezar la cuenta según su código agrupador
    static String mensajeFamiliaIncorrecta(String numero, String codigo) {
        String familia = codigo.split("\\.")[0];
        String ejemplo = codigo.contains(".") ? familia + "-1" : familia;
        return "Con el código agrupador " + codigo + ", el número de cuenta debe empezar con " + familia + ". Por ejemplo: " + ejemplo + ". Escribiste " + RnGcCatalogoCuentasTbl.sinCeros(numero) + ".";
    }
        // ================== LISTA DE CUENTAS EN MEMORIA (CTR17) ==================
    // La tabla ya no consulta la base en cada clic: se lee una vez al abrir la pantalla
    // y se vuelve a leer después de crear, editar, eliminar o guardar una carga masiva.
    private List<RnGcCatalogoCuentasTbl> cuentasUsuario;

    public List<RnGcCatalogoCuentasTbl> getCuentasUsuario() {
        if (cuentasUsuario == null) {
            cuentasUsuario = ordenarPorCuenta(obtenerCuentasPorUsuario());
        }
        return cuentasUsuario;
    }

    private List<RnGcCatalogoCuentasTbl> ordenarPorCuenta(List<RnGcCatalogoCuentasTbl> cuentas) {
        if (cuentas == null) {
            return new ArrayList<>();
        }
        List<RnGcCatalogoCuentasTbl> lista = new ArrayList<>(cuentas);
        lista.sort(Comparator.comparing((RnGcCatalogoCuentasTbl c) -> {
            String n = normalizarNumeroCuenta(c.getNumeroCuenta());
            return n != null ? n : c.getNumeroCuenta();
        }, Comparator.nullsLast(String::compareTo)));
        return lista;
    }

    /** Al entrar a la pantalla (no en cada clic) vuelve a leer la lista. */
    public void alEntrarPantalla() {
        if (!FacesContext.getCurrentInstance().isPostback()) {
            cuentasUsuario = null;
        }
    }
}
