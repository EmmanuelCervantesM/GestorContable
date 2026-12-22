package mx.com.rocketnegocios.web;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import mx.com.rocketnegocios.util.ReglasNomina;
import mx.com.rocketnegocios.util.CargaPlantillaNomina;
import mx.com.rocketnegocios.util.ConsultasCarga;
import mx.com.rocketnegocios.util.HorasExtraNomina;
import java.io.IOException;
import org.primefaces.PrimeFaces;
import mx.com.rocketnegocios.entities.RnGcNomNominasTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcNomNominasTblFacade;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import mx.com.rocketnegocios.beans.RnGcNomDeduccionesTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomOrigenrecursoTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomPercepcionesTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomPeriodicidadpagoTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomPeriodonominaTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudTrabajadorTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudesLineasTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudesTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTipoincapacidadTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTipocontratoTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTiponominaTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTipootropagoTblFacade;
import mx.com.rocketnegocios.beans.RnGcTrabajadoresTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcNomDeduccionesTbl;
import mx.com.rocketnegocios.entities.RnGcNomOrigenrecursoTbl;
import mx.com.rocketnegocios.entities.RnGcNomPercepcionesTbl;
import mx.com.rocketnegocios.entities.RnGcNomPeriodicidadpagoTbl;
import mx.com.rocketnegocios.entities.RnGcNomPeriodonominaTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiponominaTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.primefaces.event.FileUploadEvent;
import mx.com.rocketnegocios.web.PercepcionesDeducciones;
import org.apache.commons.io.FileUtils;
import org.apache.poi.ss.usermodel.DateUtil;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import java.text.SimpleDateFormat;
import javax.faces.application.FacesMessage;
import javax.inject.Inject;
import mx.com.rocketnegocios.entities.RnGcNomTipoincapacidadTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipootropagoTbl;

@Named("rnGcNomNominasTblController")
@SessionScoped
public class RnGcNomNominasTblController implements Serializable {

    /** Plantilla con trabajadores repetidos que espera la decisión del usuario. */
    private byte[] plantillaPendiente;
    private List<CargaPlantillaNomina.Repetido> repetidosPendientes = new ArrayList<>();
    /** Plantilla que trae No. empleado que no existen; se vuelve a procesar tras darlos de alta. */
    /** Plantilla con números que son de otro trabajador, mientras el usuario decide. */
    private byte[] plantillaConNombres;
    private List<CargaPlantillaNomina.NombreDistinto> nombresDistintos = new ArrayList<>();
    private List<RnGcTrabajadoresTbl> trabajadoresParaElegir = new ArrayList<>();
    /** Lo que se eligió no subir: filas del Excel (columna A) y números (listas K, P y U). */
    private final java.util.Set<Integer> filasOmitidas = new java.util.HashSet<>();
    private final java.util.Set<String> numerosOmitidos = new java.util.HashSet<>();
    private final List<String> avisosDecisiones = new ArrayList<>();
    private byte[] plantillaConNuevos;
    private List<CargaPlantillaNomina.TrabajadorNuevo> trabajadoresNuevos = new ArrayList<>();
    /** Da de alta a los trabajadores nuevos y recuerda con qué No. quedó cada uno. */
    @Inject
    private RnGcTrabajadoresTblController trabajadoresController;
    /** Filas que no se cargaron, o que se juntaron, en la última carga de la plantilla. */
    private List<String> avisosCarga = new ArrayList<>();

    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomNominasTblFacade ejbFacade;

    @EJB
    private RnGcNomPeriodicidadpagoTblFacade periodicidadPagoFacade;

    @EJB
    private RnGcNomNominasTblFacade nominaFacade;

    @EJB
    private RnGcNomTiponominaTblFacade tipoNominaFacade;

    @EJB
    private RnGcNomPeriodonominaTblFacade periodoNominaFacade;

    @EJB
    private RnGcNomSolicitudesTblFacade solicitudFacade;

    @EJB
    private RnGcNomSolicitudTrabajadorTblFacade soliTrabajadorFacade;

    @EJB
    private RnGcTrabajadoresTblFacade trabajadorFacade;

    @EJB
    private RnGcNomSolicitudesLineasTblFacade solicitudesLineasFacade;

    @EJB
    private RnGcNomPercepcionesTblFacade percepcionFacade;

    @EJB
    private RnGcNomDeduccionesTblFacade deduccionFacade;

    @EJB
    private RnGcNomTipoincapacidadTblFacade incapacidadFacade;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTipohorasTblFacade tipoHorasFacade;

    @EJB
    private RnGcNomTipootropagoTblFacade otroPagoFacade;

    @EJB
    private RnGcNomOrigenrecursoTblFacade origenRecursoFacade;
    /** Tipo de contrato del trabajador: decide si la plantilla necesita D2 (registro patronal). */
    @EJB
    private RnGcNomTipocontratoTblFacade tipoContratoFacade;

    @EJB
    private RnGcUsuariosTblFacade usuarioFacade;

    @Inject
    private RnGcNomSolicitudTrabajadorTblController rnGcNomSolicitudTrabajadorTblController;

    private List<RnGcNomNominasTbl> items = null;
    private RnGcNomNominasTbl selected;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private RnGcNomPeriodicidadpagoTbl periodicidadPago;
    private RnGcNomOrigenrecursoTbl origenRecurso;
    private RnGcNomTiponominaTbl tipoNomina;
    private RnGcNomPeriodonominaTbl periodoNomina;
    private RnGcNomSolicitudesTbl solicitud;
    private RnGcNomSolicitudTrabajadorTbl soliTrabajador;
    private RnGcTrabajadoresTbl trabajador;
    private List<RnGcNomSolicitudTrabajadorTbl> listaSoliTrabajadores;
    private RnGcNomSolicitudesLineasTbl solicitudesLineasPercepcion;
    private RnGcNomSolicitudesLineasTbl solicitudesLineasDeduccion;
    private RnGcNomPercepcionesTbl percepcion;
    private RnGcNomDeduccionesTbl deduccion;
    private StreamedContent downLoadFile;

    // Variables para duplicar nomina
    private String nombreDuplicado;
    private Date fechaInicioDuplicado;
    private Date fechaFinDuplicado;
    //
    private Date fechaInicioPago;
    private Date fechaFinPago;

    private List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudesTrabajador;

    // Getters y Setters
    public String getNombreDuplicado() {
        return nombreDuplicado;
    }

    public void setNombreDuplicado(String nombreDuplicado) {
        this.nombreDuplicado = nombreDuplicado;
    }

    public Date getFechaFinPago() {
        return fechaFinPago;
    }

    public void setFechaFinPago(Date fechaFinPago) {
        this.fechaFinPago = fechaFinPago;
    }

    public Date getFechaInicioPago() {
        return fechaInicioPago;
    }

    public void setFechaInicioPago(Date fechaInicioPago) {
        this.fechaInicioPago = fechaInicioPago;
    }

    public Date getFechaInicioDuplicado() {
        return fechaInicioDuplicado;
    }

    public void setFechaInicioDuplicado(Date fechaInicioDuplicado) {
        this.fechaInicioDuplicado = fechaInicioDuplicado;
    }

    public Date getFechaFinDuplicado() {
        return fechaFinDuplicado;
    }

    public void setFechaFinDuplicado(Date fechaFinDuplicado) {
        this.fechaFinDuplicado = fechaFinDuplicado;
    }

//
    public RnGcNomNominasTblController() {
    }

