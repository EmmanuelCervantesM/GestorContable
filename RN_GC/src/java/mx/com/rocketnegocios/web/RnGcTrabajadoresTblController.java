package mx.com.rocketnegocios.web;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcTrabajadoresTblFacade;

import java.io.Serializable;
import java.math.BigDecimal;
import java.security.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.component.UIComponent;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import mx.com.rocketnegocios.beans.RnGcNomEstadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomNominasTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTipocontratoTblFacade;
import mx.com.rocketnegocios.entities.RnGcNomEstadosTbl;
import mx.com.rocketnegocios.entities.RnGcNomNominasTbl;
import mx.com.rocketnegocios.entities.RnGcNomRiesgopuestoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipojornadaTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimenTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimencontratacionTbl;
import mx.com.rocketnegocios.entities.RnGcRegimenfiscalTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import org.apache.commons.io.FileUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.StreamedContent;
import org.primefaces.model.UploadedFile;
import org.primefaces.model.DefaultStreamedContent;

@Named("rnGcTrabajadoresTblController")
@SessionScoped
public class RnGcTrabajadoresTblController implements Serializable {

    @EJB
    private mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade usuarioFacade;
    @EJB
    private RnGcNomTipocontratoTblFacade tipoContratoFacade;
    @EJB
    private RnGcNomEstadosTblFacade estadoFacade;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcTrabajadoresTblFacade ejbFacade;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTiporegimenTblFacade ejbFacadeRegimen;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomSolicitudTrabajadorTblFacade solicitudTrabajadorFacade;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomEstadosTblFacade ejbFacadeEstado;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomRiesgopuestoTblFacade ejbFacadeRiesgoPuesto;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTipocontratoTblFacade ejbFacadeTipoContrato;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTipojornadaTblFacade ejbFacadeJornada;
    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTiporegimencontratacionTblFacade ejbFacadeTipoContratacion;

    private String tipoEmpleadoSeleccionado;

    private List<RnGcTrabajadoresTbl> items = null;
    private RnGcTrabajadoresTbl selected;
    /** No. que trae el Excel de nómina para el trabajador que se está dando de alta desde la carga. */
    private String numeroPlantillaEnAlta;
    private final java.util.Map<String, String> numerosAsignadosDesdeNomina = new java.util.LinkedHashMap<>();
    private UploadedFile file;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private StreamedContent downLoadFile;
    private RnGcNomTipocontratoTbl tipoContrato;
    private RnGcNomEstadosTbl estado;

    public RnGcTrabajadoresTblController() {
    }

    public RnGcTrabajadoresTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcTrabajadoresTbl selected) {
        this.selected = selected;
    }

    public long getDiasDesdeFechaInicio() {
        if (selected != null && selected.getFechaInicio() != null) {
            LocalDate fechaInicio = selected.getFechaInicio().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate hoy = LocalDate.now();
            return ChronoUnit.DAYS.between(fechaInicio, hoy);
        }
        return 0;
    }

    public String obtenerDescripcionTipoPersona(String tipoPersona) {
        return mx.com.rocketnegocios.util.PlantillaTrabajadores.regimenConTipo(tipoPersona);
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public boolean esAsalariado() {
        return "Asalariado".equalsIgnoreCase(this.selected.getTipoEmpleado());
    }

    public boolean esSalariado() {
        return "Salariado".equalsIgnoreCase(this.selected.getTipoEmpleado());
    }

    /** Con Asimilado se bloquean los datos de sueldos en el formulario. */
    public boolean esAsimilado() {
        return selected != null && mx.com.rocketnegocios.util.TipoTrabajador.esAsimilado(selected.getTipoEmpleado());
    }

    /** Regímenes del combo: solo los del tipo de trabajador elegido. */
    public List<mx.com.rocketnegocios.entities.RnGcNomTiporegimenTbl> getRegimenesDelTipo() {
        return mx.com.rocketnegocios.util.TipoTrabajador.regimenesDelTipo(ejbFacadeRegimen.findAll(),
                selected == null ? null : selected.getTipoEmpleado());
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
    }

    private RnGcTrabajadoresTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcTrabajadoresTbl prepareCreate() {
        selected = new RnGcTrabajadoresTbl();
        initializeEmbeddableKey();
        numeroPlantillaEnAlta = null;

        selected.setNoTrabajador(ejbFacade.obtenerSiguienteNoTrabajador(usuarioFirmado.obtenerIdUsuario()));
        return selected;
    }

    /**
     * «Dar de alta» desde la carga de la plantilla de nómina: el formulario nuevo lleva el nombre del
     * Excel y el siguiente No. empleado (los números van seguidos). Al guardarlo se recuerda qué número
     * traía el Excel, para que «Volver a cargar» use el asignado.
     */
    public void prepararAltaDesdeNomina(String numero, String nombre, String apPaterno, String apMaterno) {
        if (numerosAsignadosDesdeNomina.containsKey(numero)) {
            selected = null;
            JsfUtil.addErrorMessage("El No. " + numero + " del Excel ya se dio de alta con el No. "
                    + numerosAsignadosDesdeNomina.get(numero) + ".");
            return;
        }
        prepareCreate();
        numeroPlantillaEnAlta = numero;
        selected.setNombre(nombre == null || nombre.trim().isEmpty() ? null : nombre.trim().toUpperCase());
        selected.setApPaterno(apPaterno == null || apPaterno.trim().isEmpty() ? null : apPaterno.trim().toUpperCase());
        selected.setApMaterno(apMaterno == null || apMaterno.trim().isEmpty() ? null : apMaterno.trim().toUpperCase());
        org.primefaces.PrimeFaces.current().executeScript("PF('RnGcTrabajadoresTblCreateDialog').show()");
    }

    /** No. del Excel de nómina → No. con que se dio de alta desde la ventana de trabajadores nuevos. */
    public java.util.Map<String, String> getNumerosAsignadosDesdeNomina() {
        return numerosAsignadosDesdeNomina;
    }

    /** Olvida los números asignados al cargar otra plantilla o cancelar la pendiente. */
    public void olvidarNumerosAsignadosDesdeNomina() {
        numerosAsignadosDesdeNomina.clear();
        numeroPlantillaEnAlta = null;
    }

    public void create() {
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcTrabajadoresTblCreated"));
        FacesMessage.Severity peor = FacesContext.getCurrentInstance().getMaximumSeverity();
        boolean guardado = !JsfUtil.isValidationFailed() && (peor == null || peor.compareTo(FacesMessage.SEVERITY_ERROR) < 0);
        if (guardado && numeroPlantillaEnAlta != null && selected != null) {
            numerosAsignadosDesdeNomina.put(numeroPlantillaEnAlta, selected.getNoTrabajador());
            numeroPlantillaEnAlta = null;
        }
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
            getItems();
        }
    }

    /**
     * Al cambiar entre Salariado y Asimilado: el asimilado se queda sin datos de sueldos y un
     * régimen del otro tipo se quita, para que se elija uno de la lista nueva.
     */
    public void cambiarTipoEmpleado() {
        if (selected == null) {
            return;
        }
        mx.com.rocketnegocios.util.TipoTrabajador.quitarDatosQueNoLleva(selected);
        if (!mx.com.rocketnegocios.util.TipoTrabajador.regimenCorresponde(selected.getTipoEmpleado(), selected.getTipoPersona())) {
            selected.setTipoPersona(null);
        }
        if (selected.getRegimenContratacionId() != null && !mx.com.rocketnegocios.util.TipoTrabajador.regimenContratacionCorresponde(
                selected.getTipoEmpleado(), selected.getRegimenContratacionId().getCveTipoRegimenContratacion())) {
            selected.setRegimenContratacionId(null);
        }
        quitarContratoQueNoVa();
    }

    /** Al cambiar el régimen se quita el tipo de contrato si ya no va con él (NOM57 y NOM58). */
    public void cambiarRegimen() {
        quitarContratoQueNoVa();
    }

    private void quitarContratoQueNoVa() {
        if (selected != null && mx.com.rocketnegocios.util.TipoTrabajador.errorContrato(selected.getTipoEmpleado(), selected.getTipoPersona(),
                claveContrato(selected.getTipoContratoId())) != null) {
            selected.setTipoContratoId(null);
        }
    }

    private String claveContrato(Integer tipoContratoId) {
        if (tipoContratoId == null) {
            return null;
        }
        RnGcNomTipocontratoTbl contrato = ejbFacadeTipoContrato.find(tipoContratoId);
        return contrato == null ? null : contrato.getCveTipoContrato();
    }

    /** Regímenes de contratación del combo: solo los del tipo de trabajador elegido. */
    public List<RnGcNomTiporegimencontratacionTbl> getRegimenesContratacionDelTipo() {
        return mx.com.rocketnegocios.util.TipoTrabajador.regimenesContratacionDelTipo(ejbFacadeTipoContratacion.findAll(),
                selected == null ? null : selected.getTipoEmpleado());
    }

    /** Tipos de contrato del combo: solo los que van con el régimen (o con el tipo, sin régimen). */
    public List<RnGcNomTipocontratoTbl> getContratosDelRegimen() {
        return mx.com.rocketnegocios.util.TipoTrabajador.contratosPermitidos(ejbFacadeTipoContrato.findAll(),
                selected == null ? null : selected.getTipoEmpleado(), selected == null ? null : selected.getTipoPersona());
    }

    /** Régimen de contratación y tipo de contrato que no van con el tipo o con el régimen; {@code null} si van. */
    static String errorCombinacion(String tipoEmpleado, String claveRegimen,
            RnGcNomTiporegimencontratacionTbl regimenContratacion, String claveContrato) {
        return mx.com.rocketnegocios.util.CargaTrabajador.errorCombinacion(tipoEmpleado, claveRegimen, regimenContratacion, claveContrato);
    }

    public void update() {
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcTrabajadoresTblUpdated"));
    }

    public void destroy() {
        if (selected == null) {
            return;
        }
        if (selected.getId() != null) {
            long[] recibos = solicitudTrabajadorFacade.contarRecibosDe(selected);
            String motivo = mx.com.rocketnegocios.util.BorradoTrabajador.motivoParaNoBorrar(selected.getNombreCompleto(), recibos[0], recibos[1]);
            if (motivo != null) {
                JsfUtil.addErrorMessage(motivo);
                FacesContext.getCurrentInstance().validationFailed();
                return;
            }
        }
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcTrabajadoresTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcTrabajadoresTbl> getItems() {
        if (usuarioFirmado.esAdministrador()) {
            items = getFacade().findAll();
        } else {
            items = getFacade().trabajadoresCreadoPor(usuarioFirmado.obtenerIdUsuario());
        }
        return items;
    }

    private void persist(PersistAction persistAction, String successMessage) {
        if (selected != null) {
            setEmbeddableKeys();
            try {
                if (persistAction != PersistAction.DELETE) {
                    // Datos obligatorios según el régimen (cliente, «Información nómina 12092026»).
                    String errorTipo = mx.com.rocketnegocios.util.ReglasNomina.revisarTipoTrabajador(selected.getTipoEmpleado(), selected.getTipoPersona());
                    if (errorTipo == null) {
                        errorTipo = errorCombinacion(selected.getTipoEmpleado(), selected.getTipoPersona(),
                                selected.getRegimenContratacionId(), claveContrato(selected.getTipoContratoId()));
                    }
                    if (errorTipo != null) {
                        JsfUtil.addErrorMessage(errorTipo);
                        FacesContext.getCurrentInstance().validationFailed();
                        return;
                    }
                    mx.com.rocketnegocios.util.TipoTrabajador.quitarDatosQueNoLleva(selected);
                    selected.setNombreCompleto((selected.getNombre() + " " + selected.getApPaterno() + " " + selected.getApMaterno()).toUpperCase());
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

    public RnGcTrabajadoresTbl getRnGcTrabajadoresTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcTrabajadoresTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcTrabajadoresTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcTrabajadoresTbl.class)
    public static class RnGcTrabajadoresTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcTrabajadoresTblController controller = (RnGcTrabajadoresTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcTrabajadoresTblController");
            return controller.getRnGcTrabajadoresTbl(getKey(value));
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
            if (object instanceof RnGcTrabajadoresTbl) {
                RnGcTrabajadoresTbl o = (RnGcTrabajadoresTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcTrabajadoresTbl.class.getName()});
                return null;
            }
        }
    }

    private static final int MAX_MENSAJES_RECHAZO = 20;

    public void leerPlantilla(FileUploadEvent event) throws IOException {
        List<String> rechazos = new ArrayList<>();
        int insertados = 0;

        XSSFWorkbook workbook;
        try {
            workbook = new XSSFWorkbook(event.getFile().getInputstream());
        } catch (Exception e) {
            // Un archivo que no es Excel no se procesa: un solo mensaje y sin resumen de la carga.
            JsfUtil.addErrorMessage(mx.com.rocketnegocios.util.PlantillaTrabajadores.ARCHIVO_NO_EXCEL);
            return;
        }
        try {
            XSSFSheet sheet = workbook.getSheet("Trabajadores"); // nombre de la hoja

            if (sheet == null) {
                JsfUtil.addErrorMessage("El archivo no contiene una hoja llamada 'Trabajadores'.");
                return;
            }

            //int firstRow = sheet.getFirstRowNum();
            int firstRow = 5; // Encabezado en la fila 6 de Excel; los datos inician en la fila 7
            int lastRow = sheet.getLastRowNum();
            // Cada catálogo se consulta una vez por descripción en toda la carga, no en cada fila.
            mx.com.rocketnegocios.util.CargaTrabajador.Catalogos catalogos = catalogosDeCarga();

            for (int i = firstRow + 1; i <= lastRow; i++) { // omitir encabezado
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                int filaExcel = i + 1;

                String sysAsim = getCellValue(row.getCell(0)).trim();
                String nombre = getCellValue(row.getCell(1)).trim();
                String apellidoPaterno = getCellValue(row.getCell(2)).trim();
                String apellidoMaterno = getCellValue(row.getCell(3)).trim();
                String curp = getCellValue(row.getCell(4)).trim();
                String rfc = getCellValue(row.getCell(5)).trim();
                String regimenFiscal = getCellValue(row.getCell(6)).trim();
                String nss = getCellValue(row.getCell(7)).trim();
                String fechaInicioLaboral = getCellValue(row.getCell(8)).trim();
                String salarioBase = getCellValue(row.getCell(9)).trim();
                String salarioDiarioIntegrado = getCellValue(row.getCell(10)).trim();
                String entidadFederativa = getCellValue(row.getCell(11)).trim();
                // Una celda numérica pierde el cero inicial (06600 queda 6600).
                String codigoPostal = mx.com.rocketnegocios.util.AltaTrabajador.completarCodigoPostal(getCellValue(row.getCell(12)).trim());
                String regimenContratacion = getCellValue(row.getCell(13)).trim();
                String riesgoPuesto = getCellValue(row.getCell(14)).trim();
                String tipoContrato = getCellValue(row.getCell(15)).trim();
                String tipoJornada = getCellValue(row.getCell(16)).trim();
                String sindicalizado = getCellValue(row.getCell(17)).trim();
                String email = getCellValue(row.getCell(18)).trim();
                String observaciones = getCellValue(row.getCell(19)).trim();
                String puesto = getCellValue(row.getCell(20)).trim();

                // Filas sin ningun dato (formato o validaciones de la plantilla): se ignoran sin mensaje
                if ((sysAsim + nombre + apellidoPaterno + apellidoMaterno + curp + rfc + regimenFiscal + nss
                        + fechaInicioLaboral + salarioBase + salarioDiarioIntegrado + entidadFederativa + codigoPostal
                        + regimenContratacion + riesgoPuesto + tipoContrato + tipoJornada + sindicalizado + email
                        + observaciones + puesto).isEmpty()) {
                    continue;
                }

                // Columna A: S o A (también «Salariado» o «Asimilado», que escribe el formulario del Excel).
                String tipoDeLaFila = mx.com.rocketnegocios.util.PlantillaTrabajadores.tipoDeColumnaA(sysAsim);
                if (tipoDeLaFila == null) {
                    rechazarFila(rechazos, filaExcel, mx.com.rocketnegocios.util.PlantillaTrabajadores.errorTipo(sysAsim));
                    continue;
                }
                sysAsim = tipoDeLaFila;
                // Datos obligatorios según el régimen (cliente, «Información nómina 12092026»).
                RnGcNomTiporegimenTbl regimenDeLaFila = regimenFiscal == null || regimenFiscal.trim().isEmpty()
                        ? null : catalogos.regimen(regimenFiscal);
                String errorTipo = regimenDeLaFila == null ? null
                        : mx.com.rocketnegocios.util.ReglasNomina.revisarTipoTrabajador(sysAsim, regimenDeLaFila.getCveTipoRegimen());
                if (errorTipo != null) {
                    rechazarFila(rechazos, filaExcel, errorTipo);
                    continue;
                }

                // Validación de campos obligatorios
                List<String> faltantes = new ArrayList<>();
                validarObligatorio(faltantes, nombre, "Nombre");
                validarObligatorio(faltantes, apellidoPaterno, "Apellido paterno");
                validarObligatorio(faltantes, apellidoMaterno, "Apellido materno");
                validarLongitud(faltantes, curp, 18, "CURP");
                validarLongitud(faltantes, rfc, 13, "RFC");
                validarObligatorio(faltantes, regimenFiscal, "Régimen fiscal");
                validarObligatorio(faltantes, entidadFederativa, "Entidad federativa");
                validarObligatorio(faltantes, codigoPostal, "Código postal");
                // N6: formato que pide el formulario VBA del .xlsm del cliente.
                if (!codigoPostal.isEmpty() && !mx.com.rocketnegocios.util.AltaTrabajador.codigoPostalValido(codigoPostal)) {
                    faltantes.add("Código postal (5 dígitos)");
                }
                // Correo opcional (plantilla del cliente y su formulario VBA); si viene, debe tener formato.
                if (!email.isEmpty() && !mx.com.rocketnegocios.util.AltaTrabajador.correoValido(email)) {
                    faltantes.add("Correo (formato inválido)");
                }
                if (!salarioBase.isEmpty() && !mx.com.rocketnegocios.util.AltaTrabajador.importeValido(salarioBase)) {
                    faltantes.add("Salario base (número con 2 decimales como máximo)");
                }
                if (!salarioDiarioIntegrado.isEmpty() && !mx.com.rocketnegocios.util.AltaTrabajador.importeValido(salarioDiarioIntegrado)) {
                    faltantes.add("Salario diario integrado (número con 2 decimales como máximo)");
                }
                validarObligatorio(faltantes, regimenContratacion, "Régimen de contratación");
                validarObligatorio(faltantes, tipoContrato, "Tipo de contrato");

                if (sysAsim.equalsIgnoreCase("Salariado")) {
                    validarLongitud(faltantes, nss, 11, "NSS");
                    validarObligatorio(faltantes, fechaInicioLaboral, "Fecha inicio laboral");
                    validarObligatorio(faltantes, salarioBase, "Salario base");
                    validarObligatorio(faltantes, salarioDiarioIntegrado, "Salario diario integrado");
                    validarObligatorio(faltantes, riesgoPuesto, "Riesgo del puesto");
                    validarObligatorio(faltantes, tipoJornada, "Tipo de jornada");
                    if (!(sindicalizado.equalsIgnoreCase("si") || sindicalizado.equalsIgnoreCase("no"))) {
                        faltantes.add("Sindicalizado (Si/No)");
                    }
                    validarObligatorio(faltantes, puesto, "Puesto");
                }

                if (!faltantes.isEmpty()) {
                    rechazarFila(rechazos, filaExcel, "trabajador " + sysAsim.toLowerCase() + " con campos obligatorios faltantes o inválidos: " + String.join(", ", faltantes) + ".");
                    continue;
                }

                // Validación existencia en base de datos (solo se comparan CURP, RFC y NSS con valor)
                String campoDuplicado = ejbFacade.obtenerCampoDuplicado(curp, rfc, nss, usuarioFirmado.obtenerIdUsuario());
                if (campoDuplicado != null) {
                    rechazarFila(rechazos, filaExcel, "ya existe un trabajador con el mismo " + campoDuplicado + ".");
                    continue; // Salta inserción
                }

                // Catálogos y armado del trabajador: una sola rama para salariados y asimilados.
                mx.com.rocketnegocios.util.CargaTrabajador.Resultado resultado = mx.com.rocketnegocios.util.CargaTrabajador.construir(
                        mx.com.rocketnegocios.util.CargaTrabajador.Fila.deCeldas(new String[]{sysAsim, nombre, apellidoPaterno,
                            apellidoMaterno, curp, rfc, regimenFiscal, nss, fechaInicioLaboral, salarioBase, salarioDiarioIntegrado,
                            entidadFederativa, codigoPostal, regimenContratacion, riesgoPuesto, tipoContrato, tipoJornada,
                            sindicalizado, email, observaciones, puesto}), catalogos);
                if (resultado.getError() != null) {
                    rechazarFila(rechazos, filaExcel, resultado.getError());
                    continue;
                }
                RnGcTrabajadoresTbl nuevoTrabajador = resultado.getTrabajador();
                nuevoTrabajador.setNoTrabajador(ejbFacade.obtenerSiguienteNoTrabajador(usuarioFirmado.obtenerIdUsuario()));
                Date now = new Date();
                nuevoTrabajador.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                nuevoTrabajador.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                nuevoTrabajador.setFechaCreacion(now);
                nuevoTrabajador.setUltimaFechaActualizacion(now);
                if (insertarTrabajador(nuevoTrabajador, filaExcel, rechazos)) {
                    insertados++;
                }
            }
        } catch (Exception e) {
            java.util.logging.Logger.getLogger(RnGcTrabajadoresTblController.class.getName())
                    .log(java.util.logging.Level.SEVERE, "Error al leer la plantilla de trabajadores", e);
            JsfUtil.addErrorMessage("Error al leer la plantilla: " + e.getMessage());
        }

        mostrarResumenCarga(insertados, rechazos);
    }

    /** Catálogos de la carga de trabajadores, cada uno consultado una vez por descripción. */
    private mx.com.rocketnegocios.util.CargaTrabajador.Catalogos catalogosDeCarga() {
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomTiporegimenTbl> regimenes
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeRegimen::obternerRegimenByDescripcion);
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomTiporegimencontratacionTbl> contrataciones
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeTipoContratacion::obternerRegimenContratacionByDescripcion);
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomEstadosTbl> estados
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeEstado::obtenerByNombre);
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomRiesgopuestoTbl> riesgos
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeRiesgoPuesto::obtenerByDescripcion);
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomTipocontratoTbl> contratos
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeTipoContrato::obtenerByDescripcion);
        final mx.com.rocketnegocios.util.ConsultasCarga.Memo<String, RnGcNomTipojornadaTbl> jornadas
                = new mx.com.rocketnegocios.util.ConsultasCarga.Memo<>(ejbFacadeJornada::obtenerByDescripcion);
        return new mx.com.rocketnegocios.util.CargaTrabajador.Catalogos() {
            public RnGcNomTiporegimenTbl regimen(String d) {
                return regimenes.get(d);
            }

            public RnGcNomTiporegimencontratacionTbl regimenContratacion(String d) {
                return contrataciones.get(d);
            }

            public RnGcNomEstadosTbl estado(String d) {
                return estados.get(d);
            }

            public RnGcNomRiesgopuestoTbl riesgo(String d) {
                return riesgos.get(d);
            }

            public RnGcNomTipocontratoTbl contrato(String d) {
                return contratos.get(d);
            }

            public RnGcNomTipojornadaTbl jornada(String d) {
                return jornadas.get(d);
            }
        };
    }

    private boolean insertarTrabajador(RnGcTrabajadoresTbl nuevoTrabajador, int filaExcel, List<String> rechazos) {
        try {
            getFacade().create(nuevoTrabajador);
            return true;
        } catch (Exception ex) {
            java.util.logging.Logger.getLogger(RnGcTrabajadoresTblController.class.getName())
                    .log(java.util.logging.Level.WARNING, "No se pudo guardar el trabajador de la fila " + filaExcel, ex);
            rechazarFila(rechazos, filaExcel, "error al guardar el trabajador (" + ex.getMessage() + ").");
            return false;
        }
    }

    private void rechazarFila(List<String> rechazos, int filaExcel, String motivo) {
        rechazos.add("Fila " + filaExcel + ": " + motivo);
    }

    private void validarObligatorio(List<String> faltantes, String valor, String campo) {
        if (valor == null || valor.isEmpty()) {
            faltantes.add(campo);
        }
    }

    private void validarLongitud(List<String> faltantes, String valor, int longitud, String campo) {
        if (valor == null || valor.length() != longitud) {
            faltantes.add(campo + " (" + longitud + " caracteres)");
        }
    }

    private void mostrarResumenCarga(int insertados, List<String> rechazos) {
        String resumen = "Carga de trabajadores terminada: " + insertados + " insertados, " + rechazos.size() + " rechazados.";
        if (rechazos.isEmpty()) {
            JsfUtil.addSuccessMessage(resumen);
            return;
        }
        JsfUtil.addWarningMessage(resumen);
        int mostrados = Math.min(rechazos.size(), MAX_MENSAJES_RECHAZO);
        for (int k = 0; k < mostrados; k++) {
            JsfUtil.addErrorMessage(rechazos.get(k));
        }
        if (rechazos.size() > MAX_MENSAJES_RECHAZO) {
            JsfUtil.addErrorMessage("... y " + (rechazos.size() - MAX_MENSAJES_RECHAZO) + " filas rechazadas más.");
        }
    }

    private String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }

        switch (cell.getCellType()) {
            case Cell.CELL_TYPE_STRING:
                return cell.getStringCellValue().trim();

            case Cell.CELL_TYPE_NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return new SimpleDateFormat("yyyy-MM-dd").format(cell.getDateCellValue());
                }
                // Convertir a entero si es un número sin decimales
                double numericValue = cell.getNumericCellValue();
                if (numericValue == Math.floor(numericValue)) {
                    return String.valueOf((long) numericValue); // entero sin .0
                } else {
                    return String.valueOf(numericValue); // mantiene decimales si existen
                }

            case Cell.CELL_TYPE_BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());

            case Cell.CELL_TYPE_FORMULA:
                return cell.getCellFormula();

            default:
                return "";
        }
    }

    public UploadedFile getFile() {
        return file;
    }

    public void setFile(UploadedFile file) {
        this.file = file;
    }

    public List<String> obtenerNominaCreado(Integer nominaId) {
        List<String> nominaTrabajador = new ArrayList<>();
        List<RnGcNomNominasTbl> nomina = new ArrayList<>();
        RnGcNomNominasTblFacade nominaFacade = new RnGcNomNominasTblFacade();
        if (nominaId != null) {
            nomina = nominaFacade.obtenerNominaPorId(nominaId);
            for (RnGcNomNominasTbl nomina1 : nomina) {
                nominaTrabajador.add(nomina1.getNombreNomina());
            }
        }
        return nominaTrabajador;
    }

    public void descargaPlantilla() throws IOException {
        File plantilla = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/Trabajadores_Formulario.xlsm"));
        byte[] aux = FileUtils.readFileToByteArray(plantilla);
        InputStream streamPlantilla = new ByteArrayInputStream(aux);
        downLoadFile = new DefaultStreamedContent(streamPlantilla,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "plantilla_trabajadores_" + new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date()).concat(".xlsm"));
    }

}