    public RnGcNomNominasTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcNomNominasTbl selected) {
        // Sin selección se limpian las fechas y se sale sin consultar el facade
        if (selected == null) {
            periodoNomina = null;
            setFechaInicioPago(null);
            setFechaFinPago(null);
            this.selected = null;
            return;
        }
        periodoNomina = null;
        periodoNomina = periodoNominaFacade.obtenerXNomina(selected);

        // Nómina sin periodo: se limpian las fechas en vez de dereferenciar null
        if (periodoNomina == null) {
            setFechaInicioPago(null);
            setFechaFinPago(null);
            this.selected = selected;
            return;
        }
        setFechaInicioPago(periodoNomina.getFechaInicio());
        setFechaFinPago(periodoNomina.getFechaFin());
        this.selected = selected;
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    protected void setEmbeddableKeys() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
    }

    private RnGcNomNominasTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcNomNominasTbl prepareCreate() {
        selected = new RnGcNomNominasTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomNominasTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public void update() {
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomNominasTblUpdated"));
    }

    public void destroy() {
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomNominasTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcNomNominasTbl> getItems() {
        if (usuarioFirmado.esAdministrador()) {
            items = getFacade().findAll();
        } else {
            items = getFacade().obtenerNominaCreadoPor(usuarioFirmado.obtenerIdUsuario());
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

    public RnGcNomNominasTbl getRnGcNomNominasTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcNomNominasTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcNomNominasTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcNomNominasTbl.class)
    public static class RnGcNomNominasTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcNomNominasTblController controller = (RnGcNomNominasTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcNomNominasTblController");
            return controller.getRnGcNomNominasTbl(getKey(value));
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
            if (object instanceof RnGcNomNominasTbl) {
                RnGcNomNominasTbl o = (RnGcNomNominasTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcNomNominasTbl.class.getName()});
                return null;
            }
        }

    }

    public List<RnGcNomNominasTbl> obtenerNominaCreadoPor() {
        List<RnGcNomNominasTbl> listaNominas = new ArrayList<>();
        if (usuarioFirmado.esAdministrador()) {
            listaNominas = getFacade().findAll();
        } else {
            listaNominas = getFacade().obtenerNominaCreadoPor(usuarioFirmado.obtenerIdUsuario());
        }
        return listaNominas;
    }

    public void guardarNombreNomina() {
        if (selected != null) {
            try {
                ejbFacade.edit(selected); // O el método que uses para actualizar
                JsfUtil.addSuccessMessage("Nombre de nómina actualizado.");
            } catch (Exception e) {
                JsfUtil.addErrorMessage("Error al actualizar el nombre de la nómina: " + e.getMessage());
            }
        } else {
            JsfUtil.addErrorMessage("No hay nómina seleccionada.");
        }
    }

    public void guardarFechasPagos() {
        if (selected != null) {
            try {
                // --- VALIDACIÓN DE FECHAS ---
                if (this.fechaInicioPago != null && this.fechaFinPago != null) {
                    if (this.fechaFinPago.before(this.fechaInicioPago)) {
                        JsfUtil.addErrorMessage("La Fecha Fin no puede ser menor que la Fecha Inicio.");
                        return; // Detenemos la ejecución aquí
                    }
                } else {
                    JsfUtil.addErrorMessage("Ambas fechas son obligatorias.");
                    return;
                }
                // ----------------------------

                periodoNomina = periodoNominaFacade.obtenerXNomina(selected);

                if (periodoNomina != null) {
                    periodoNomina.setFechaInicio(this.fechaInicioPago);
                    periodoNomina.setFechaFin(this.fechaFinPago);

                    if (this.fechaInicioPago != null) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTime(this.fechaInicioPago);

                        int anio = cal.get(Calendar.YEAR);
                        int mes = cal.get(Calendar.MONTH) + 1;

                        periodoNomina.setAnioPeriodo(String.valueOf(anio));
                        periodoNomina.setNumMesPeriodo(mes);
                    }

                    periodoNomina.setUltimaFechaActualizacion(new Date());

                    periodoNominaFacade.edit(periodoNomina);

                    // 🔥 OBTENER LA SOLICITUD (esto depende de tu modelo)
                    RnGcNomSolicitudesTbl solicitud = solicitudFacade.obtenerXNomina(selected.getId());
                    rnGcNomSolicitudTrabajadorTblController.setListaSolicitudesTrabajador(
                            soliTrabajadorFacade.obtenerXSolicitud(solicitud)
                    );

                    JsfUtil.addSuccessMessage("Fechas de pago actualizadas con éxito.");
                } else {
                    JsfUtil.addErrorMessage("No se encontró el registro de periodo para esta nómina.");
                }
            } catch (Exception e) {
                JsfUtil.addErrorMessage("Error al procesar la actualización: " + e.getMessage());
            }
        } else {
            JsfUtil.addErrorMessage("Debes seleccionar una nómina primero.");
        }
    }

    public boolean validarCurpUsuario() {
        try {
            RnGcUsuariosTbl usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            System.out.print("Obtener usuario");
            if (usuario != null && usuario.getRfc() != null && usuario.getRfc().length() == 13) {
                // Es persona física, se requiere CURP
                if (usuario.getCurp() == null || usuario.getCurp().trim().isEmpty()) {
                    FacesContext.getCurrentInstance().addMessage(null,
                            new FacesMessage(FacesMessage.SEVERITY_WARN,
                                    "Validación requerida",
                                    "El usuario con RFC de persona física necesita tener registrado el CURP."));
                    return false;
                }
            }
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Error en validación", e.getMessage()));
            return false;
        }
        return true;
    }

    public void inicializar() {
        selected = new RnGcNomNominasTbl();
        periodoNomina = new RnGcNomPeriodonominaTbl();
        solicitud = new RnGcNomSolicitudesTbl();
        periodicidadPago = new RnGcNomPeriodicidadpagoTbl();
        origenRecurso = new RnGcNomOrigenrecursoTbl();
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
        periodoNomina.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        periodoNomina.setFechaCreacion(new Date());
        periodoNomina.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        periodoNomina.setUltimaFechaActualizacion(new Date());
        solicitud.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        solicitud.setFechaCreacion(new Date());
        solicitud.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        solicitud.setUltimaFechaActualizacion(new Date());
    }

    public void inicializarSolTrabajador() {
        soliTrabajador = new RnGcNomSolicitudTrabajadorTbl();
        trabajador = new RnGcTrabajadoresTbl();
        soliTrabajador.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        soliTrabajador.setFechaCreacion(new Date());
        soliTrabajador.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        soliTrabajador.setUltimaFechaActualizacion(new Date());
    }

    public void inicializarSolicitudLinea() {
        solicitudesLineasPercepcion = new RnGcNomSolicitudesLineasTbl();
        solicitudesLineasDeduccion = new RnGcNomSolicitudesLineasTbl();
        solicitudesLineasPercepcion.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        solicitudesLineasPercepcion.setFechaCreacion(new Date());
        solicitudesLineasPercepcion.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        solicitudesLineasPercepcion.setUltimaFechaActualizacion(new Date());
        solicitudesLineasDeduccion.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        solicitudesLineasDeduccion.setFechaCreacion(new Date());
        solicitudesLineasDeduccion.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        solicitudesLineasDeduccion.setUltimaFechaActualizacion(new Date());
    }

    public void totalPercepcionDeduccion(List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudes) {
        for (RnGcNomSolicitudTrabajadorTbl soliTrabajador : listaSolicitudes) {
            System.out.print("Paso 1");
            List<RnGcNomSolicitudesLineasTbl> percepciones = solicitudesLineasFacade.obtenerPercepcionesConTipoRegistro(soliTrabajador.getId());
            List<RnGcNomSolicitudesLineasTbl> deducciones = solicitudesLineasFacade.obtenerDeduccionesConTipoRegistro(soliTrabajador.getId());
            List<RnGcNomSolicitudesLineasTbl> otrosPagos = solicitudesLineasFacade.obtenerOtrosPagosConTipoRegistro(soliTrabajador.getId());
            // Mismos totales que el XML; las incapacidades no suman.
            mx.com.rocketnegocios.util.TotalesReciboNomina.aplicar(soliTrabajador, percepciones, deducciones, otrosPagos);
            soliTrabajadorFacade.edit(soliTrabajador);
        }
    }

    public void PercepDeduc(FileUploadEvent event, List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudes) {
        PercepcionesDeducciones percepDeduc = new PercepcionesDeducciones();
        List<PercepcionesDeducciones> listaPercepDeduc = new ArrayList<>();
        System.out.println("----- Inicio PercepDeduc -----");
        try {
            XSSFWorkbook excel = new XSSFWorkbook(event.getFile().getInputstream());
            XSSFSheet sheet = excel.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();
            Row row;
            while (rowIterator.hasNext()) {
                row = rowIterator.next();
                Iterator<Cell> cellIterator = row.cellIterator();
                Cell cell;
                if (row.getRowNum() >= 14) {
                    percepDeduc = new PercepcionesDeducciones();
                    while (cellIterator.hasNext()) {
                        cell = cellIterator.next();
                        if (!cell.getStringCellValue().isEmpty()) {
                            if (cell.getColumnIndex() == 0) {
                                percepDeduc.setNoEmpleado(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 1) {
                                percepDeduc.setNombre(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 2) {
                                percepDeduc.setApPaterno(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 3) {
                                percepDeduc.setApMaterno(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 4) {
                                percepDeduc.setTipoPercepcion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 5) {
                                percepDeduc.setClavePercepcion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 6) {
                                percepDeduc.setConceptoPercepcion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 7) {
                                percepDeduc.setImporteGravado(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 8) {
                                percepDeduc.setImporteExcento(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 9) {
                                percepDeduc.setTipoDeduccion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 10) {
                                percepDeduc.setClaveDeduccion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 11) {
                                percepDeduc.setConceptoDeduccion(cell.getStringCellValue());
                            }
                            if (cell.getColumnIndex() == 12) {
                                percepDeduc.setImporte(cell.getStringCellValue());
                            }
                        }
                    }
                    if (percepDeduc.getNombre() != null) {
                        listaPercepDeduc.add(percepDeduc);
                    }
                }
            }
            System.out.println("----------size(): " + listaPercepDeduc.size() + " | listaSolicitudes: " + listaSolicitudes + "----------");
            for (PercepcionesDeducciones perceDeduc : listaPercepDeduc) {
                RnGcNomSolicitudesLineasTbl percepcionesAux = new RnGcNomSolicitudesLineasTbl();
                RnGcNomSolicitudesLineasTbl deduccionesAux = new RnGcNomSolicitudesLineasTbl();
                RnGcNomSolicitudTrabajadorTbl aux = new RnGcNomSolicitudTrabajadorTbl();
                RnGcNomPercepcionesTbl percepcionAux = new RnGcNomPercepcionesTbl();
                RnGcNomDeduccionesTbl deduccionAux = new RnGcNomDeduccionesTbl();
                for (RnGcNomSolicitudTrabajadorTbl solTrabajador : listaSolicitudes) {
                    if (solTrabajador.getTrabajadorId().getNombre().equals(perceDeduc.getNombre())
                            && solTrabajador.getTrabajadorId().getApPaterno().equals(perceDeduc.getApPaterno())) {
                        aux = solTrabajador;
                    }
                }
                System.out.println("---------- Percepcion ----------");
                percepcionesAux.setSolicitudTrabajadorId(aux.getId());
                percepcionAux = percepcionFacade.obtenerXClave(perceDeduc.getClavePercepcion());
                percepcionesAux.setPercepcionId(percepcionAux);
                percepcionesAux.setTotalGravado(new BigDecimal(perceDeduc.getImporteGravado()));
                percepcionesAux.setTotalExento(new BigDecimal(perceDeduc.getImporteExcento()));
                percepcionesAux.setTipoClave(perceDeduc.getTipoPercepcion());
                percepcionesAux.setTipoConcepto(perceDeduc.getConceptoPercepcion());
                percepcionesAux.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                percepcionesAux.setFechaCreacion(new Date());
                percepcionesAux.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                percepcionesAux.setUltimaFechaActualizacion(new Date());
                percepcionesAux = solicitudesLineasFacade.refreshFromDB(percepcionesAux);

                if (perceDeduc.getTipoDeduccion() != null) {
                    System.out.println("---------- Deduccion ----------");
                    deduccionesAux.setSolicitudTrabajadorId(aux.getId());
                    deduccionAux = deduccionFacade.obtenerXClave(perceDeduc.getClaveDeduccion());
                    deduccionesAux.setDeduccionId(deduccionAux);
                    deduccionesAux.setTotalGravado(new BigDecimal(perceDeduc.getImporte()));
                    deduccionesAux.setTipoClave(perceDeduc.getTipoDeduccion());
                    deduccionesAux.setTipoConcepto(perceDeduc.getConceptoDeduccion());
                    deduccionesAux.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                    deduccionesAux.setFechaCreacion(new Date());
                    deduccionesAux.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                    deduccionesAux.setUltimaFechaActualizacion(new Date());
                    deduccionesAux = solicitudesLineasFacade.refreshFromDB(deduccionesAux);
                }
            }
            totalPercepcionDeduccion(listaSolicitudes);
        } catch (Exception e) {
            e.getMessage();
        }
    }

    public void leerPlantilla(FileUploadEvent event) {
        trabajadoresController.olvidarNumerosAsignadosDesdeNomina();
        avisoNumerosAsignados = null;
        olvidarDecisiones();
        procesarPlantilla(event.getFile().getContents());
    }

    private void procesarPlantilla(byte[] archivo) {
        try {
            plantillaPendiente = null;
            repetidosPendientes = new ArrayList<>();
            plantillaConNuevos = null;
            trabajadoresNuevos = new ArrayList<>();

            // No. empleado que no están en Trabajadores: se ofrecen para alta antes de validar lo demás.
            List<CargaPlantillaNomina.TrabajadorNuevo> nuevos = nuevosDe(archivo);
            if (!nuevos.isEmpty()) {
                plantillaConNuevos = archivo;
                trabajadoresNuevos = nuevos;
                PrimeFaces.current().ajax().update("TrabajadoresNuevosForm");
                PrimeFaces.current().executeScript("PF('RnGcNominaTblDocDialog').hide(); PF('TrabajadoresNuevosDialog').show()");
                return;
            }

            // El No. empleado es de otra persona: el usuario decide antes de validar lo demás.
            List<CargaPlantillaNomina.NombreDistinto> distintos = CargaPlantillaNomina.nombresDistintos(filasDe(archivo),
                    numero -> consultasCarga().trabajador(numero));
            if (!distintos.isEmpty()) {
                plantillaConNombres = archivo;
                nombresDistintos = distintos;
                trabajadoresParaElegir = trabajadorFacade.trabajadoresCreadoPor(usuarioFirmado.obtenerIdUsuario());
                PrimeFaces.current().ajax().update("NombresDistintosForm");
                PrimeFaces.current().executeScript("PF('RnGcNominaTblDocDialog').hide(); PF('NombresDistintosDialog').show()");
                return;
            }

            // Validar el archivo Excel, si hay errores retorna la lista de errores
            List<String> errores = validarCampos(archivo);
            if (!errores.isEmpty()) {
                for (String err : errores) {
                    JsfUtil.addErrorMessage(err);
                }
                return; // Detener ejecución si hay errores
            }

            // Un trabajador en varias filas va en un solo recibo; si sus filas no dicen lo mismo,
            // el usuario decide si se carga así (con los datos de la primera fila) o corrige el Excel.
            List<CargaPlantillaNomina.Repetido> repetidos = repetidosDe(archivo);
            if (repetidos.stream().anyMatch(r -> !r.getDiferencias().isEmpty())) {
                plantillaPendiente = archivo;
                repetidosPendientes = repetidos;
                PrimeFaces.current().ajax().update("RepetidosPlantillaForm");
                PrimeFaces.current().executeScript("PF('RepetidosPlantillaDialog').show()");
                return;
            }
            cargarPlantilla(archivo, repetidos);
        } catch (Exception ex) {
            Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.SEVERE, "Error al leer la plantilla", ex);
            JsfUtil.addErrorMessage("Error al procesar plantilla: " + ex.getMessage());
        }
    }

    /** Aviso de «Volver a cargar», pendiente hasta que la nómina se guarde. */
    private String avisoNumerosAsignados;

    /** «Cargar así» en el aviso de trabajadores repetidos: carga la plantilla que quedó pendiente. */
    public void cargarPlantillaPendiente() {
        if (plantillaPendiente == null) {
            JsfUtil.addErrorMessage("No hay plantilla pendiente; vuelve a cargar el archivo.");
            return;
        }
        byte[] archivo = plantillaPendiente;
        List<CargaPlantillaNomina.Repetido> repetidos = repetidosPendientes;
        plantillaPendiente = null;
        repetidosPendientes = new ArrayList<>();
        try {
            cargarPlantilla(archivo, repetidos);
        } catch (Exception ex) {
            Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.SEVERE, "Error al cargar la plantilla", ex);
            JsfUtil.addErrorMessage("Error al procesar plantilla: " + ex.getMessage());
        }
    }

    /** «Corregir el Excel» en el aviso de trabajadores repetidos: no se carga nada. */
    public void cancelarPlantillaPendiente() {
        plantillaPendiente = null;
        repetidosPendientes = new ArrayList<>();
        JsfUtil.addSuccessMessage("No se cargó la nómina. Corrige el Excel y vuelve a cargarlo.");
    }

    /** Guarda la nómina y, si alguna fila no se cargó o se juntó, lo dice en una sola ventana. */
    private void cargarPlantilla(byte[] archivo, List<CargaPlantillaNomina.Repetido> repetidos) throws IOException {
        inicializar();
        avisosCarga = new ArrayList<>();
        avisosCarga.addAll(avisosDecisiones);
        for (CargaPlantillaNomina.Repetido r : repetidos) {
            avisosCarga.add(r.aviso());
        }
        guardarPlantilla(archivo);
        FacesMessage.Severity peor = FacesContext.getCurrentInstance().getMaximumSeverity();
        if (peor != null && peor.compareTo(FacesMessage.SEVERITY_ERROR) >= 0) {
            return; // el error ya está en pantalla; la ventana sigue abierta para cargar otro archivo
        }
        PrimeFaces.current().executeScript("PF('RnGcNominaTblDocDialog').hide()");
        if (avisoNumerosAsignados != null) {
            JsfUtil.addWarningMessage(avisoNumerosAsignados);
            avisoNumerosAsignados = null;
        }
        if (!avisosCarga.isEmpty()) {
            PrimeFaces.current().ajax().update("ResultadoCargaForm");
            PrimeFaces.current().executeScript("PF('ResultadoCargaDialog').show()");
        } else {
            JsfUtil.addSuccessMessage("Nómina «" + selected.getNombreNomina() + "» cargada.");
        }
    }

    /**
     * Consultas de una carga de plantilla: cada catálogo una vez por clave y los trabajadores de la cuenta
     * una vez. Viven en la petición (atributos de FacesContext), así que una carga nueva, o la que sigue a
     * dar de alta trabajadores, vuelve a consultar.
     */
    private final class ConsultasPlantilla {

        final ConsultasCarga.Memo<String, RnGcNomPercepcionesTbl> percepciones = new ConsultasCarga.Memo<>(percepcionFacade::obtenerXClave);
        final ConsultasCarga.Memo<String, RnGcNomDeduccionesTbl> deducciones = new ConsultasCarga.Memo<>(deduccionFacade::obtenerXClave);
        final ConsultasCarga.Memo<String, RnGcNomTipootropagoTbl> otrosPagos = new ConsultasCarga.Memo<>(otroPagoFacade::obtenerXClave);
        final ConsultasCarga.Memo<String, RnGcNomTipoincapacidadTbl> incapacidades = new ConsultasCarga.Memo<>(incapacidadFacade::obtenerXClave);
        final ConsultasCarga.Memo<Integer, RnGcNomTipocontratoTbl> contratos = new ConsultasCarga.Memo<>(tipoContratoFacade::obtenerXId);
        private java.util.Map<String, RnGcTrabajadoresTbl> trabajadores;

        RnGcTrabajadoresTbl trabajador(String numero) {
            if (trabajadores == null) {
                trabajadores = ConsultasCarga.porNumero(trabajadorFacade.trabajadoresCreadoPor(usuarioFirmado.obtenerIdUsuario()));
            }
            return ConsultasCarga.trabajador(trabajadores, numero);
        }
    }

    private ConsultasPlantilla consultasCarga() {
        java.util.Map<Object, Object> peticion = FacesContext.getCurrentInstance().getAttributes();
        ConsultasPlantilla c = (ConsultasPlantilla) peticion.get(ConsultasPlantilla.class);
        if (c == null) {
            c = new ConsultasPlantilla();
            peticion.put(ConsultasPlantilla.class, c);
        }
        return c;
    }

    /** Trabajadores que vienen en más de una fila de la plantilla (desde la fila 17, columna A). */
    private List<CargaPlantillaNomina.Repetido> repetidosDe(byte[] archivo) throws IOException {
        return CargaPlantillaNomina.repetidos(filasDe(archivo));
    }

    /** Filas de la columna A, sin las que se eligió no subir. */
    private List<CargaPlantillaNomina.FilaTrabajador> filasDe(byte[] archivo) throws IOException {
        List<CargaPlantillaNomina.FilaTrabajador> filas = new ArrayList<>();
        try (XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            XSSFSheet sheet = excel.getSheetAt(0);
            for (int fila = 16;; fila++) {
                Row row = sheet.getRow(fila);
                if (row == null || esCeldaVacia(row.getCell(0))) {
                    break;
                }
                if (filasOmitidas.contains(fila + 1)) {
                    continue;
                }
                filas.add(new CargaPlantillaNomina.FilaTrabajador(fila + 1, getValorCelda(row.getCell(0)),
                        getValorCelda(row.getCell(1)), getValorCelda(row.getCell(2)), getValorCelda(row.getCell(3)),
                        getValorCelda(row.getCell(9))));
            }
        }
        return filas;
    }

    /** «Continuar» en la ventana de números que son de otra persona: aplica lo elegido y sigue con la carga. */
    public void aplicarNombresDistintos() {
        if (plantillaConNombres == null) {
            JsfUtil.addErrorMessage("No hay plantilla pendiente; vuelve a cargar el archivo.");
            return;
        }
        boolean completo = true;
        for (CargaPlantillaNomina.NombreDistinto d : nombresDistintos) {
            String pendiente = d.pendiente();
            if (pendiente == null && CargaPlantillaNomina.NombreDistinto.OTRO_NUMERO.equals(d.getDecision())
                    && consultasCarga().trabajador(d.getOtroNumero().trim()) == null) {
                pendiente = "El No. empleado " + d.getOtroNumero().trim() + " no está en Trabajadores.";
            }
            if (pendiente != null) {
                JsfUtil.addErrorMessage(pendiente);
                completo = false;
            }
        }
        if (!completo) {
            return;
        }
        try {
            java.util.Set<Integer> omitir = new java.util.HashSet<>();
            for (CargaPlantillaNomina.NombreDistinto d : nombresDistintos) {
                if (CargaPlantillaNomina.NombreDistinto.NO_SUBIR.equals(d.getDecision())) {
                    omitir.addAll(d.getFilas());
                }
            }
            if (omitir.size() == filasDe(plantillaConNombres).size()) {
                JsfUtil.addErrorMessage("No quedaría ningún trabajador en la nómina. Corrige el Excel y vuelve a cargarlo.");
                return;
            }
            byte[] archivo = CargaPlantillaNomina.aplicarDecisiones(plantillaConNombres, nombresDistintos,
                    numero -> consultasCarga().trabajador(numero));
            filasOmitidas.addAll(omitir);
            for (CargaPlantillaNomina.NombreDistinto d : nombresDistintos) {
                if (CargaPlantillaNomina.NombreDistinto.NO_SUBIR.equals(d.getDecision()) && d.isUnicoConEseNumero()) {
                    numerosOmitidos.add(d.getNumero());
                }
                avisosDecisiones.add(d.aviso());
            }
            plantillaConNombres = null;
            nombresDistintos = new ArrayList<>();
            PrimeFaces.current().executeScript("PF('NombresDistintosDialog').hide()");
            procesarPlantilla(archivo);
        } catch (IOException ex) {
            Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.SEVERE, "No se pudo aplicar lo elegido a la plantilla", ex);
            JsfUtil.addErrorMessage("No se pudo usar la plantilla; vuelve a cargar el archivo.");
        }
    }

    /** «Cancelar» en la ventana de números que son de otra persona: no se carga nada. */
    public void cancelarNombresDistintos() {
        olvidarDecisiones();
        trabajadoresController.olvidarNumerosAsignadosDesdeNomina();
        JsfUtil.addSuccessMessage("No se cargó la nómina. Corrige el Excel y vuelve a cargarlo.");
    }

    private void olvidarDecisiones() {
        plantillaConNombres = null;
        nombresDistintos = new ArrayList<>();
        filasOmitidas.clear();
        numerosOmitidos.clear();
        avisosDecisiones.clear();
    }

    /** Si la fila, o el número en las listas de deducciones, otros pagos e incapacidades, se eligió no subir. */
    private boolean omitida(Row row, int columna) {
        return columna == 0 ? filasOmitidas.contains(row.getRowNum() + 1)
                : numerosOmitidos.contains(CargaPlantillaNomina.numeroEmpleado(getValorCelda(row.getCell(columna))));
    }

    /** Personas de la plantilla con el número de otro; si ya se dieron de alta, llevan su número nuevo. */
    public List<CargaPlantillaNomina.NombreDistinto> getNombresDistintos() {
        for (CargaPlantillaNomina.NombreDistinto d : nombresDistintos) {
            String asignado = numeroAsignado(d.getClave());
            if (asignado != null) {
                d.setDecision(CargaPlantillaNomina.NombreDistinto.OTRO_NUMERO);
                d.setOtroNumero(asignado);
            }
        }
        return nombresDistintos;
    }

    public List<RnGcTrabajadoresTbl> getTrabajadoresParaElegir() {
        return trabajadoresParaElegir;
    }

    /**
     * No. empleado de la plantilla (columna A del recibo y las listas de deducciones, otros pagos e
     * incapacidades: K, P y U) que no están en Trabajadores de la cuenta.
     */
    private List<CargaPlantillaNomina.TrabajadorNuevo> nuevosDe(byte[] archivo) throws IOException {
        List<CargaPlantillaNomina.FilaTrabajador> filas = new ArrayList<>();
        try (XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            XSSFSheet sheet = excel.getSheetAt(0);
            for (int columna : new int[]{0, 10, 15, 20}) {
                for (int fila = 16;; fila++) {
                    Row row = sheet.getRow(fila);
                    if (row == null || esCeldaVacia(row.getCell(columna))) {
                        break;
                    }
                    boolean recibo = columna == 0;
                    filas.add(new CargaPlantillaNomina.FilaTrabajador(fila + 1, CellReference.convertNumToColString(columna),
                            getValorCelda(row.getCell(columna)),
                            recibo ? getValorCelda(row.getCell(1)) : null, recibo ? getValorCelda(row.getCell(2)) : null,
                            recibo ? getValorCelda(row.getCell(3)) : null, null));
                }
            }
        }
        return CargaPlantillaNomina.nuevos(filas, numero -> consultasCarga().trabajador(numero) != null);
    }

    public List<CargaPlantillaNomina.TrabajadorNuevo> getTrabajadoresNuevos() {
        return trabajadoresNuevos;
    }

    /** Si el No. empleado de la plantilla ya se dio de alta desde la ventana de trabajadores nuevos. */
    public boolean estaDadoDeAlta(String numero) {
        return numeroAsignado(numero) != null
                || trabajadorFacade.obtenerPorNoTrabajador(numero, usuarioFirmado.obtenerIdUsuario()) != null;
    }

    /** No. con que se dio de alta el No. {@code numero} del Excel; {@code null} si no se ha dado de alta. */
    public String numeroAsignado(String numero) {
        return trabajadoresController.getNumerosAsignadosDesdeNomina().get(numero);
    }

    /**
     * «Volver a cargar»: procesa otra vez la plantilla que tenía trabajadores nuevos, sin elegirla de
     * nuevo, con el No. que se asignó a cada uno en lugar del que traía el Excel.
     */
    public void volverACargarPlantilla() {
        if (plantillaConNuevos == null) {
            JsfUtil.addErrorMessage("No hay plantilla pendiente; vuelve a cargar el archivo.");
            return;
        }
        avisoNumerosAsignados = null;
        java.util.Map<String, String> asignados = new java.util.LinkedHashMap<>(trabajadoresController.getNumerosAsignadosDesdeNomina());
        byte[] archivo = plantillaConNuevos;
        if (!asignados.isEmpty()) {
            try {
                archivo = CargaPlantillaNomina.renumerar(archivo, asignados);
            } catch (IOException ex) {
                Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.SEVERE, "No se pudo cambiar el No. empleado", ex);
                JsfUtil.addErrorMessage("No se pudo usar el No. asignado en la plantilla; vuelve a cargar el archivo.");
                return;
            }
            StringBuilder cambios = new StringBuilder();
            for (java.util.Map.Entry<String, String> e : asignados.entrySet()) {
                cambios.append(cambios.length() == 0 ? "" : ", ").append(e.getKey()).append(" → ").append(e.getValue());
            }
            avisoNumerosAsignados = "Se cargó con el No. empleado asignado. Corrige tu Excel para la próxima nómina: " + cambios + ".";
        }
        procesarPlantilla(archivo);
    }

    /** «Cancelar» en la ventana de trabajadores nuevos: no se carga nada. */
    public void cancelarTrabajadoresNuevos() {
        plantillaConNuevos = null;
        trabajadoresNuevos = new ArrayList<>();
        trabajadoresController.olvidarNumerosAsignadosDesdeNomina();
        JsfUtil.addSuccessMessage("No se cargó la nómina. Da de alta a los trabajadores y vuelve a cargar el Excel.");
    }

    public List<CargaPlantillaNomina.Repetido> getRepetidosPendientes() {
        return repetidosPendientes;
    }

    public List<String> getAvisosCarga() {
        return avisosCarga;
    }

    public void PercepDeducNewVersion(byte[] archivo, List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudes) {
        System.out.println("----- Inicio PercepDeduc -----");
        try {
            XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo));
            XSSFSheet sheet = excel.getSheetAt(0);

            // Procesar percepciones y deducciones
            for (int fila = 16; fila <= sheet.getLastRowNum(); fila++) {
                Row row = sheet.getRow(fila);
                if (row == null || esCeldaVacia(row.getCell(0)) || omitida(row, 0)) {
                    continue; // Saltar filas vacías
                }

                String noEmpleado = CargaPlantillaNomina.numeroEmpleado(getValorCelda(row.getCell(0)));
                System.out.println("No de trabajador en la " + (fila + 1) + ": " + noEmpleado);
                RnGcNomSolicitudTrabajadorTbl trabajadorSol = listaSolicitudes.stream()
                        .filter(t -> t.getTrabajadorId().getNoTrabajador().equalsIgnoreCase(noEmpleado))
                        .findFirst()
                        .orElse(null);

                if (trabajadorSol == null) {
                    avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la percepción; el No. empleado " + noEmpleado + " no tiene recibo en esta nómina.");
                    continue;
                }

                // === PERCEPCIÓN ===
                String claveExtraida = getValorCelda(row.getCell(5)).trim();
                // Extraer el primer número antes del " - "
                String[] partes = claveExtraida.split(" - ");
                String clavePercepcionRaw = partes[0].trim(); // "1"

                String clavePercepcion;

                if (clavePercepcionRaw.matches("\\d+(\\.0+)?")) {
                    // Si es un número como 3 o 3.0 o 003.00
                    Double valor = Double.parseDouble(clavePercepcionRaw);
                    clavePercepcion = String.format("%03d", valor.intValue());
                } else {
                    // Si es un código alfanumérico u otra cosa
                    clavePercepcion = clavePercepcionRaw;
                }

                System.out.println("✅ Percepción clave : " + clavePercepcion);
                if (!clavePercepcion.isEmpty()) {
                    try {
                        RnGcNomPercepcionesTbl percepcionAux = consultasCarga().percepciones.get(clavePercepcion);

                        if (percepcionAux != null) {
                            System.out.println("✅ Percepción encontrada: " + percepcionAux);
                        } else {
                            System.out.println("⚠️ No se encontró percepción con clave: " + clavePercepcion);
                        }
                        RnGcNomSolicitudesLineasTbl percepcionLinea = new RnGcNomSolicitudesLineasTbl();

                        percepcionLinea.setSolicitudTrabajadorId(trabajadorSol.getId());
                        percepcionLinea.setPercepcionId(percepcionAux);
                        percepcionLinea.setTotalGravado(new BigDecimal(getValorCelda(row.getCell(7))));
                        percepcionLinea.setTotalExento(new BigDecimal(getValorCelda(row.getCell(8))));
                        percepcionLinea.setTipoClave(clavePercepcion);
                        percepcionLinea.setTipoConcepto(getValorCelda(row.getCell(6)));
                        percepcionLinea.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                        percepcionLinea.setFechaCreacion(new Date());
                        percepcionLinea.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                        percepcionLinea.setUltimaFechaActualizacion(new Date());
                        percepcionLinea.setTipoRegistro("PERCEPCION");
                        String tipoHoras = HorasExtraNomina.claveTipo(getValorCelda(row.getCell(HorasExtraNomina.COLUMNA_TIPO)));
                        if (HorasExtraNomina.PERCEPCION.equals(clavePercepcion) && tipoHoras != null) {
                            percepcionLinea.setDiasHorasExtra(HorasExtraNomina.dias(getValorCelda(row.getCell(HorasExtraNomina.COLUMNA_DIAS))));
                            percepcionLinea.setTipoHorasId(tipoHorasFacade.obtenerXClave(tipoHoras));
                            percepcionLinea.setHorasExtra(HorasExtraNomina.horas(getValorCelda(row.getCell(HorasExtraNomina.COLUMNA_HORAS))));
                        }

                        solicitudesLineasFacade.refreshFromDB(percepcionLinea);
                        System.out.println("✅ Percepción guardada para No. de trabajador" + noEmpleado);
                    } catch (Exception e) {
                        avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la percepción (" + e.getMessage() + ").");
                    }
                }
            }

            for (int fila = 16; fila <= sheet.getLastRowNum(); fila++) {
                System.out.print("Paso deducciones");
                Row row = sheet.getRow(fila);
                if (row == null || esCeldaVacia(row.getCell(10)) || omitida(row, 10)) {
                    continue; // Saltar filas vacías
                }

                // Obtenemos el valor de la celda como texto
                String noEmpleadoRaw = getValorCelda(row.getCell(10));

// Convertimos a entero si es numérico con .0
                String noEmpleado;
                try {
                    double valor = Double.parseDouble(noEmpleadoRaw);
                    noEmpleado = String.valueOf((int) valor);
                } catch (NumberFormatException e) {
                    noEmpleado = noEmpleadoRaw.trim(); // Si no es número, lo usamos tal cual
                }

// Hacemos final para usar en el lambda
                final String noEmpleadoFinal = noEmpleado;

                System.out.println("No de trabajador en la fila " + (fila + 1) + ": " + noEmpleadoFinal);

                RnGcNomSolicitudTrabajadorTbl trabajadorSol = listaSolicitudes.stream()
                        .filter(t -> t.getTrabajadorId().getNoTrabajador().equalsIgnoreCase(noEmpleadoFinal))
                        .findFirst()
                        .orElse(null);

                if (trabajadorSol == null) {
                    avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la deducción; el No. empleado " + noEmpleado + " no tiene recibo en esta nómina.");
                    continue;
                }

                // === DEDUCCIÓN NORMAL ===
                String claveExtraida = getValorCelda(row.getCell(11)).trim();
                // Extraer el primer número antes del " - "
                String[] partes = claveExtraida.split(" - ");
                String claveDeduccionRaw = partes[0].trim(); // "1"
                String claveDeduccion;

                if (claveDeduccionRaw.matches("\\d+(\\.0+)?")) {
                    // Si es un número como 3 o 3.0 o 003.00
                    Double valor = Double.parseDouble(claveDeduccionRaw);
                    claveDeduccion = String.format("%03d", valor.intValue());
                } else {
                    // Si es un código alfanumérico u otra cosa
                    claveDeduccion = claveDeduccionRaw;
                }

                System.out.println("✅ Deducción clave : " + claveDeduccion);
                if (!claveDeduccion.isEmpty()) {
                    try {
                        RnGcNomDeduccionesTbl deduccionAux = consultasCarga().deducciones.get(claveDeduccion);
                        RnGcNomSolicitudesLineasTbl deduccionLinea = new RnGcNomSolicitudesLineasTbl();

                        deduccionLinea.setSolicitudTrabajadorId(trabajadorSol.getId());
                        deduccionLinea.setDeduccionId(deduccionAux);
                        deduccionLinea.setTotalGravado(new BigDecimal(getValorCelda(row.getCell(13))));
                        deduccionLinea.setTipoConcepto(getValorCelda(row.getCell(12)));
                        deduccionLinea.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                        deduccionLinea.setFechaCreacion(new Date());
                        deduccionLinea.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                        deduccionLinea.setUltimaFechaActualizacion(new Date());
                        deduccionLinea.setTipoRegistro("DEDUCCION");

                        solicitudesLineasFacade.refreshFromDB(deduccionLinea);
                        System.out.println("✅ Deducción guardada para No. de trabajador" + noEmpleado);
                    } catch (Exception e) {
                        avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la deducción (" + e.getMessage() + ").");
                    }
                }
            }

            // Procesar otros pagos
            for (int fila = 16; fila <= sheet.getLastRowNum(); fila++) {
                Row row = sheet.getRow(fila);
                if (row == null || esCeldaVacia(row.getCell(15)) || omitida(row, 15)) {
                    continue; // Saltar filas vacías
                }

                String noEmpleado = CargaPlantillaNomina.numeroEmpleado(getValorCelda(row.getCell(15)));
                System.out.println("No de trabajador en la " + (fila + 1) + ": " + noEmpleado);
                RnGcNomSolicitudTrabajadorTbl trabajadorSol = listaSolicitudes.stream()
                        .filter(t -> t.getTrabajadorId().getNoTrabajador().equalsIgnoreCase(noEmpleado))
                        .findFirst()
                        .orElse(null);

                if (trabajadorSol == null) {
                    avisosCarga.add("Fila " + (fila + 1) + ": no se cargó el otro pago; el No. empleado " + noEmpleado + " no tiene recibo en esta nómina.");
                    continue;
                }

                // === OTROS PAGOS (P-S / columnas 15-18) ===
                if (!esCeldaVacia(row.getCell(15))) {
                    try {

                        String claveExtraida = getValorCelda(row.getCell(16)).trim();
                        // Extraer el primer número antes del " - "
                        String[] partes = claveExtraida.split(" - ");
                        String claveOtroPagoRaw = partes[0].trim(); // "1"
                        String claveOtroPago;

                        if (claveOtroPagoRaw.matches("\\d+(\\.0+)?")) {
                            // Si es un número como 3 o 3.0 o 003.00
                            Double valor = Double.parseDouble(claveOtroPagoRaw);
                            claveOtroPago = String.format("%03d", valor.intValue());
                        } else {
                            // Si es un código alfanumérico u otra cosa
                            claveOtroPago = claveOtroPagoRaw;
                        }

                        System.out.println("✅ Otros Pagos clave : " + claveOtroPago);
                        if (!claveOtroPago.isEmpty()) {
                            //RnGcNomDeduccionesTbl otrosPagos = deduccionFacade.obtenerXClave(claveDeduccionAdicional);
                            RnGcNomTipootropagoTbl otrosPagos = consultasCarga().otrosPagos.get(claveOtroPago);
                            RnGcNomSolicitudesLineasTbl deduccionLineaExtra = new RnGcNomSolicitudesLineasTbl();

                            deduccionLineaExtra.setSolicitudTrabajadorId(trabajadorSol.getId());
                            deduccionLineaExtra.setTipoOtroPagoId(otrosPagos);
                            deduccionLineaExtra.setTotalGravado(new BigDecimal(getValorCelda(row.getCell(18))));
                            deduccionLineaExtra.setTipoConcepto(getValorCelda(row.getCell(17)));
                            deduccionLineaExtra.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                            deduccionLineaExtra.setFechaCreacion(new Date());
                            deduccionLineaExtra.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            deduccionLineaExtra.setUltimaFechaActualizacion(new Date());
                            deduccionLineaExtra.setTipoRegistro("OTROS PAGOS");

                            solicitudesLineasFacade.refreshFromDB(deduccionLineaExtra);
                            System.out.println("✅ Otro Pago guardada para No. de trabajador: " + noEmpleado);
                        }
                    } catch (Exception e) {
                        avisosCarga.add("Fila " + (fila + 1) + ": no se cargó el otro pago (" + e.getMessage() + ").");
                    }
                }
            }

            // Procesar incapacidad
            for (int fila = 16; fila <= sheet.getLastRowNum(); fila++) {
                Row row = sheet.getRow(fila);
                if (row == null || esCeldaVacia(row.getCell(20)) || omitida(row, 20)) {
                    continue; // Saltar filas vacías
                }

                String noEmpleado = CargaPlantillaNomina.numeroEmpleado(getValorCelda(row.getCell(20)));
                System.out.println("No de trabajador en la " + (fila + 1) + ": " + noEmpleado);
                RnGcNomSolicitudTrabajadorTbl trabajadorSol = listaSolicitudes.stream()
                        .filter(t -> t.getTrabajadorId().getNoTrabajador().equalsIgnoreCase(noEmpleado))
                        .findFirst()
                        .orElse(null);

                if (trabajadorSol == null) {
                    avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la incapacidad; el No. empleado " + noEmpleado + " no tiene recibo en esta nómina.");
                    continue;
                }
                // === TIPO DE INCAPACIDAD (U-X / columnas 20-23) ===
                if (!esCeldaVacia(row.getCell(20))) {
                    try {

                        String claveExtraida = getValorCelda(row.getCell(22)).trim();
                        // Extraer el primer número antes del " - "
                        String[] partes = claveExtraida.split(" - ");
                        String claveTipoIncapacidadRaw = partes[0].trim(); // "1"
                        String claveTipoIncapacidad;

                        if (claveTipoIncapacidadRaw.matches("\\d+(\\.0+)?")) {
                            // Si es un número como 3 o 3.0 o 003.00
                            Double valor = Double.parseDouble(claveTipoIncapacidadRaw);
                            claveTipoIncapacidad = String.format("%02d", valor.intValue());
                        } else {
                            // Si es un código alfanumérico u otra cosa
                            claveTipoIncapacidad = claveTipoIncapacidadRaw;
                        }

                        System.out.println("✅ Incapacidad clave : " + claveTipoIncapacidad);
                        if (!claveTipoIncapacidad.isEmpty()) {
                            RnGcNomTipoincapacidadTbl tipoIncapacidad = consultasCarga().incapacidades.get(claveTipoIncapacidad);
                            RnGcNomSolicitudesLineasTbl tipoIncapacidadExtra = new RnGcNomSolicitudesLineasTbl();

                            tipoIncapacidadExtra.setSolicitudTrabajadorId(trabajadorSol.getId());
                            tipoIncapacidadExtra.setTipoIncapacidadId(tipoIncapacidad);
                            tipoIncapacidadExtra.setTotalGravado(new BigDecimal(getValorCelda(row.getCell(23))));
                            String valorCelda = getValorCelda(row.getCell(21));
                            if (valorCelda != null && !valorCelda.trim().isEmpty()) {
                                try {
                                    // Convertimos a double primero
                                    double valorDouble = Double.parseDouble(valorCelda.trim());
                                    // Luego a entero
                                    tipoIncapacidadExtra.setDiasIncapacidad((int) valorDouble);
                                } catch (NumberFormatException e) {
                                    System.out.println("❌ Error al convertir a entero: " + valorCelda);
                                    tipoIncapacidadExtra.setDiasIncapacidad(0); // o maneja como prefieras
                                }
                            }
                            tipoIncapacidadExtra.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                            tipoIncapacidadExtra.setFechaCreacion(new Date());
                            tipoIncapacidadExtra.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            tipoIncapacidadExtra.setUltimaFechaActualizacion(new Date());
                            tipoIncapacidadExtra.setTipoRegistro("INCAPACIDAD");

                            solicitudesLineasFacade.refreshFromDB(tipoIncapacidadExtra);
                            System.out.println("✅ Incapacidad guardada para No. de trabajador" + noEmpleado);
                        }
                    } catch (Exception e) {
                        avisosCarga.add("Fila " + (fila + 1) + ": no se cargó la incapacidad (" + e.getMessage() + ").");
                    }
                }
            }

            totalPercepcionDeduccion(listaSolicitudes);

        } catch (Exception e) {
            avisosCarga.add("No se cargaron los conceptos: " + e.getMessage());
        }
    }

    private void guardarPlantilla(byte[] archivo) {
        try {
            XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo));
            XSSFSheet sheet = excel.getSheetAt(0);
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            Calendar fechaActual = Calendar.getInstance();

            // Obtener datos generales de encabezado
            Row row;
            Date fechaPago = null;
            for (int fila = 1; fila <= 11; fila++) {
                row = sheet.getRow(fila);
                if (row != null) {
                    Cell cell = row.getCell(3);
                    if (cell != null && !esCeldaVacia(cell)) {
                        switch (fila) {
                            case 1: // D2
                                // // El RFC patronal podría estar aquí, pero no lo estás usando
                                //solicitud.setRegistroPatronal(cell.getStringCellValue());
                                solicitud.setRfc(cell.getStringCellValue());
                                break;
                            case 2: // D3
                                solicitud.setRegistroPatronal(cell.getStringCellValue());
                                break;
                            case 3: // D4
                                String nombreNomina = cell.getStringCellValue();
                                selected.setNombreNomina(nombreNomina);
                                //periodoNomina.setNombrePeriodo(nombreNomina);
                                solicitud.setNombreSolicitud(nombreNomina);
                                break;
                            case 5: // D6
                                tipoNomina = tipoNominaFacade.obtenerXDescripcion(cell.getStringCellValue());
                                selected.setTipoNominaId(tipoNomina);
                                break;
                            case 6: // 7

                                fechaPago = fechaDeCelda(cell, sdf);
                                break;
                            case 7: // D8

                                String valorFechaInicial = obtenerValorCeldaComoTexto(cell);
                                System.out.println("📅 Fecha leída de celda: " + valorFechaInicial);

                                periodoNomina.setFechaInicio(fechaDeCelda(cell, sdf));
                                break;
                            case 8: // D9
                                String valorFechaFinal = obtenerValorCeldaComoTexto(cell);
                                System.out.println("📅 Fecha leída de celda: " + valorFechaFinal);

                                periodoNomina.setFechaFin(fechaDeCelda(cell, sdf));
                                break;
                            case 9: // D10
                                // Días pagados ya se calculan después con fechas, puedes usar si lo necesitas
                                break;
                            case 10: // D11
                                periodicidadPago = periodicidadPagoFacade.obtenerXDescripcion(cell.getStringCellValue());
                                // Imprimir información del objeto obtenido
                                if (periodicidadPago != null) {
                                    System.out.println("✅ PeriodicidadPago encontrada:");
                                    System.out.println(" - ID: " + periodicidadPago.getId());
                                    System.out.println(" - Descripción: " + periodicidadPago.getDescripcion()); // ajusta según tu entidad
                                } else {
                                    System.out.println("⚠️ No se encontró ninguna periodicidadPago con descripción: " + cell.getStringCellValue());
                                }

                                selected.setPeriodicidadPagoId(periodicidadPago);
                                break;
                            case 11: // D12: solo la cuenta de gobierno (SNCF) guarda el origen del recurso
                                RnGcUsuariosTbl cuentaD12 = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
                                if (cuentaD12 != null && cuentaD12.esNominaGobierno()) {
                                    origenRecurso = origenRecursoFacade.obtenerXDescripcion(obtenerValorCeldaComoTexto(cell).trim());
                                    selected.setOrigenRecursoId(origenRecurso);
                                }
                                break;
                        }
                    }
                }
            }

            // Guardar Nomina, Periodo y Solicitud
            selected.setEsConfidencial("S");
            selected.setPatronId(usuarioFirmado.obtenerIdUsuario());
            selected = getFacade().refreshFromDB(selected);

            // Verificar si fue persistido correctamente
            if (selected != null && selected.getId() != null) {
                System.out.println("✅ Nómina guardada correctamente. ID: " + selected.getId());
            } else {
                System.out.println("⚠️ Nómina no fue guardada correctamente o el ID es nulo.");
            }

            System.out.println("Generando periodo");

            String nombrePeriodo = nombrePeriodo(periodoNomina.getFechaInicio(), periodoNomina.getFechaFin());
            System.out.println("Nombre del período generado: " + nombrePeriodo);
            periodoNomina.setNombrePeriodo(nombrePeriodo);

            periodoNomina.setAnioPeriodo(String.valueOf(fechaActual.get(Calendar.YEAR)));
            periodoNomina.setNumMesPeriodo(fechaActual.get(Calendar.MONTH) + 1);
            System.out.println("📅 Año del periodo asignado: " + periodoNomina.getAnioPeriodo());
            System.out.println("📆 Mes del periodo asignado: " + periodoNomina.getNumMesPeriodo());
            periodoNomina.setEstatus("A");
            periodoNomina.setNominaId(selected);
            periodoNomina = periodoNominaFacade.refreshFromDB(periodoNomina);

            if (periodoNomina != null && periodoNomina.getId() != null) {
                System.out.println("✅ Periodo de nómina guardado correctamente. ID: " + periodoNomina.getId());
                System.out.println("🗓️ Fechas del periodo: " + periodoNomina.getFechaInicio() + " al " + periodoNomina.getFechaFin());
                System.out.println("📅 Año: " + periodoNomina.getAnioPeriodo() + ", Mes: " + periodoNomina.getNumMesPeriodo());
            } else {
                System.out.println("❌ Error: No se guardó el periodo de nómina correctamente.");
            }

            solicitud.setPatronId(usuarioFirmado.obtenerIdUsuario());
            solicitud.setEstatus("A");
            solicitud.setNominaId(selected.getId());
            solicitud.setPeriodoNominaId(periodoNomina);

            solicitud.setRegistroPatronal(solicitud.getRegistroPatronal());
            solicitud.setNombreSolicitud(nombrePeriodo);

            solicitud = solicitudFacade.refreshFromDB(solicitud);

            if (solicitud != null && solicitud.getId() != null) {
                System.out.println("✅ Solicitud guardada correctamente. ID: " + solicitud.getId());
                System.out.println("🔗 Asociada a nómina ID: " + solicitud.getNominaId());
                System.out.println("📅 Periodo asociado ID: " + (solicitud.getPeriodoNominaId() != null ? solicitud.getPeriodoNominaId().getId() : "N/A"));
            } else {
                System.out.println("❌ Error: No se guardó la solicitud correctamente.");
            }

            // Leer y guardar trabajadores desde fila 17
            int filaActual = 16;
            listaSoliTrabajadores = new ArrayList<>();
            Long diasPagados = ((periodoNomina.getFechaFin().getTime() - periodoNomina.getFechaInicio().getTime()) / (60 * 60 * 24 * 1000)) + 1;

            // Un recibo por trabajador: si viene en varias filas, las demás solo suman sus conceptos.
            java.util.Set<String> conRecibo = new java.util.HashSet<>();
            while (true) {
                Row fila = sheet.getRow(filaActual);
                if (fila == null || esCeldaVacia(fila.getCell(0))) {
                    break;
                }
                if (omitida(fila, 0)) {
                    filaActual++;
                    continue;
                }

                String noTrabajador = CargaPlantillaNomina.numeroEmpleado(getValorCelda(fila.getCell(0)));
                try {
                    if (conRecibo.add(noTrabajador)) {
                        inicializarSolTrabajador();
                        trabajador = consultasCarga().trabajador(noTrabajador);
                        if (trabajador == null) {
                            avisosCarga.add("Fila " + (filaActual + 1) + ": el No. empleado " + noTrabajador + " no existe; no se le hizo recibo.");
                        } else {
                            CargaPlantillaNomina.llenarRecibo(soliTrabajador, trabajador, solicitud, diasPagados.intValue(), fechaPago);
                            // Columna J: monto del recurso propio (gobierno con ingresos mixtos; ya validado).
                            Cell celdaMonto = fila.getCell(9);
                            soliTrabajador.setMontoRecursoPropio(esCeldaVacia(celdaMonto) || selected.getOrigenRecursoId() == null ? null
                                    : new BigDecimal(obtenerValorCeldaComoTexto(celdaMonto).trim()));
                            soliTrabajador = soliTrabajadorFacade.refreshFromDB(soliTrabajador);
                            listaSoliTrabajadores.add(soliTrabajador);
                        }
                    }
                } catch (Exception e) {
                    Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.WARNING, "Fila " + (filaActual + 1), e);
                    avisosCarga.add("Fila " + (filaActual + 1) + ": no se le hizo recibo al No. empleado " + noTrabajador + " (" + e.getMessage() + ").");
                }
                filaActual++;
            }

            // Procesar percepciones y deducciones
            PercepDeducNewVersion(archivo, listaSoliTrabajadores);

            System.out.println("Nomina: " + selected.getId() + " | Periodo: " + periodoNomina.getId() + " | Solicitud: " + solicitud.getId());

        } catch (Exception ex) {
            Logger.getLogger(RnGcNomNominasTblController.class.getName()).log(Level.SEVERE, "Error al cargar la plantilla", ex);
            JsfUtil.addErrorMessage("Error al procesar plantilla: " + ex.getMessage()
                    + (selected != null && selected.getId() != null
                    ? " La nómina «" + selected.getNombreNomina() + "» quedó incompleta: no la timbre; corrija el dato y vuelva a cargar el archivo." : ""));
        }
    }

    private String obtenerClaveFormateada(Cell cell, int largo) {
        String clave = "";
        if (cell.getCellType() == Cell.CELL_TYPE_NUMERIC) {
            int claveNum = (int) cell.getNumericCellValue();
            clave = String.format("%0" + largo + "d", claveNum);
        } else {
            clave = cell.getStringCellValue().trim();
            if (clave.matches("\\d+")) {
                clave = String.format("%0" + largo + "d", Integer.parseInt(clave));
            }
        }
        return clave;
    }

    private List<String> validarCampos(byte[] archivo) {

        Integer usuarioId = usuarioFirmado.obtenerIdUsuario();
        List<String> errores = new ArrayList<>();
        try {
            XSSFWorkbook excel = new XSSFWorkbook(new ByteArrayInputStream(archivo));
            XSSFSheet sheet = excel.getSheetAt(0);

            // 1. VALIDAR ENCABEZADO (D3, D4, D6, D7, D8, D9, D10, D11). D2 se revisa por trabajador:
            // solo los de sueldos (TipoContrato 01 a 08) llevan registro patronal (NOM42 y NOM43).
            int[] filasCabecera = {2, 3, 5, 6, 7, 8, 9, 10}; // índice base 0
            for (int fila : filasCabecera) {
                Row row = sheet.getRow(fila);
                Cell cell = (row != null) ? row.getCell(3) : null;
                if (cell == null || cell.toString().trim().isEmpty()) {
                    errores.add("La celda D" + (fila + 1) + " no debe estar vacía.");
                }

                // Validar que D7, D8, D9 sean fechas
                if (fila == 6 || fila == 7 || fila == 8) {
                    if (!esFecha(cell)) {
                        errores.add("La celda D" + (fila + 1) + " debe contener una fecha.");
                        System.out.println("Valor en D" + (fila + 1) + ": " + obtenerValorCeldaComoTexto(cell));
                    }
                }
            }

            // CTR-15.5: D2 es el registro patronal del IMSS (sale como RegistroPatronal), no el RFC
            Row filaRegistroPatronal = sheet.getRow(1);
            Cell celdaRegistroPatronal = filaRegistroPatronal != null ? filaRegistroPatronal.getCell(3) : null;
            if (!esCeldaVacia(celdaRegistroPatronal) && ReglasNomina.pareceRfc(obtenerValorCeldaComoTexto(celdaRegistroPatronal))) {
                errores.add("La celda D2 debe tener el registro patronal del IMSS (por ejemplo F1318728103), no el RFC.");
            }

            // Validar que la celda D6 tenga un valor válido del catálogo de tipo de nómina
            Row filaTipoNomina = sheet.getRow(5); // fila 6 (índice 5)
            if (filaTipoNomina != null) {
                Cell celdaTipoNomina = filaTipoNomina.getCell(3); // columna D
                if (!esCeldaVacia(celdaTipoNomina)) {
                    String valorTipoNomina = celdaTipoNomina.getStringCellValue().trim();
                    if (tipoNominaFacade.obtenerXDescripcion(valorTipoNomina) == null) {
                        errores.add("El valor '" + valorTipoNomina + "' en la celda D6 no existe en el catálogo de tipos de nómina.");
                        return errores; // Cortar validación aquí si no existe
                    }
                } else {
                    errores.add("La celda D6 está vacía.");
                    return errores;
                }
            }

            // Validar que la celda D10 tenga un valor válido del catálogo de periodicidad de pago
            Row filaPeriodicidadPago = sheet.getRow(10); // fila 11 (índice 10)
            if (filaPeriodicidadPago != null) {
                Cell celdaPeriodicidadPago = filaPeriodicidadPago.getCell(3); // columna D
                if (!esCeldaVacia(celdaPeriodicidadPago)) {
                    String valorPeriodicidadPago = celdaPeriodicidadPago.getStringCellValue().trim();
                    if (periodicidadPagoFacade.obtenerXDescripcion(valorPeriodicidadPago) == null) {
                        errores.add("El valor '" + valorPeriodicidadPago + "' en la celda D10 no existe en el catálogo de tipos de nómina.");
                        return errores; // Cortar validación aquí si no existe
                    }
                } else {
                    errores.add("La celda D10 está vacía.");
                    return errores;
                }
            }

            // D12, origen del recurso: solo la cuenta de gobierno (SNCF) lo lleva en el XML.
            RnGcUsuariosTbl cuentaNomina = usuarioFacade.obtenerUsuarioPorId(usuarioId);
            boolean nominaGobierno = cuentaNomina != null && cuentaNomina.esNominaGobierno();
            Row filaOrigenRecurso = sheet.getRow(11);
            Cell celdaOrigenRecurso = filaOrigenRecurso == null ? null : filaOrigenRecurso.getCell(3);
            String valorOrigenRecurso = esCeldaVacia(celdaOrigenRecurso) ? "" : obtenerValorCeldaComoTexto(celdaOrigenRecurso).trim();
            RnGcNomOrigenrecursoTbl origenDeLaPlantilla = valorOrigenRecurso.isEmpty() ? null
                    : origenRecursoFacade.obtenerXDescripcion(valorOrigenRecurso);
            String errorOrigen = mx.com.rocketnegocios.util.PlantillaNomina.errorOrigen(nominaGobierno, valorOrigenRecurso,
                    origenDeLaPlantilla != null);
            if (errorOrigen != null) {
                errores.add(errorOrigen);
                return errores;
            }
            boolean ingresosMixtos = nominaGobierno && origenDeLaPlantilla != null
                    && mx.com.rocketnegocios.util.EntidadSncfNomina.MIXTOS.equals(origenDeLaPlantilla.getCveOrigenRecurso());

            Row filaD2 = sheet.getRow(1);
            Cell celdaD2 = filaD2 == null ? null : filaD2.getCell(3);
            String valorD2 = esCeldaVacia(celdaD2) ? "" : obtenerValorCeldaComoTexto(celdaD2);
            boolean faltaD2Avisado = false;

            // 2. VALIDAR DATOS DE EMPLEADOS desde fila 17 (índice 16)
            int filaActual = 16;
            while (true) {
                Row row = sheet.getRow(filaActual);
                if (row == null || esCeldaVacia(row.getCell(0))) {
                    break;
                }
                if (omitida(row, 0)) {
                    filaActual++;
                    continue;
                }

                validarCeldaNoVacia(row, 0, filaActual, "No. Empleado", errores);
                String errorMonto = mx.com.rocketnegocios.util.PlantillaNomina.errorMontoRecursoPropio(ingresosMixtos,
                        esCeldaVacia(row.getCell(9)) ? "" : obtenerValorCeldaComoTexto(row.getCell(9)), filaActual + 1);
                if (errorMonto != null) {
                    errores.add(errorMonto);
                }
                validarCeldaNoVacia(row, 5, filaActual, "Clave percepción", errores);
                validarCeldaNoVacia(row, 6, filaActual, "Concepto percepción", errores);
                validarCeldaNoVacia(row, 7, filaActual, "Importe gravado", errores);
                validarCeldaNoVacia(row, 8, filaActual, "Importe exento", errores);

                /* Se separa las deducciones
                validarCeldaNoVacia(row, 10, filaActual, "Clave deduccion", errores);
                validarCeldaNoVacia(row, 11, filaActual, "Concepto deducción", errores);
                validarCeldaNoVacia(row, 12, filaActual, "Importe deducción", errores);
                 */
                // Validar tipo numérico en columnas A, H, I, L
                validarEsNumero(row, 7, filaActual, "Importe gravado", errores);
                validarEsNumero(row, 8, filaActual, "Importe exento", errores);

                // Validar que No. Trabajador exista y sea de la persona que dice la plantilla
                if (validarNoEmpleadoExistente(row, 0, filaActual, usuarioId, errores) && !esCeldaVacia(row.getCell(0))) {
                    String numero = String.valueOf(Integer.parseInt(CargaPlantillaNomina.numeroEmpleado(getValorCelda(row.getCell(0)))));
                    RnGcTrabajadoresTbl trabajadorFila = consultasCarga().trabajador(numero);
                    String errorNombre = CargaPlantillaNomina.errorNombre(filaActual + 1, numero, getValorCelda(row.getCell(1)),
                            getValorCelda(row.getCell(2)), getValorCelda(row.getCell(3)), trabajadorFila);
                    if (errorNombre != null) {
                        errores.add(errorNombre);
                    }
                    // D2 vacía: un solo aviso, con la primera fila de sueldos.
                    if (!faltaD2Avisado && trabajadorFila != null && trabajadorFila.getTipoContratoId() != null) {
                        RnGcNomTipocontratoTbl contrato = consultasCarga().contratos.get(trabajadorFila.getTipoContratoId());
                        String errorD2 = mx.com.rocketnegocios.util.PlantillaNomina.errorRegistroPatronal(valorD2, filaActual + 1,
                                contrato == null ? null : contrato.getCveTipoContrato());
                        if (errorD2 != null) {
                            errores.add(errorD2);
                            faltaD2Avisado = true;
                        }
                    }
                }

                // VALIDAR que la clave de percepción exista
                Cell celdaClavePercepcion = row.getCell(5); // Columna F (índice 5)
                if (!esCeldaVacia(celdaClavePercepcion)) {
                    try {
                        String clave = "";

                        if (celdaClavePercepcion.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                            int claveNum = (int) celdaClavePercepcion.getNumericCellValue();
                            clave = String.format("%03d", claveNum); // convierte 1 → "001", 53 → "053"
                            System.out.println("Consultando en catálogo: clave de percepción (num) = " + clave);
                        } else {
                            String valorCelda = celdaClavePercepcion.getStringCellValue().trim();

                            // Extraer el primer número antes del " - "
                            String[] partes = valorCelda.split(" - ");
                            String claveExtraida = partes[0].trim(); // "1"

                            // Asegurarnos de que es numérica
                            if (claveExtraida.matches("\\d+")) {
                                clave = String.format("%03d", Integer.parseInt(claveExtraida)); // "001"
                                System.out.println("Consultando en catálogo: clave de percepción (str) = " + clave);
                            } else {
                                throw new IllegalArgumentException("La celda no contiene una clave numérica válida: " + valorCelda);
                            }
                        }

                        if (consultasCarga().percepciones.get(clave) == null) {
                            errores.add("Fila " + (filaActual + 1) + ": La clave de percepción '" + clave + "' no existe en el catálogo.");
                            return errores;
                        }
                        String errorHoras = HorasExtraNomina.errorFila(filaActual + 1, clave,
                                textoOpcional(row, HorasExtraNomina.COLUMNA_DIAS), textoOpcional(row, HorasExtraNomina.COLUMNA_TIPO),
                                textoOpcional(row, HorasExtraNomina.COLUMNA_HORAS));
                        if (errorHoras != null) {
                            errores.add(errorHoras);
                        }
                    } catch (Exception e) {
                        errores.add("Fila " + (filaActual + 1) + ": Error al validar la clave de percepción. Verifica que sea un valor válido.");
                        return errores;
                    }
                }

                filaActual++;
            }

            // 3. VALIDAR DEDUCCIONES si columna K (índice 10) tiene datos
            filaActual = 16;
            while (true) {
                Row row = sheet.getRow(filaActual);
                if (row == null || esCeldaVacia(row.getCell(10))) {
                    break;
                }
                if (omitida(row, 10)) {
                    filaActual++;
                    continue;
                }

                validarCeldaNoVacia(row, 10, filaActual, "No de Empleado", errores);
                validarCeldaNoVacia(row, 11, filaActual, "Clave SAT deducción", errores);
                validarCeldaNoVacia(row, 12, filaActual, "Concepto SAT deducción", errores);
                validarCeldaNoVacia(row, 13, filaActual, "Importe de deducción", errores);

                // Validar tipo numérico en columnas K, N
                validarEsNumero(row, 10, filaActual, "No de Empleado", errores);
                validarEsNumero(row, 13, filaActual, "Importe de deducción", errores);

                // Valisar que No. Trabajador exista
                validarNoEmpleadoExistente(row, 10, filaActual, usuarioId, errores);

                // VALIDAR que la clave de otro pago
                Cell celdaDeduccion = row.getCell(11); // Columna L (índice 11)
                if (!esCeldaVacia(celdaDeduccion)) {
                    try {
                        String clave = "";

                        if (celdaDeduccion.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                            int claveNum = (int) celdaDeduccion.getNumericCellValue();
                            clave = String.format("%03d", claveNum); // convierte 1 → "001", 53 → "053"
                            System.out.println("Consultando en catálogo: clave de duducciones (num) = " + clave);
                        } else {
                            String valorCelda = celdaDeduccion.getStringCellValue().trim();

                            // Extraer el primer número antes del " - "
                            String[] partes = valorCelda.split(" - ");
                            String claveExtraida = partes[0].trim(); // "1"

                            // Asegurarnos de que es numérica
                            if (claveExtraida.matches("\\d+")) {
                                clave = String.format("%03d", Integer.parseInt(claveExtraida)); // "001"
                                System.out.println("Consultando en catálogo: clave de deducciones (str) = " + clave);
                            } else {
                                throw new IllegalArgumentException("La celda no contiene una clave numérica válida: " + valorCelda);
                            }
                        }

                        if (consultasCarga().deducciones.get(clave) == null) {
                            errores.add("Fila " + (filaActual + 1) + ": La clave de la deducción '" + clave + "' no existe en el catálogo.");
                            return errores;
                        }
                    } catch (Exception e) {
                        errores.add("Fila " + (filaActual + 1) + ": Error al validar la clave de deducción. Verifica que sea un valor válido.");
                        return errores;
                    }
                }

                filaActual++;
            }

            // 3. Validar OTROS PAGOS si columna P (índice 16) tiene datos -- LISTO
            filaActual = 16;
            while (true) {
                Row row = sheet.getRow(filaActual);
                if (row == null || esCeldaVacia(row.getCell(15))) {
                    break;
                }
                if (omitida(row, 15)) {
                    filaActual++;
                    continue;
                }

                validarCeldaNoVacia(row, 15, filaActual, "No de Empleado", errores);
                validarCeldaNoVacia(row, 16, filaActual, "Clave SAT Otros Ingresos", errores);
                validarCeldaNoVacia(row, 17, filaActual, "Concepto de otros ingresos", errores);
                validarCeldaNoVacia(row, 18, filaActual, "Importe de otros ingresos", errores);

                // Validar tipo numérico en columnas P, S
                validarEsNumero(row, 15, filaActual, "No de Empleado", errores);
                validarEsNumero(row, 18, filaActual, "Importe de deducción", errores);

                // Validar que No. Trabajador exista
                validarNoEmpleadoExistente(row, 15, filaActual, usuarioId, errores);

                // VALIDAR que la clave de otro pago 
                Cell celdaClaveOtroPago = row.getCell(16); // Columna Q (índice 16)
                if (!esCeldaVacia(celdaClaveOtroPago)) {
                    try {
                        String clave = "";

                        if (celdaClaveOtroPago.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                            int claveNum = (int) celdaClaveOtroPago.getNumericCellValue();
                            clave = String.format("%03d", claveNum); // convierte 1 → "001", 53 → "053"
                            System.out.println("Consultando en catálogo: clave de otro pago (num) = " + clave);
                        } else {
                            String valorCelda = celdaClaveOtroPago.getStringCellValue().trim();

                            // Extraer el primer número antes del " - "
                            String[] partes = valorCelda.split(" - ");
                            String claveExtraida = partes[0].trim(); // "1"

                            // Asegurarnos de que es numérica
                            if (claveExtraida.matches("\\d+")) {
                                clave = String.format("%03d", Integer.parseInt(claveExtraida)); // "001"
                                System.out.println("Consultando en catálogo: clave de otos pago (str) = " + clave);
                            } else {
                                throw new IllegalArgumentException("La celda no contiene una clave numérica válida: " + valorCelda);
                            }
                        }

                        if (consultasCarga().otrosPagos.get(clave) == null) {
                            errores.add("Fila " + (filaActual + 1) + ": La clave de otro pago '" + clave + "' no existe en el catálogo.");
                            return errores;
                        }
                    } catch (Exception e) {
                        errores.add("Fila " + (filaActual + 1) + ": Error al validar la clave de otro pago. Verifica que sea un valor válido.");
                        return errores;
                    }
                }

                filaActual++;
            }

            // 4. VALIDAR INCAPACIDAD si columna U (índice 20) tiene datos
            filaActual = 16;
            while (true) {
                Row row = sheet.getRow(filaActual);
                if (row == null || esCeldaVacia(row.getCell(20))) {
                    break;
                }
                if (omitida(row, 20)) {
                    filaActual++;
                    continue;
                }

                validarCeldaNoVacia(row, 20, filaActual, "No de Empleado", errores);
                validarCeldaNoVacia(row, 21, filaActual, "No de días", errores);
                validarCeldaNoVacia(row, 22, filaActual, "Tipo", errores);
                validarCeldaNoVacia(row, 23, filaActual, "Importe", errores);

                // Validar tipo numérico en columnas U, V, X
                validarEsNumero(row, 20, filaActual, "No de Empleado", errores);
                validarEsNumero(row, 21, filaActual, "No de días", errores);
                validarEsNumero(row, 23, filaActual, "Importe", errores);

                // Validar que No. Trabajador exista
                validarNoEmpleadoExistente(row, 20, filaActual, usuarioId, errores);

                // VALIDAR que la clave de incapacidad
                Cell celdaClaveIncapacidad = row.getCell(22); // Columna W (índice 22)
                if (!esCeldaVacia(celdaClaveIncapacidad)) {
                    try {
                        String clave = "";

                        if (celdaClaveIncapacidad.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                            int claveNum = (int) celdaClaveIncapacidad.getNumericCellValue();
                            clave = String.format("%02d", claveNum); // convierte 1 → "001", 53 → "053"
                            System.out.println("Consultando en catálogo: clave de incapacidad (num) = " + clave);
                        } else {
                            String valorCelda = celdaClaveIncapacidad.getStringCellValue().trim();

                            // Extraer el primer número antes del " - "
                            String[] partes = valorCelda.split(" - ");
                            String claveExtraida = partes[0].trim(); // "1"

                            // Asegurarnos de que es numérica
                            if (claveExtraida.matches("\\d+")) {
                                clave = String.format("%02d", Integer.parseInt(claveExtraida)); // "01"
                                System.out.println("Consultando en catálogo: clave de incapacidad (str) = " + clave);
                            } else {
                                throw new IllegalArgumentException("La celda no contiene una clave numérica válida: " + valorCelda);
                            }
                        }

                        if (consultasCarga().incapacidades.get(clave) == null) {
                            errores.add("Fila " + (filaActual + 1) + ": La clave de incapacidad '" + clave + "' no existe en el catálogo.");
                            return errores;
                        }
                    } catch (Exception e) {
                        errores.add("Fila " + (filaActual + 1) + ": Error al validar la clave de incapacidad. Verifica que sea un valor válido.");
                        return errores;
                    }
                }

                filaActual++;
            }

        } catch (Exception ex) {
            errores.add("Error al leer el archivo Excel: " + ex.getMessage());
        }
        return errores;
    }

    private boolean validarNoEmpleadoExistente(Row row, Integer col, int filaActual, Integer usuarioId, List<String> errores) {
        Cell celdaNoEmpleado = row.getCell(col); // Columna A

        if (!esCeldaVacia(celdaNoEmpleado)) {
            try {
                int noEmpleado;

                if (celdaNoEmpleado.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                    noEmpleado = (int) celdaNoEmpleado.getNumericCellValue();
                } else {
                    String valorTexto = celdaNoEmpleado.getStringCellValue().trim();
                    noEmpleado = Integer.parseInt(valorTexto);
                }

                String noEmpleadoString = String.valueOf(noEmpleado);
                System.out.println("Fila " + (filaActual + 1) + ": No. Empleado leído = " + noEmpleadoString);
                System.out.println("Consultando en catálogo: número de empleado = " + noEmpleadoString);

                if (consultasCarga().trabajador(noEmpleadoString) == null) {
                    errores.add("Fila " + (filaActual + 1) + ": El número de empleado '" + noEmpleadoString + "' no existe en el catálogo.");
                    return false;
                }

            } catch (Exception e) {
                errores.add("Fila " + (filaActual + 1) + ": El número de empleado debe ser numérico.");
                return false;
            }
        }
        return true;
    }

    private void validarCeldaNoVacia(Row row, int colIndex, int filaIndex, String campo, List<String> errores) {
        Cell cell = row.getCell(colIndex);
        if (cell == null || cell.toString().trim().isEmpty()) {
            errores.add("Fila " + (filaIndex + 1) + ", columna " + (colIndex + 1) + " (" + campo + ") está vacía.");
        }
    }

    private String obtenerValorCeldaComoTexto(Cell cell) {
        if (cell == null) {
            return "(vacía)";
        }
        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_STRING:
                return cell.getStringCellValue();
            case Cell.CELL_TYPE_NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return new SimpleDateFormat("yyyy-MM-dd").format(cell.getDateCellValue());
                } else {
                    return String.valueOf(cell.getNumericCellValue());
                }
            case Cell.CELL_TYPE_BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case Cell.CELL_TYPE_FORMULA:
                return cell.getCellFormula();
            case Cell.CELL_TYPE_BLANK:
                return "(en blanco)";
            default:
                return "(tipo desconocido)";
        }
    }

    private String textoOpcional(Row row, int columna) {
        return esCeldaVacia(row.getCell(columna)) ? "" : getValorCelda(row.getCell(columna));
    }

    private boolean esCeldaVacia(Cell cell) {
        return cell == null || cell.toString().trim().isEmpty();
    }

    private boolean esNumero(Cell cell) {
        if (cell == null) {
            return false;
        }
        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_NUMERIC:
                return !DateUtil.isCellDateFormatted(cell); // Asegura que no sea fecha
            case Cell.CELL_TYPE_STRING:
                try {
                    Double.parseDouble(cell.getStringCellValue().trim());
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            default:
                return false;
        }
    }

    private String getValorCelda(Cell cell) {
        if (cell == null) {
            return "";
        }
        try {
            switch (cell.getCellType()) {
                case Cell.CELL_TYPE_STRING:
                    return cell.getStringCellValue().trim();
                case Cell.CELL_TYPE_NUMERIC:
                    if (DateUtil.isCellDateFormatted(cell)) {
                        return new SimpleDateFormat("dd/MM/yyyy").format(cell.getDateCellValue());
                    } else {
                        return String.valueOf(cell.getNumericCellValue());
                    }
                case Cell.CELL_TYPE_BOOLEAN:
                    return String.valueOf(cell.getBooleanCellValue());
                case Cell.CELL_TYPE_FORMULA:
                    return cell.getCellFormula();
                case Cell.CELL_TYPE_BLANK:
                    return "";
                default:
                    return "";
            }
        } catch (Exception e) {
            System.out.println("⚠️ Error al obtener valor de celda: " + e.getMessage());
            return "";
        }
    }

    private boolean esFecha(Cell cell) {
        if (cell == null) {
            return false;
        }

        try {
            if (cell.getCellType() == Cell.CELL_TYPE_NUMERIC) {
                return DateUtil.isCellDateFormatted(cell);
            } else if (cell.getCellType() == Cell.CELL_TYPE_STRING) {
                String valor = cell.getStringCellValue().trim();
                if (valor.isEmpty()) {
                    return false;
                }

                // Intenta parsear manualmente
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                sdf.setLenient(false); // Validación estricta
                sdf.parse(valor);
                return true;
            }
        } catch (Exception e) {
            return false;
        }

        return false;
    }

    /**
     * Fecha del encabezado (D7 a D9): la plantilla las trae como texto dd/mm/aaaa, pero si la celda
     * quedó como fecha de Excel (por ejemplo, al pegarla) se toma la fecha tal cual, igual que la
     * acepta {@link #esFecha}.
     */
    private Date fechaDeCelda(Cell cell, SimpleDateFormat textoDdMmAaaa) throws java.text.ParseException {
        if (cell.getCellType() == Cell.CELL_TYPE_NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue();
        }
        return textoDdMmAaaa.parse(cell.getStringCellValue().trim());
    }

    private void validarEsNumero(Row row, int colIndex, int filaIndex, String campo, List<String> errores) {
        Cell cell = row.getCell(colIndex);
        if (!esNumero(cell)) {
            errores.add("Fila " + (filaIndex + 1) + ", columna " + (colIndex + 1) + " (" + campo + ") debe ser numérico.");
        }
    }
    ///

    // Función para duplicar nómina
    public void duplicarNomina(RnGcNomNominasTbl nominaId) {
        System.out.println("📝 Nuevo nombre de la nómina: " + nombreDuplicado);
        System.out.println("📅 Fecha de inicio: " + fechaInicioDuplicado);
        System.out.println("📅 Fecha de fin: " + fechaFinDuplicado);
        try {

            // Validar fechas
            if (fechaInicioDuplicado == null || fechaFinDuplicado == null) {
                JsfUtil.addErrorMessage("⚠️ Debes ingresar ambas fechas.");
                return;
            }

            if (!fechaFinDuplicado.after(fechaInicioDuplicado)) {
                JsfUtil.addErrorMessage("⚠️ La fecha de fin debe ser posterior a la fecha de inicio.");
                return;
            }

            System.out.println("📌 Iniciando duplicación de nómina con ID original: " + nominaId.getId());

            // Obtener nómina original
            RnGcNomNominasTbl nominaOriginal = nominaFacade.obtenerNominaPorIdUnico(nominaId.getId());
            if (nominaOriginal == null) {
                System.out.println("❌ Nómina no encontrada con ID: " + nominaId);
                JsfUtil.addErrorMessage("No se encontró la nómina a duplicar.");
                return;
            }

            System.out.println("✅ Nómina original encontrada: " + nominaOriginal.getNombreNomina());
            System.out.println("✅ ID Nomina original encontrada: " + nominaOriginal.getId());

            // Duplicar nómina
            RnGcNomNominasTbl nuevaNomina = new RnGcNomNominasTbl();
            //nuevaNomina.setNombreNomina(nominaOriginal.getNombreNomina() + " - Copia");
            nuevaNomina.setNombreNomina(nombreDuplicado);
            nuevaNomina.setEsConfidencial(nominaOriginal.getEsConfidencial());
            nuevaNomina.setTipoNominaId(nominaOriginal.getTipoNominaId());
            nuevaNomina.setPeriodicidadPagoId(nominaOriginal.getPeriodicidadPagoId());
            nuevaNomina.setOrigenRecursoId(nominaOriginal.getOrigenRecursoId());
            nuevaNomina.setPatronId(usuarioFirmado.obtenerIdUsuario());

            // Agrega estos campos obligatorios
            nuevaNomina.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            nuevaNomina.setFechaCreacion(new Date());
            nuevaNomina.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            nuevaNomina.setUltimaFechaActualizacion(new Date());

            // Persistir la nueva nómina
            nominaFacade.create(nuevaNomina);
            //nuevaNomina = nominaFacade.refreshFromDB(nuevaNomina);

            System.out.println("🆕 Nueva nómina creada: " + nuevaNomina.getNombreNomina() + " | ID: " + nuevaNomina.getId());

            // Duplicar periodo
            RnGcNomPeriodonominaTbl periodoOriginal = periodoNominaFacade.obtenerXNomina(nominaId);
            System.out.println("✅ ID Periodo NOMINA original encontrada: " + periodoOriginal.getId());
            RnGcNomPeriodonominaTbl nuevoPeriodo = new RnGcNomPeriodonominaTbl();

            nuevoPeriodo.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            nuevoPeriodo.setFechaCreacion(new Date());
            nuevoPeriodo.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            nuevoPeriodo.setUltimaFechaActualizacion(new Date());

            //nuevoPeriodo.setFechaInicio(periodoOriginal.getFechaInicio());
            //nuevoPeriodo.setFechaFin(periodoOriginal.getFechaFin());
            nuevoPeriodo.setFechaInicio(fechaInicioDuplicado);
            nuevoPeriodo.setFechaFin(fechaFinDuplicado);

            String nombrePeriodo = "Periodo " + new SimpleDateFormat("dd/MM/yyyy").format(fechaInicioDuplicado) + " - Copia";
            nuevoPeriodo.setNombrePeriodo(nombrePeriodo);

            //nuevoPeriodo.setAnioPeriodo(periodoOriginal.getAnioPeriodo());
            //nuevoPeriodo.setNumMesPeriodo(periodoOriginal.getNumMesPeriodo());
            Calendar cal = Calendar.getInstance();
            cal.setTime(fechaInicioDuplicado);
            nuevoPeriodo.setAnioPeriodo(String.valueOf(cal.get(Calendar.YEAR)));
            nuevoPeriodo.setNumMesPeriodo(cal.get(Calendar.MONTH) + 1); // Enero = 0

            nuevoPeriodo.setNominaId(nuevaNomina);
            nuevoPeriodo.setEstatus(periodoOriginal.getEstatus());
            //nuevoPeriodo = periodoNominaFacade.refreshFromDB(nuevoPeriodo);
            periodoNominaFacade.create(nuevoPeriodo);
            System.out.println("📆 Periodo duplicado: " + nombrePeriodo + " | ID: " + nuevoPeriodo.getId());

            // Duplicar solicitud
            System.out.println("Duplicando solicitud");
            RnGcNomSolicitudesTbl solicitudOriginal = solicitudFacade.obtenerXNomina(nominaId.getId());
            System.out.println("✅ ID Solicitud NOMINA original encontrada: " + solicitudOriginal.getId());
            RnGcNomSolicitudesTbl nuevaSolicitud = new RnGcNomSolicitudesTbl();
            mx.com.rocketnegocios.util.LineaReciboNomina.copiarRegistroPatronal(solicitudOriginal, nuevaSolicitud);
            // Con las fechas de la copia; agregar « - Copia» al nombre original pasaba de 45 caracteres.
            nuevaSolicitud.setNombreSolicitud(nombrePeriodo(fechaInicioDuplicado, fechaFinDuplicado));
            nuevaSolicitud.setNominaId(nuevaNomina.getId());
            nuevaSolicitud.setPeriodoNominaId(nuevoPeriodo);
            nuevaSolicitud.setEstatus("A");
            nuevaSolicitud.setPatronId(usuarioFirmado.obtenerIdUsuario());

            // ⚠️ Campos obligatorios (evita ConstraintViolation)
            nuevaSolicitud.setFechaCreacion(new Date());
            nuevaSolicitud.setUltimaFechaActualizacion(new Date());
            nuevaSolicitud.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            nuevaSolicitud.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());

            //nuevsaSolicitud = solicitudFacade.refreshFromDB(nuevaSolicitud);
            solicitudFacade.create(nuevaSolicitud);
            System.out.println("📄 Solicitud duplicada: " + nuevaSolicitud.getNombreSolicitud() + " | ID: " + nuevaSolicitud.getId());

            // Duplicar trabajadores
            System.out.println("Duplicando lista de trabajadores");
            List<RnGcNomSolicitudTrabajadorTbl> trabajadoresOriginales = soliTrabajadorFacade.obtenerXSolicitud(solicitudOriginal);
            
            System.out.println("Total registros: " + trabajadoresOriginales.size());
            List<RnGcNomSolicitudTrabajadorTbl> nuevosTrabajadores = new ArrayList<>();
            Long diasPagados = ((nuevoPeriodo.getFechaFin().getTime() - nuevoPeriodo.getFechaInicio().getTime()) / (60 * 60 * 24 * 1000)) + 1;

            System.out.println("👷‍♂️ Total trabajadores a duplicar: " + trabajadoresOriginales.size());

            int contador = 1;
            for (RnGcNomSolicitudTrabajadorTbl original : trabajadoresOriginales) {
                RnGcNomSolicitudTrabajadorTbl nuevoTrabajador = new RnGcNomSolicitudTrabajadorTbl();
                nuevoTrabajador.setTrabajadorId(original.getTrabajadorId());
                nuevoTrabajador.setSolicitudId(nuevaSolicitud);
                nuevoTrabajador.setDiasPagados(diasPagados.intValue());
                nuevoTrabajador.setFechaPago(original.getFechaPago());
                nuevoTrabajador.setSdi(original.getSdi());
                nuevoTrabajador.setMontoRecursoPropio(original.getMontoRecursoPropio()); // nómina de gobierno con IM
                nuevoTrabajador.setEstatus("A");
                nuevoTrabajador.setTotalDeducciones(original.getTotalDeducciones());
                nuevoTrabajador.setTotalPercepciones(original.getTotalPercepciones());
                nuevoTrabajador.setImporteNeto(original.getImporteNeto());

                // ⚠️ Agrega los campos requeridos
                nuevoTrabajador.setFechaCreacion(new Date());
                nuevoTrabajador.setUltimaFechaActualizacion(new Date());
                nuevoTrabajador.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                nuevoTrabajador.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());

                //nuevoTrabajador = soliTrabajadorFacade.refreshFromDB(nuevoTrabajador);
                soliTrabajadorFacade.create(nuevoTrabajador);
                System.out.println("ID generado: " + nuevoTrabajador.getId());
                nuevosTrabajadores.add(nuevoTrabajador);

                // 🔁 Duplicar líneas asociadas al trabajador original
                List<RnGcNomSolicitudesLineasTbl> lineasOriginales = solicitudesLineasFacade.obtenerXTrabajadorId(original.getId());
                System.out.println("Duplicando las solicitudes de linea + ID_SOLICITUD_ORIGIENAL_LINEA: " + original.getId());
                System.out.println("Total registros de solicitudes de linea: " + lineasOriginales.size());
                for (RnGcNomSolicitudesLineasTbl lineaOriginal : lineasOriginales) {
                    System.out.println("Entro al bucle para cralos los bojectos de las solicitudes de linea");
                    RnGcNomSolicitudesLineasTbl nuevaLinea = mx.com.rocketnegocios.util.LineaReciboNomina.copiar(
                            lineaOriginal, nuevoTrabajador.getId(), usuarioFirmado.obtenerIdUsuario());

                    solicitudesLineasFacade.create(nuevaLinea);
                    System.out.println("   ➕ Línea duplicada para trabajador nuevo ID: " + nuevoTrabajador.getId());
                }

                System.out.println("   ➕ Trabajador duplicado [" + contador++ + "]: ID original: " + original.getId() + " → nuevo ID: " + nuevoTrabajador.getId());

            }

            // Mensaje final
            System.out.println("✅ Proceso finalizado. Nueva nómina creada con ID: " + nuevaNomina.getId());
            System.out.println("📝 Detalles:");
            System.out.println("   - Período: " + nuevoPeriodo.getNombrePeriodo());
            System.out.println("   - Solicitud ID: " + nuevaSolicitud.getId());
            System.out.println("   - Total trabajadores duplicados: " + nuevosTrabajadores.size());
            JsfUtil.addSuccessMessage(mensajeDuplicada(nuevaNomina.getNombreNomina(), nuevosTrabajadores.size()));

        } catch (Exception e) {
            System.out.println("❌ Error al duplicar nómina: " + e.getMessage());
            e.printStackTrace();
            JsfUtil.addErrorMessage("No se pudo duplicar la nómina completa; revise la nómina creada antes de usarla.");
        }
    }

    /** Confirmación al duplicar: «Nómina «X» duplicada con 12 trabajadores.» */
    static String mensajeDuplicada(String nombreNomina, int trabajadores) {
        return "Nómina «" + nombreNomina + "» duplicada con " + trabajadores
                + (trabajadores == 1 ? " trabajador." : " trabajadores.");
    }

    /** Nombre del periodo y de su solicitud: «Periodo 16/11/2026 - 30/11/2026». */
    static String nombrePeriodo(Date inicio, Date fin) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy");
        return "Periodo " + f.format(inicio) + " - " + f.format(fin);
    }

    //////
    public String buscarUsuarioPorId(int Id) {
        System.out.println("controller: " + Id);
        RnGcUsuariosTbl usuarioId = usuarioFacade.obtenerUsuarioPorId(Id);
        if (usuarioId != null) {
            System.out.println("!= null");
            return usuarioId.getNombreCompleto();
        } else {
            System.out.println("== null");
            return "No tiene registrado un patron";
        }
    }

    public void descargaPlantilla() {
        try {
            File plantilla = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/Plantilla_Nomina.xlsx"));
            // La plantilla debe existir y ser un archivo antes de intentar leerla
            if (!plantilla.exists() || !plantilla.isFile()) {
                System.err.println("Ocurrio un error al descargar la plantilla de nomina: no se encontro el archivo");
                JsfUtil.addErrorMessage("No se encontró la plantilla de nómina para descargar");
                return;
            }
            // Se descarga con el registro patronal y la razón social de la cuenta conectada y, para no
            // teclear 1000 trabajadores, prellenada: con una nómina elegida en la lista, sus trabajadores
            // e importes; sin nómina elegida, los trabajadores de la cuenta sin importes.
            byte[] aux = mx.com.rocketnegocios.util.PlantillaNomina.prellenada(FileUtils.readFileToByteArray(plantilla),
                    usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()), encabezadoAnterior(), recibosParaPlantilla());
            InputStream streamPlantilla = new ByteArrayInputStream(aux);
            downLoadFile = new DefaultStreamedContent(streamPlantilla,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "plantilla_nomina_" + new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date()).concat(".xlsx"));
        } catch (Exception ex) {
            System.err.println("Ocurrio un error al descargar la plantilla de nomina");
            JsfUtil.addErrorMessage("Ocurrió un error al descargar la plantilla de nómina");
        }
    }

    /** Encabezado de la nómina elegida en la lista; {@code null} si no hay una elegida. */
    private mx.com.rocketnegocios.util.PlantillaNomina.Encabezado encabezadoAnterior() {
        if (selected == null || selected.getId() == null) {
            return null;
        }
        return new mx.com.rocketnegocios.util.PlantillaNomina.Encabezado(selected.getNombreNomina(),
                selected.getTipoNominaId() == null ? null : selected.getTipoNominaId().getDescripcion(),
                selected.getPeriodicidadPagoId() == null ? null : selected.getPeriodicidadPagoId().getDescripcion(),
                selected.getOrigenRecursoId() == null ? null : selected.getOrigenRecursoId().getDescripcion());
    }

    /**
     * Trabajadores de la plantilla prellenada. Con una nómina elegida, sus recibos con sus líneas, leídas
     * en una sola consulta; si no, los trabajadores de la cuenta sin líneas.
     */
    private List<mx.com.rocketnegocios.util.PlantillaNomina.Recibo> recibosParaPlantilla() {
        List<mx.com.rocketnegocios.util.PlantillaNomina.Recibo> recibos = new ArrayList<>();
        RnGcNomSolicitudesTbl anterior = selected == null || selected.getId() == null ? null : solicitudFacade.obtenerXNomina(selected.getId());
        List<RnGcNomSolicitudTrabajadorTbl> recibosAnteriores = anterior == null ? null : soliTrabajadorFacade.obtenerXSolicitud(anterior);
        if (recibosAnteriores == null || recibosAnteriores.isEmpty()) {
            for (RnGcTrabajadoresTbl t : trabajadorFacade.trabajadoresCreadoPor(usuarioFirmado.obtenerIdUsuario())) {
                recibos.add(new mx.com.rocketnegocios.util.PlantillaNomina.Recibo(t, null));
            }
            return recibos;
        }
        java.util.Map<Integer, List<RnGcNomSolicitudesLineasTbl>> lineas = new java.util.HashMap<>();
        int menor = Integer.MAX_VALUE;
        int mayor = Integer.MIN_VALUE;
        for (RnGcNomSolicitudTrabajadorTbl r : recibosAnteriores) {
            lineas.put(r.getId(), new ArrayList<RnGcNomSolicitudesLineasTbl>());
            menor = Math.min(menor, r.getId());
            mayor = Math.max(mayor, r.getId());
        }
        List<RnGcNomSolicitudesLineasTbl> todas = solicitudesLineasFacade.obtenerXSoliTrabajador(menor, mayor);
        for (RnGcNomSolicitudesLineasTbl l : todas == null ? new ArrayList<RnGcNomSolicitudesLineasTbl>() : todas) {
            // El rango de ids puede traer recibos de otra nómina: solo se toman los de esta.
            List<RnGcNomSolicitudesLineasTbl> delRecibo = lineas.get(l.getSolicitudTrabajadorId());
            if (delRecibo != null) {
                delRecibo.add(l);
            }
        }
        for (RnGcNomSolicitudTrabajadorTbl r : recibosAnteriores) {
            if (r.getTrabajadorId() != null) {
                recibos.add(new mx.com.rocketnegocios.util.PlantillaNomina.Recibo(r.getTrabajadorId(), lineas.get(r.getId()),
                        r.getMontoRecursoPropio()));
            }
        }
        return recibos;
    }

    public void eliminarDatos() {
        //List<>
        RnGcNomPeriodonominaTbl periodoNomina = new RnGcNomPeriodonominaTbl();
        RnGcNomSolicitudesTbl solicitud = new RnGcNomSolicitudesTbl();
        List<RnGcNomSolicitudTrabajadorTbl> solioTrabajador = new ArrayList<>();
        List<RnGcNomSolicitudesLineasTbl> solicitudLineas = new ArrayList<>();

        periodoNomina = periodoNominaFacade.obtenerXNomina(selected);
        solicitud = solicitudFacade.obtenerXNomina(selected.getId());
        solioTrabajador = soliTrabajadorFacade.obtenerXSolicitud(solicitud);
        if (solioTrabajador != null && solioTrabajador.size() > 0) {
            solicitudLineas = solicitudesLineasFacade.obtenerXSoliTrabajador(solioTrabajador.get(0).getId(), solioTrabajador.get(solioTrabajador.size() - 1).getId());
        }
        System.out.println("solicitudLineas: " + solicitudLineas);
        System.out.println("solioTrabajador: " + solioTrabajador);
        System.out.println("solicitud: " + solicitud);
        System.out.println("periodoNomina: " + periodoNomina);
        System.out.println("selected: " + selected);

        for (RnGcNomSolicitudesLineasTbl soliLineas : solicitudLineas) {
            solicitudesLineasFacade.remove(soliLineas);
        }
        for (RnGcNomSolicitudTrabajadorTbl soliTrabajador : solioTrabajador) {
            soliTrabajadorFacade.remove(soliTrabajador);
        }
        solicitudFacade.remove(solicitud);
        periodoNominaFacade.remove(periodoNomina);
        getFacade().remove(selected);
        selected = null;
    }

}
