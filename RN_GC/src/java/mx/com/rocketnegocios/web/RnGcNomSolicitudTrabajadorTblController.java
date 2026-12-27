package mx.com.rocketnegocios.web;

import com.sefactura.pac.client.RespuestaTimbrado;
import com.sefactura.pac.client.Sefactura;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import com.itextpdf.text.pdf.PdfStamper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudTrabajadorTblFacade;

import java.io.Serializable;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import javax.faces.event.ActionEvent;
import java.util.Collections;
import javax.mail.MessagingException;
import mx.com.rocketnegocios.beans.ServicioCorreo;
import mx.com.rocketnegocios.beans.ListaNegraService;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import java.util.function.Function;
import javax.persistence.Lob;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import mx.com.rocketnegocios.beans.RnGcArchivosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcFolioserieTblFacade;
import mx.com.rocketnegocios.beans.RnGcImagenesTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomEstadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomNominasTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomPeriodonominaTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudesLineasTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomSolicitudesTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTipocontratoTblFacade;
import mx.com.rocketnegocios.beans.RnGcNomTrabajadorCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcTimbresTblFacade;
import mx.com.rocketnegocios.beans.RnGcTrabajadoresTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcArchivosTbl;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcFolioserieTbl;
import mx.com.rocketnegocios.entities.RnGcImagenesTbl;
import mx.com.rocketnegocios.entities.RnGcNomEstadosTbl;
import mx.com.rocketnegocios.entities.RnGcNomNominasTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTrabajadorCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.CancelacionCfdi;
import mx.com.rocketnegocios.util.HorasExtraNomina;
import mx.com.rocketnegocios.util.SustitucionNomina;
import mx.com.rocketnegocios.util.TimbradoUtil;
import mx.com.rocketnegocios.util.SerieComprobante;
import mx.com.rocketnegocios.util.FichaTrabajador;
import mx.com.rocketnegocios.util.NominaPdf;
import mx.com.rocketnegocios.util.ReceptorReciboPdf;
import mx.com.rocketnegocios.util.HorarioRecibo;
import mx.com.rocketnegocios.util.BusquedaTrabajador;
import mx.com.rocketnegocios.util.LeyendasRecibo;
import mx.com.rocketnegocios.util.LineasConcepto;
import mx.com.rocketnegocios.util.ImagenesImpreso;
import mx.com.rocketnegocios.util.RespuestaPac;
import mx.com.rocketnegocios.util.SeparacionIndemnizacionNomina;
import mx.com.rocketnegocios.util.SubsidioEmpleoNomina;
import mx.com.rocketnegocios.util.ReglasNomina;
import mx.com.rocketnegocios.util.ValidadorXsd;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.apache.commons.io.FileUtils;
import org.apache.commons.ssl.PKCS8Key;
import org.apache.poi.openxml4j.util.ZipInputStreamZipEntrySource;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Named("rnGcNomSolicitudTrabajadorTblController")
@SessionScoped
public class RnGcNomSolicitudTrabajadorTblController implements Serializable {

    private static final String ORIGINAL
            = "ÁáÉéÍíÓóÚúÑñÜü";
    private static final String REPLACEMENT
            = "AaEeIiOoUuNnUu";

    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomSolicitudTrabajadorTblFacade ejbFacade;
    /** E7: correo de la nómina con la cuenta global ({@code mail/RNGC}). */
    @EJB
    private ServicioCorreo servicioCorreo;
    /** CTR-12: revisión en listas negras del RFC de la cuenta y de los trabajadores antes de timbrar. */
    @EJB
    private ListaNegraService listaNegraService;

    @EJB
    private RnGcNomSolicitudesTblFacade solicitudFacade;

    @EJB
    private RnGcCfdisTblFacade cfdisFacade;

    @EJB
    private RnGcUsuariosTblFacade usuarioFacade;

    @EJB
    private RnGcNomNominasTblFacade nominaFacade;

    @EJB
    private RnGcTrabajadoresTblFacade trabajadoresFacade;

    @EJB
    private RnGcNomSolicitudesLineasTblFacade solicitudLineasFacade;

    @EJB
    private RnGcNomTipocontratoTblFacade tipoContratoFacade;

    @EJB
    private RnGcNomEstadosTblFacade estadoFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcNomTipootropagoTblFacade tipoOtroPagoFacade;

    @EJB
    private RnGcArchivosTblFacade archivoFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcAcusesCancelacionTblFacade acuseCancelacionFacade;

    @EJB
    private RnGcImagenesTblFacade imagenesFacade;

    @EJB
    private RnGcNomTrabajadorCfdisTblFacade trabajadorCfdiFacade;

    @EJB
    private RnGcTimbresTblFacade timbresFacade;

    @EJB
    private RnGcNomPeriodonominaTblFacade periodoNominaFacade;

    @EJB
    private RnGcFolioserieTblFacade folioSerieFacade;

    private List<RnGcNomSolicitudTrabajadorTbl> items = null;
    private RnGcNomSolicitudTrabajadorTbl selected;
    private RnGcNomSolicitudesTbl solicitud;
    private List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudesTrabajador;
    private List<RnGcNomSolicitudTrabajadorTbl> seleccionados;
    private RnGcCfdisTbl cfdisId;
    private RnGcCfdisTbl cfdisId2;
    private RnGcUsuariosTbl usuario;
    private UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private RnGcNomNominasTbl nomina;
    private List<RnGcNomSolicitudesLineasTbl> listaPercepciones;
    private List<RnGcNomSolicitudesLineasTbl> listaDeducciones;
    private List<RnGcNomSolicitudesLineasTbl> listaIncapacidad;
    private List<RnGcNomSolicitudesLineasTbl> listaOtrosPagos;
    private List<RnGcNomSolicitudesLineasTbl> percepcionesOriginal;
    /** Valor del último sueldo mensual antes de editar, para Cancelar. */
    private java.math.BigDecimal ultimoSueldoOriginal;
    private java.math.BigDecimal montoRecursoPropioOriginal;
    private String uuidSustituyeOriginal;
    private Integer numAnosServicioOriginal;
    private java.math.BigDecimal ingresoAcumulableOriginal;
    private java.math.BigDecimal ingresoNoAcumulableOriginal;
    private List<RnGcNomSolicitudesLineasTbl> deduccionesOriginal;
    private List<RnGcNomSolicitudesLineasTbl> incapacidadOriginal;
    private List<RnGcNomSolicitudesLineasTbl> otrosPagosOriginal;
    private List<RnGcNomSolicitudesLineasTbl> percepcionesEliminadas = new ArrayList<>();
    private List<RnGcNomSolicitudesLineasTbl> deduccionesEliminadas = new ArrayList<>();
    private List<RnGcNomSolicitudesLineasTbl> incapacidadEliminadas = new ArrayList<>();
    private List<RnGcNomSolicitudesLineasTbl> otrosPagosEliminadas = new ArrayList<>();
    private RnGcTrabajadoresTbl selectedTrabajadorId;

    private RnGcNomTipocontratoTbl tipoContrato;
    private RnGcNomEstadosTbl estado;
    private RnGcArchivosTbl archivo = new RnGcArchivosTbl();
    private RnGcNomTrabajadorCfdisTbl trabajadorCfdi;
    private List<RnGcTimbresTbl> timbre;
    private StreamedContent downLoadFile;
    private StreamedContent downLoadFileXml;
    private StreamedContent downLoadFileAcuse;
    private RnGcNomSolicitudTrabajadorTbl reciboConAcuse;
    private StreamedContent downLoadFileNomina;
    private List<RnGcFolioserieTbl> folioSerie;

    private File archivoXmlTimbrado; // Archivo XML timbrado actual
    private String uuidTimbreArchivo; // Archivo XML timbrado actual
    private byte[] archivoPdfGlobal; // Archivo PDF timbrado actual
    private List<ArchivoZipDTO> archivosZipGlobal = new ArrayList<>();

    @Lob
    private byte[] archivoXml;

    @Lob
    private byte[] archivoPdf;

    /** R1: el último timbrado salió bien, pero no se pudo generar su PDF. */
    private boolean pdfPendiente = false;
    /** CTR-15.8: aviso del exento de la indemnización (más de 90 UMA por año), o {@code null}. */
    private String avisoIndemnizacion;
    /** R5: estatus del recibo cuyo XML sellado se mandó al PAC sin obtener el timbre. */
    static final String ESTATUS_PENDIENTE_PAC = "P";
    /** R5: estatus del CFDI que guarda el XML sellado enviado, para reenviarlo igual. */
    static final String CFDI_SIN_RESPUESTA = TimbradoUtil.SIN_RESPUESTA;
    /** A1: errores de esquema del último XML que no se mandó al PAC; null si no hubo. */
    private String errorXsd = null;
    /** Recibo que se va a cancelar, con el motivo y el UUID que lo sustituye (solo con 01). */
    private RnGcNomSolicitudTrabajadorTbl solicitudCancelar;
    private String motivoCancelacion;
    private String folioSustitucion;

    public class ArchivoZipDTO {

        private String nombre;
        private byte[] contenido;

        public ArchivoZipDTO(String nombre, byte[] contenido) {
            this.nombre = nombre;
            this.contenido = contenido;
        }

        public String getNombre() {
            return nombre;
        }

        public byte[] getContenido() {
            return contenido;
        }
    }

    public RnGcNomSolicitudTrabajadorTblController() {
    }

    public byte[] getArchivoPdfGlobal() {
        return archivoPdfGlobal;
    }

    public void setArchivoPdfGlobal(byte[] archivoPdfGlobal) {
        this.archivoPdfGlobal = archivoPdfGlobal;
    }

    ///
    public List<RnGcNomSolicitudesLineasTbl> getListaPercepciones() {
        if (listaPercepciones == null) {
            System.out.println("listaPercepciones está vacía (null)");
        } else {
            System.out.println("Lista Percepciones contiene " + listaPercepciones.size() + " elementos:");
            for (RnGcNomSolicitudesLineasTbl item : listaPercepciones) {
                System.out.println(" - Id: " + item.getId() + ", TipoConcepto: " + item.getTipoConcepto() + ", TotalGravado: " + item.getTotalGravado());
                // agrega aquí más campos que quieras ver
            }
        }
        return listaPercepciones;
    }

    public void setListaPercepciones(List<RnGcNomSolicitudesLineasTbl> listaPercepciones) {
        this.listaPercepciones = listaPercepciones;
    }

    public List<RnGcNomSolicitudesLineasTbl> getListaDeducciones() {
        if (listaDeducciones == null) {
            System.out.println("listaDeducciones está vacía (null)");
        } else {
            System.out.println("Lista deducciones contiene " + listaDeducciones.size() + " elementos:");
            for (RnGcNomSolicitudesLineasTbl item : listaDeducciones) {
                System.out.println(" - Id: " + item.getId() + ", TipoConcepto: " + item.getTipoConcepto() + ", TotalGravado: " + item.getTotalGravado());
                // agrega aquí más campos que quieras ver
            }
        }
        return listaDeducciones;
    }

    public void setListaIncapacidad(List<RnGcNomSolicitudesLineasTbl> listaIncapacidad) {
        this.listaIncapacidad = listaIncapacidad;
    }

    public List<RnGcNomSolicitudesLineasTbl> getListaIncapacidad() {
        return listaIncapacidad;
    }

    public void setListaDeducciones(List<RnGcNomSolicitudesLineasTbl> listaDeducciones) {
        this.listaDeducciones = listaDeducciones;
    }

    public List<RnGcNomSolicitudesLineasTbl> getListaOtrosPagos() {
        return listaOtrosPagos;
    }

    public void setListaOtrosPagos(List<RnGcNomSolicitudesLineasTbl> listaOtrosPagos) {
        this.listaOtrosPagos = listaOtrosPagos;
    }

    public RnGcTrabajadoresTbl getSelectedTrabajadorId() {
        return selectedTrabajadorId;
    }

    public void setSelectedTrabajadorId(RnGcTrabajadoresTbl selectedTrabajadorId) {
        this.selectedTrabajadorId = selectedTrabajadorId;
    }

    public String getUuidTimbreArchivo() {
        return uuidTimbreArchivo;
    }

    public void setUuidTimbreArchivo(String uuidTimbreArchivo) {
        this.uuidTimbreArchivo = uuidTimbreArchivo;
    }

    public void agregarTrabajador() {
        String error = agregar(selectedTrabajadorId);
        if (error != null) {
            JsfUtil.addErrorMessage(error);
        } else {
            JsfUtil.addSuccessMessage("Trabajador agregado correctamente.");
        }
    }

    /**
     * Agrega el trabajador a la nómina abierta, con los días pagados y la fecha de pago de su primer
     * recibo. Regresa por qué no se pudo, o {@code null} si se agregó.
     */
    private String agregar(RnGcTrabajadoresTbl elegido) {
        if (elegido == null) {
            return "Debes seleccionar un trabajador.";
        }
        // Evitar duplicados
        boolean yaExiste = listaSolicitudesTrabajador != null && listaSolicitudesTrabajador.stream()
                .anyMatch(s -> s.getTrabajadorId() != null
                && s.getTrabajadorId().getId().equals(elegido.getId()));
        if (yaExiste) {
            return "El trabajador ya está agregado a esta solicitud.";
        }
        RnGcTrabajadoresTbl trabajador = trabajadoresFacade.obtenerPorId(elegido.getId());
        if (trabajador == null) {
            return "No se pudo encontrar el trabajador seleccionado.";
        }
        if (listaSolicitudesTrabajador == null || listaSolicitudesTrabajador.isEmpty()) {
            return SIN_RECIBOS;
        }
        RnGcNomSolicitudTrabajadorTbl data = listaSolicitudesTrabajador.get(0);

        RnGcNomSolicitudTrabajadorTbl nuevoTrabajador = new RnGcNomSolicitudTrabajadorTbl();
        nuevoTrabajador.setTrabajadorId(trabajador);
        nuevoTrabajador.setSolicitudId(solicitud);
        // Misma regla que la carga de la plantilla: solo sueldos lleva SDI.
        nuevoTrabajador.setSdi(FichaTrabajador.sdiDelRecibo(trabajador));
        nuevoTrabajador.setEstatus("A");
        nuevoTrabajador.setDiasPagados(data.getDiasPagados());
        nuevoTrabajador.setFechaPago(data.getFechaPago());
        nuevoTrabajador.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        nuevoTrabajador.setFechaCreacion(new Date());
        nuevoTrabajador.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        nuevoTrabajador.setUltimaFechaActualizacion(new Date());

        try {
            // Se guarda una sola vez (antes: merge y luego create, que lo duplicaba).
            nuevoTrabajador = ejbFacade.refreshFromDB(nuevoTrabajador);
            listaSolicitudesTrabajador.add(nuevoTrabajador);
            return null;
        } catch (Exception e) {
            return "Error al guardar el trabajador: " + e.getMessage();
        }
    }

    /** Sin recibos no hay de dónde tomar los días pagados y la fecha de pago del nuevo. */
    static final String SIN_RECIBOS = "Esta nómina no tiene recibos de donde tomar los días pagados y la fecha de pago. "
            + "El primer trabajador se agrega con la plantilla («Usar plantilla»); después ya se pueden agregar más aquí.";

    /**
     * Horario de trabajo y leyendas del recibo: los que capturó la cuenta dueña del trabajador (no la
     * sesión, para que el PDF salga igual lo descargue quien lo descargue). Si la cuenta no se puede
     * leer, no sale horario y salen las leyendas sugeridas.
     */
    private void leyendasRecibo(Map<String, Object> parametros, RnGcTrabajadoresTbl trabajador) {
        RnGcUsuariosTbl cuenta = null;
        if (trabajador != null) {
            try {
                cuenta = usuarioFacade.obtenerUsuarioPorId(trabajador.getCreadoPor());
            } catch (Exception ex) {
                Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING, "No se pudo leer la cuenta del trabajador para el recibo", ex);
            }
        }
        parametros.put("horarioTrabajo", HorarioRecibo.de(cuenta, trabajador));
        parametros.put("leyendaHorasExtras", LeyendasRecibo.horasExtras(cuenta));
        parametros.put("leyendaAdeudo", LeyendasRecibo.adeudo(cuenta));
    }

    /** Número de empleado capturado en «Datos Nómina». */
    /** Trabajador elegido en el buscador; null si no se ha elegido. */
    private RnGcTrabajadoresTbl trabajadorPorNumero;
    /** Trabajadores de la cuenta que todavía no están en la nómina, para la ventana «Buscar». */
    private List<RnGcTrabajadoresTbl> trabajadoresDisponibles = new ArrayList<>();
    private List<RnGcTrabajadoresTbl> trabajadoresElegidos = new ArrayList<>();

    public RnGcTrabajadoresTbl getTrabajadorPorNumero() {
        return trabajadorPorNumero;
    }

    public void setTrabajadorPorNumero(RnGcTrabajadoresTbl trabajadorPorNumero) {
        this.trabajadorPorNumero = trabajadorPorNumero;
    }

    /** Los 10 campos «PANTALLA» del trabajador encontrado, para mostrarlos. */
    public List<Map.Entry<String, String>> getFichaTrabajador() {
        return trabajadorPorNumero == null ? Collections.<Map.Entry<String, String>>emptyList()
                : new ArrayList<>(FichaTrabajador.de(trabajadorPorNumero).entrySet());
    }

    /**
     * Sugerencias del buscador: hasta 20 trabajadores de la cuenta que no están en la nómina y que
     * tienen cada palabra escrita en su número, nombre, apellidos, RFC o CURP. El número exacto va
     * primero, aunque haya muchos que lo contengan.
     */
    public List<RnGcTrabajadoresTbl> buscarTrabajadores(String texto) {
        Integer cuenta = usuarioFirmado.obtenerIdUsuario();
        List<Integer> enNomina = idsEnNomina();
        List<RnGcTrabajadoresTbl> encontrados = new ArrayList<>(
                trabajadoresFacade.buscarParaNomina(texto, cuenta, enNomina, BusquedaTrabajador.MAX_SUGERENCIAS));
        String numero = texto == null ? "" : texto.trim();
        if (!numero.isEmpty()) {
            RnGcTrabajadoresTbl exacto = trabajadoresFacade.obtenerPorNoTrabajador(numero, cuenta);
            if (exacto != null && !enNomina.contains(exacto.getId())
                    && encontrados.stream().noneMatch(t -> t.getId().equals(exacto.getId()))) {
                encontrados.add(0, exacto);
                if (encontrados.size() > BusquedaTrabajador.MAX_SUGERENCIAS) {
                    encontrados.remove(encontrados.size() - 1);
                }
            }
        }
        return BusquedaTrabajador.ordenar(encontrados, numero);
    }

    /** «12 — PÉREZ LÓPEZ JUAN — PELJ800101AB1» */
    public String etiquetaTrabajador(RnGcTrabajadoresTbl t) {
        return BusquedaTrabajador.etiqueta(t);
    }

    private List<Integer> idsEnNomina() {
        List<Integer> ids = new ArrayList<>();
        if (listaSolicitudesTrabajador != null) {
            for (RnGcNomSolicitudTrabajadorTbl recibo : listaSolicitudesTrabajador) {
                if (recibo.getTrabajadorId() != null) {
                    ids.add(recibo.getTrabajadorId().getId());
                }
            }
        }
        return ids;
    }

    /** Agrega a la nómina el trabajador elegido en el buscador. */
    public void agregarPorNumeroEmpleado() {
        if (trabajadorPorNumero == null) {
            JsfUtil.addErrorMessage("Busca y elige un trabajador de la lista.");
            return;
        }
        selectedTrabajadorId = trabajadorPorNumero;
        agregarTrabajador();
        trabajadorPorNumero = null;
    }

    /** Abre la ventana «Buscar»: los trabajadores de la cuenta que todavía no están en la nómina. */
    public void prepararBuscarTrabajadores() {
        List<Integer> enNomina = idsEnNomina();
        trabajadoresDisponibles = new ArrayList<>();
        for (RnGcTrabajadoresTbl t : trabajadoresFacade.trabajadoresCreadoPor(usuarioFirmado.obtenerIdUsuario())) {
            if (!enNomina.contains(t.getId())) {
                trabajadoresDisponibles.add(t);
            }
        }
        trabajadoresElegidos = new ArrayList<>();
        trabajadoresFiltrados = null;
    }

    /** Agrega a la nómina todos los marcados en la ventana «Buscar» y dice cuántos entraron. */
    public void agregarElegidos() {
        if (trabajadoresElegidos == null || trabajadoresElegidos.isEmpty()) {
            JsfUtil.addErrorMessage("Marca al menos un trabajador.");
            return;
        }
        int agregados = 0;
        for (RnGcTrabajadoresTbl t : trabajadoresElegidos) {
            String error = agregar(t);
            if (error == null) {
                agregados++;
            } else {
                JsfUtil.addErrorMessage(error);
                if (SIN_RECIBOS.equals(error)) {
                    break;
                }
            }
        }
        if (agregados > 0) {
            JsfUtil.addSuccessMessage(agregados == 1 ? "Se agregó 1 trabajador a la nómina."
                    : "Se agregaron " + agregados + " trabajadores a la nómina.");
        }
        prepararBuscarTrabajadores();
    }

    public List<RnGcTrabajadoresTbl> getTrabajadoresDisponibles() {
        return trabajadoresDisponibles;
    }

    private List<RnGcTrabajadoresTbl> trabajadoresFiltrados;

    public List<RnGcTrabajadoresTbl> getTrabajadoresFiltrados() {
        return trabajadoresFiltrados;
    }

    public void setTrabajadoresFiltrados(List<RnGcTrabajadoresTbl> trabajadoresFiltrados) {
        this.trabajadoresFiltrados = trabajadoresFiltrados;
    }

    public List<RnGcTrabajadoresTbl> getTrabajadoresElegidos() {
        return trabajadoresElegidos;
    }

    public void setTrabajadoresElegidos(List<RnGcTrabajadoresTbl> trabajadoresElegidos) {
        this.trabajadoresElegidos = trabajadoresElegidos;
    }

// Cargar datos existentes
    public void cargarLineas() {
        if (selected != null && selected.getId() != null) {
            List<RnGcNomSolicitudesLineasTbl> percepciones = solicitudLineasFacade.obtenerPercepcionesConTipoRegistro(selected.getId());
            listaPercepciones = percepciones != null ? percepciones : new ArrayList<>();

            List<RnGcNomSolicitudesLineasTbl> deducciones = solicitudLineasFacade.obtenerDeduccionesConTipoRegistro(selected.getId());
            listaDeducciones = deducciones != null ? deducciones : new ArrayList<>();

            List<RnGcNomSolicitudesLineasTbl> incapacidades = solicitudLineasFacade.obtenerIncapacidadConTipoRegistro(selected.getId());
            listaIncapacidad = incapacidades != null ? incapacidades : new ArrayList<>();

            List<RnGcNomSolicitudesLineasTbl> otrosPagos = solicitudLineasFacade.obtenerOtrosPagosConTipoRegistro(selected.getId());
            listaOtrosPagos = otrosPagos != null ? otrosPagos : new ArrayList<>();
        } else {
            listaPercepciones = new ArrayList<>();
            listaDeducciones = new ArrayList<>();
            listaIncapacidad = new ArrayList<>();
            listaOtrosPagos = new ArrayList<>();
        }
    }

// Agregar una nueva percepción vacía
    public void agregarPercepcion() {
        RnGcNomSolicitudesLineasTbl nueva = new RnGcNomSolicitudesLineasTbl();
        nueva.setSolicitudTrabajadorId(selected.getId());
        nueva.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        nueva.setUltimaFechaActualizacion(new Date());
        nueva.setFechaCreacion(new Date());
        nueva.setTipoRegistro("PERCEPCION");
        listaPercepciones.add(nueva);
    }

// Agregar una nueva deducción vacía
    public void agregarDeduccion() {
        RnGcNomSolicitudesLineasTbl nueva = new RnGcNomSolicitudesLineasTbl();
        nueva.setSolicitudTrabajadorId(selected.getId());
        nueva.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        nueva.setUltimaFechaActualizacion(new Date());
        nueva.setFechaCreacion(new Date());
        nueva.setTipoRegistro("DEDUCCION");
        listaDeducciones.add(nueva);
    }

    // Agregar una nueva incapacidad vacía
    public void agregarIncapacidad() {
        RnGcNomSolicitudesLineasTbl nueva = new RnGcNomSolicitudesLineasTbl();
        nueva.setSolicitudTrabajadorId(selected.getId());
        nueva.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        nueva.setUltimaFechaActualizacion(new Date());
        nueva.setFechaCreacion(new Date());
        nueva.setTipoRegistro("INCAPACIDAD");
        listaIncapacidad.add(nueva);
    }

    // Agregar una nueva incapacidad vacía
    public void agregarOtroPago() {
        RnGcNomSolicitudesLineasTbl nueva = new RnGcNomSolicitudesLineasTbl();
        nueva.setSolicitudTrabajadorId(selected.getId());
        nueva.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        nueva.setUltimaFechaActualizacion(new Date());
        nueva.setFechaCreacion(new Date());
        nueva.setTipoRegistro("OTROS PAGOS");
        listaOtrosPagos.add(nueva);
    }

// Eliminar percepción
    public void eliminarPercepcion(RnGcNomSolicitudesLineasTbl item) {
        LineasConcepto.quitar(listaPercepciones, item, percepcionesEliminadas);
    }

    public void eliminarDeduccion(RnGcNomSolicitudesLineasTbl item) {
        LineasConcepto.quitar(listaDeducciones, item, deduccionesEliminadas);
    }

    public void eliminarIncapacidad(RnGcNomSolicitudesLineasTbl item) {
        LineasConcepto.quitar(listaIncapacidad, item, incapacidadEliminadas);
    }

    public void eliminarOtroPago(RnGcNomSolicitudesLineasTbl item) {
        LineasConcepto.quitar(listaOtrosPagos, item, otrosPagosEliminadas);
    }

    private RnGcNomSolicitudesLineasTbl clonarLinea(RnGcNomSolicitudesLineasTbl original) {
        RnGcNomSolicitudesLineasTbl copia = new RnGcNomSolicitudesLineasTbl();
        copia.setId(original.getId()); // puedes omitir si vas a insertar como nuevo
        copia.setSolicitudTrabajadorId(original.getSolicitudTrabajadorId());
        copia.setTipoClave(original.getTipoClave());
        copia.setTipoConcepto(original.getTipoConcepto());
        copia.setTotalGravado(original.getTotalGravado());
        copia.setTotalExento(original.getTotalExento());
        // Agrega otros campos si hay más
        return copia;
    }

    /** El recibo elegido es de una nómina de gobierno con ingresos mixtos (lleva MontoRecursoPropio). */
    public boolean isIngresosMixtos() {
        if (selected == null || selected.getSolicitudId() == null || selected.getSolicitudId().getPeriodoNominaId() == null) {
            return false;
        }
        RnGcNomNominasTbl nomina = selected.getSolicitudId().getPeriodoNominaId().getNominaId();
        return nomina != null && nomina.getOrigenRecursoId() != null
                && mx.com.rocketnegocios.util.EntidadSncfNomina.MIXTOS.equals(nomina.getOrigenRecursoId().getCveOrigenRecurso());
    }

    public void prepararEdicionPercepcionesDeducciones() {
        System.out.println("Cargando deducciones...");
        cargarLineas(); // ✅ Asegura que cargas los datos antes de clonar
        System.out.println(".../Iniciando..");
        // Clonar listas actuales
        this.percepcionesOriginal = new ArrayList<>();
        for (RnGcNomSolicitudesLineasTbl p : listaPercepciones) {
            this.percepcionesOriginal.add(clonarLinea(p));
        }

        this.deduccionesOriginal = new ArrayList<>();
        for (RnGcNomSolicitudesLineasTbl d : listaDeducciones) {
            this.deduccionesOriginal.add(clonarLinea(d));
        }

        this.incapacidadOriginal = new ArrayList<>();
        for (RnGcNomSolicitudesLineasTbl i : listaIncapacidad) {
            this.incapacidadOriginal.add(clonarLinea(i));
        }

        this.otrosPagosOriginal = new ArrayList<>();
        for (RnGcNomSolicitudesLineasTbl i : listaOtrosPagos) {
            this.otrosPagosOriginal.add(clonarLinea(i));
        }

        // Limpiar posibles eliminaciones anteriores
        percepcionesEliminadas.clear();
        deduccionesEliminadas.clear();
        incapacidadEliminadas.clear();
        otrosPagosEliminadas.clear();
    }

    /** Revisa el UUID del recibo que se sustituye y lo deja como está guardado en su CFDI. */
    private boolean revisarReciboQueSustituye() {
        if (selected == null) {
            return true;
        }
        String uuid = selected.getUuidSustituye() == null ? "" : selected.getUuidSustituye().trim();
        RnGcCfdisTbl anterior = uuid.isEmpty() ? null : cfdisFacade.obtenerPorUuid(uuid);
        String error = SustitucionNomina.revisar(uuid, anterior, usuarioFirmado.obtenerIdUsuario(),
                selected.getTrabajadorId() == null ? null : selected.getTrabajadorId().getRfc());
        if (error != null) {
            JsfUtil.addErrorMessage(error);
            return false;
        }
        selected.setUuidSustituye(anterior == null ? null : anterior.getUuid());
        return true;
    }

    public void cancelarCambiosPercepcionesDeducciones() {
        this.listaPercepciones = percepcionesOriginal != null ? new ArrayList<>(percepcionesOriginal) : new ArrayList<>();
        this.listaDeducciones = deduccionesOriginal != null ? new ArrayList<>(deduccionesOriginal) : new ArrayList<>();
        this.listaIncapacidad = listaIncapacidad != null ? new ArrayList<>(incapacidadOriginal) : new ArrayList<>();
        this.listaOtrosPagos = listaOtrosPagos != null ? new ArrayList<>(otrosPagosOriginal) : new ArrayList<>();
        if (selected != null) {
            selected.setUltimoSueldoMensOrd(ultimoSueldoOriginal);
            selected.setMontoRecursoPropio(montoRecursoPropioOriginal);
            selected.setUuidSustituye(uuidSustituyeOriginal);
            selected.setNumAnosServicio(numAnosServicioOriginal);
            selected.setIngresoAcumulable(ingresoAcumulableOriginal);
            selected.setIngresoNoAcumulable(ingresoNoAcumulableOriginal);
        }
        percepcionesEliminadas.clear();
        deduccionesEliminadas.clear();
        incapacidadEliminadas.clear();
        otrosPagosEliminadas.clear();
    }

    public void guardarLineas() {
        for (RnGcNomSolicitudesLineasTbl p : listaPercepciones) {
            System.out.println("Id: " + p.getId());
            System.out.println("SolicitudTrabajadorId: " + p.getSolicitudTrabajadorId());
            System.out.println("TipoClave: " + p.getTipoClave());
            System.out.println("TipoConcepto: " + p.getTipoConcepto());
            System.out.println("TotalGravado: " + p.getTotalGravado());
            System.out.println("TotalExento: " + p.getTotalExento());
            System.out.println("FechaCreacion: " + p.getFechaCreacion());
            System.out.println("UltimaFechaActualizacion: " + p.getUltimaFechaActualizacion());
            System.out.println("-------------------------");
            solicitudLineasFacade.edit(p);
        }

        for (RnGcNomSolicitudesLineasTbl d : listaDeducciones) {
            solicitudLineasFacade.edit(d);
        }

        for (RnGcNomSolicitudesLineasTbl i : listaIncapacidad) {
            solicitudLineasFacade.edit(i);
        }

        for (RnGcNomSolicitudesLineasTbl d : listaOtrosPagos) {
            solicitudLineasFacade.edit(d);
        }

        for (RnGcNomSolicitudesLineasTbl p : percepcionesEliminadas) {
            solicitudLineasFacade.remove(p);
        }

        for (RnGcNomSolicitudesLineasTbl d : deduccionesEliminadas) {
            solicitudLineasFacade.remove(d);
        }

        for (RnGcNomSolicitudesLineasTbl i : incapacidadEliminadas) {
            solicitudLineasFacade.remove(i);
        }

        for (RnGcNomSolicitudesLineasTbl i : otrosPagosEliminadas) {
            solicitudLineasFacade.remove(i);
        }

        // Limpiar las listas temporales
        percepcionesOriginal = null;
        deduccionesOriginal = null;
        incapacidadOriginal = null;
        otrosPagosOriginal = null;
        percepcionesEliminadas.clear();
        deduccionesEliminadas.clear();
        incapacidadEliminadas.clear();
        otrosPagosEliminadas.clear();

        JsfUtil.addSuccessMessage("Percepciones y deducciones actualizadas.");
    }

// Guardar cambios
    public void guardarLineasEditadas() {
        if (!revisarReciboQueSustituye()) {
            FacesContext.getCurrentInstance().validationFailed(); // el diálogo sigue abierto
            return;
        }
        // Las filas guardadas que se quitaron en el diálogo se borran de la BD.
        for (List<RnGcNomSolicitudesLineasTbl> eliminadas : Arrays.asList(percepcionesEliminadas,
                deduccionesEliminadas, incapacidadEliminadas, otrosPagosEliminadas)) {
            for (RnGcNomSolicitudesLineasTbl linea : eliminadas) {
                solicitudLineasFacade.remove(linea);
            }
            eliminadas.clear();
        }
        boolean faltanHoras = false;
        for (RnGcNomSolicitudesLineasTbl p : listaPercepciones) {
            faltanHoras |= HorasExtraNomina.limpiarOFaltan(p);
            solicitudLineasFacade.edit(p);
        }
        if (faltanHoras) {
            JsfUtil.addWarningMessage("A la percepción 019 le faltan los días, el tipo o el número de horas extra; sin ellos no se puede timbrar.");
        }
        for (RnGcNomSolicitudesLineasTbl d : listaDeducciones) {
            solicitudLineasFacade.edit(d);
        }
        for (RnGcNomSolicitudesLineasTbl i : listaIncapacidad) {
            solicitudLineasFacade.edit(i);
        }
        for (RnGcNomSolicitudesLineasTbl o : listaOtrosPagos) {
            solicitudLineasFacade.edit(o);
        }
        if (selected != null && selected.getId() != null) {
            // Totales del recibo (lista, vista previa y cancelación) con las líneas como quedaron.
            mx.com.rocketnegocios.util.TotalesReciboNomina.aplicar(selected,
                    solicitudLineasFacade.obtenerPercepcionesConTipoRegistro(selected.getId()),
                    solicitudLineasFacade.obtenerDeduccionesConTipoRegistro(selected.getId()),
                    solicitudLineasFacade.obtenerOtrosPagosConTipoRegistro(selected.getId()));
            getFacade().edit(selected); // también el último sueldo mensual ordinario (indemnización)
        }
        JsfUtil.addSuccessMessage("Percepciones y deducciones actualizadas.");
        String aviso = getAvisoIndemnizacionRecibo();
        if (aviso != null) {
            JsfUtil.addWarningMessage("Aviso: " + aviso);
        }

    }

    ///
    public RnGcNomSolicitudTrabajadorTbl getSelected() {
        return selected;
    }

    public void setSelected(RnGcNomSolicitudTrabajadorTbl selected) {
        this.selected = selected;
        // Aquí y no en prepararEdicion...: el actionListener del lápiz corre antes que este action.
        ultimoSueldoOriginal = selected != null ? selected.getUltimoSueldoMensOrd() : null;
        montoRecursoPropioOriginal = selected != null ? selected.getMontoRecursoPropio() : null;
        uuidSustituyeOriginal = selected != null ? selected.getUuidSustituye() : null;
        numAnosServicioOriginal = selected != null ? selected.getNumAnosServicio() : null;
        ingresoAcumulableOriginal = selected != null ? selected.getIngresoAcumulable() : null;
        ingresoNoAcumulableOriginal = selected != null ? selected.getIngresoNoAcumulable() : null;
        cargarPercepcionesYDeducciones();
    }

    public void cargarPercepcionesYDeducciones() {
        if (selected != null && selected.getId() != null) {
            listaPercepciones = solicitudLineasFacade.obtenerPercepciones(selected.getId());
            listaDeducciones = solicitudLineasFacade.obtenerDeducciones(selected.getId());
            listaIncapacidad = solicitudLineasFacade.obtenerIncapacidad(selected.getId());
        } else {
            listaPercepciones = new ArrayList<>();
            listaDeducciones = new ArrayList<>();
            listaIncapacidad = new ArrayList<>();
        }
    }

    public RnGcCfdisTbl getCfdisId() {
        if (cfdisId == null) {
            this.cfdisId = new RnGcCfdisTbl();
        }
        return cfdisId;
    }

    public void setCfdisId(RnGcCfdisTbl cfdisId) {
        this.cfdisId = cfdisId;
    }

    public RnGcCfdisTbl getCfdisId2() {
        if (cfdisId2 == null) {
            this.cfdisId2 = new RnGcCfdisTbl();
        }
        return cfdisId2;
    }

    public void setCfdisId2(RnGcCfdisTbl cfdisId2) {
        this.cfdisId2 = cfdisId2;
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    public StreamedContent getDownLoadFileXml() {
        return downLoadFileXml;
    }

    public void setDownLoadFileXml(StreamedContent downLoadFileXml) {
        this.downLoadFileXml = downLoadFileXml;
    }

    public StreamedContent getDownLoadFileNomina() {
        return downLoadFileNomina;
    }

    public void setDownLoadFileNomina(StreamedContent downLoadFileNomina) {
        this.downLoadFileNomina = downLoadFileNomina;
    }

    public File getArchivoXmlTimbrado() {
        return archivoXmlTimbrado;
    }

    public void setArchivoXmlTimbrado(File archivoXmlTimbrado) {
        this.archivoXmlTimbrado = archivoXmlTimbrado;
    }

    protected void setEmbeddableKeys() {
    }

    protected void initializeEmbeddableKey() {
    }

    public List<RnGcNomSolicitudTrabajadorTbl> getSeleccionados() {
        return seleccionados;
    }

    public void setSeleccionados(List<RnGcNomSolicitudTrabajadorTbl> seleccionados) {
        this.seleccionados = seleccionados;
    }

    private RnGcNomSolicitudTrabajadorTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcNomSolicitudTrabajadorTbl prepareCreate() {
        selected = new RnGcNomSolicitudTrabajadorTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void create() {
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomSolicitudTrabajadorTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public void update() {
        persist(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomSolicitudTrabajadorTblUpdated"));
    }

    public void destroy() {
        persist(PersistAction.DELETE, ResourceBundle.getBundle("/Bundle").getString("RnGcNomSolicitudTrabajadorTblDeleted"));
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public List<RnGcNomSolicitudTrabajadorTbl> getItems() {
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

    public RnGcNomSolicitudTrabajadorTbl getRnGcNomSolicitudTrabajadorTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcNomSolicitudTrabajadorTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcNomSolicitudTrabajadorTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcNomSolicitudTrabajadorTbl.class)
    public static class RnGcNomSolicitudTrabajadorTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcNomSolicitudTrabajadorTblController controller = (RnGcNomSolicitudTrabajadorTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcNomSolicitudTrabajadorTblController");
            return controller.getRnGcNomSolicitudTrabajadorTbl(getKey(value));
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
            if (object instanceof RnGcNomSolicitudTrabajadorTbl) {
                RnGcNomSolicitudTrabajadorTbl o = (RnGcNomSolicitudTrabajadorTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcNomSolicitudTrabajadorTbl.class.getName()});
                return null;
            }
        }
    }

    public List<RnGcNomSolicitudTrabajadorTbl> getListaSolicitudesTrabajador() {
        return listaSolicitudesTrabajador;
    }

    public void setListaSolicitudesTrabajador(List<RnGcNomSolicitudTrabajadorTbl> listaSolicitudesTrabajador) {
        this.listaSolicitudesTrabajador = listaSolicitudesTrabajador;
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

    public void validarYObtenerSolicitudesTrabajador(RnGcNomNominasTbl selected) {
        if (validarCurpUsuario()) {
            obtenerSolicitudesTrabajador(selected);
        } else {
            FacesContext.getCurrentInstance().validationFailed();
        }
    }

    public void obtenerSolicitudesTrabajador(RnGcNomNominasTbl nominaId) {

        solicitud = new RnGcNomSolicitudesTbl();
        trabajadorCfdi = new RnGcNomTrabajadorCfdisTbl();
        cfdisId = new RnGcCfdisTbl();
        cfdisId2 = new RnGcCfdisTbl();
        archivo = new RnGcArchivosTbl();
        timbre = new ArrayList<>();
        folioSerie = new ArrayList<>();
        solicitud = solicitudFacade.obtenerXNomina(nominaId.getId());
        listaSolicitudesTrabajador = new ArrayList<>();
        listaSolicitudesTrabajador = getFacade().obtenerXSolicitud(solicitud);
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId.setTipoComprobante("N");
        cfdisId.setUsoCfdi("CN01");
        cfdisId.setMoneda("MXN");
        cfdisId.setFormaPago("99");
        cfdisId.setMetodoPago("PUE");
        usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        System.out.println("=== DATOS DEL USUARIO ===");
        System.out.println("ID: " + usuarioFirmado.obtenerIdUsuario());
        System.out.println("RFC: " + usuario.getRfc());
        cfdisId.setNombreEmisor(usuario.getNombreCompleto());
        cfdisId.setRfcEmisor(usuario.getRfc());
        archivo.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setFechaCreacion(new Date());
        archivo.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setUltimaFechaActualizacion(new Date());
        trabajadorCfdi.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        trabajadorCfdi.setFechaCreacion(new Date());
        trabajadorCfdi.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        trabajadorCfdi.setUltimaFechaActualizacion(new Date());
        timbre = timbresFacade.obtenerTimbre("Proveedor", usuario);
        seleccionados = new ArrayList<>();
        System.out.println("Timbres obtenidos:");

        if (timbre != null && !timbre.isEmpty()) {
            for (RnGcTimbresTbl t : timbre) {
                System.out.println("ID: " + t.getId());
                System.out.println("Timbres Totales: " + t.getTimbresTotal());
                System.out.println("Timbres Usados: " + t.getTimbresUsados());
                System.out.println("Timbres Restantes: " + t.getTimbresRestantes());
                System.out.println("Proveedor: " + t.getProveedor());
                System.out.println("Usuario ID: " + t.getUsuarioId());
                System.out.println("----------------------------------");
            }
        } else {
            System.out.println("No se encontraron timbres.");
        }

    }

    /**
     * R5, R8 y R17: el XML sellado se mandó al PAC y no regresó timbre. Puede haber timbrado, así que
     * se guarda ese mismo XML en el CFDI («Sin respuesta PAC») y el recibo queda con estatus "P":
     * al volver a timbrarlo se reenvía igual, sin volver a sellar (F1, el PAC lo recuerda 100 días).
     */
    private void guardarPendiente(RnGcNomSolicitudTrabajadorTbl soliTrabajador, String xmlSellado, String motivo) {
        String respuesta = "Sin timbre: " + motivo + ". Se reenviará el mismo XML.";
        errorXsd = "No se recibió el timbre: " + motivo + ". Se guardó el XML enviado; vuelva a timbrar este recibo"
                + " para reenviarlo igual (si ya estaba timbrado, el PAC regresa el mismo timbre y no lo cobra).";
        Logger log = Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName());
        log.log(Level.SEVERE, "Recibo sin timbre ({0}). XML sellado enviado: {1}", new Object[]{motivo, xmlSellado});
        try {
            cfdisId.setXmlTrama(xmlSellado);
            cfdisId.setEstatus(CFDI_SIN_RESPUESTA);
            cfdisId.setRespuestaTimbrado(respuesta.length() > 250 ? respuesta.substring(0, 250) : respuesta);
            cfdisId = cfdisFacade.refreshFromDB(cfdisId);
            trabajadorCfdi.setSolicitudTrabajdorId(soliTrabajador);
            trabajadorCfdi.setCfdiId(cfdisId);
            trabajadorCfdi = trabajadorCfdiFacade.refreshFromDB(trabajadorCfdi);
            soliTrabajador.setEstatus(ESTATUS_PENDIENTE_PAC);
            ejbFacade.refreshFromDB(soliTrabajador);
        } catch (Exception eGuardar) {
            log.log(Level.SEVERE, "No se pudo guardar el XML sellado del recibo sin timbre", eGuardar);
            errorXsd = "No se recibió el timbre (" + motivo + ") y no se pudo guardar el XML enviado. Antes de volver a"
                    + " timbrar, avise a soporte: el XML enviado quedó en el log del servidor.";
        }
    }

    /**
     * R5: reenvía al PAC el XML sellado que quedó guardado sin timbre, sin volver a sellarlo. Usa el
     * mismo CFDI, así que al timbrar se actualiza ese registro.
     */
    private boolean reenviarPendiente(RnGcNomSolicitudTrabajadorTbl soliTrabajador) throws Exception {
        RnGcNomTrabajadorCfdisTbl liga = trabajadorCfdiFacade.obtenerXSoliTrabajdorId(soliTrabajador.getId());
        if (liga == null || liga.getCfdiId() == null || liga.getCfdiId().getXmlTrama() == null
                || liga.getCfdiId().getXmlTrama().trim().isEmpty()) {
            errorXsd = "el recibo quedó sin timbre, pero no se encontró el XML enviado. Avise a soporte antes de volver a timbrarlo.";
            return false;
        }
        cfdisId = liga.getCfdiId();
        trabajadorCfdi = liga;
        File enviado = ImagenesImpreso.temporal(".xml");
        try {
            Files.write(enviado.toPath(), cfdisId.getXmlTrama().getBytes(StandardCharsets.UTF_8));
            return timbra(enviado.getPath(), cadenaOriginalDe(enviado), soliTrabajador);
        } finally {
            ImagenesImpreso.borrar(enviado);
        }
    }

    /** Cadena original del XML con la hoja del SAT (la misma que se usa al sellar). */
    private String cadenaOriginalDe(File xml) throws Exception {
        File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0.xslt"));
        ByteArrayOutputStream cadena = new ByteArrayOutputStream();
        TransformerFactory.newInstance().newTransformer(new StreamSource(xslt))
                .transform(new StreamSource(xml), new StreamResult(cadena));
        return new String(cadena.toByteArray(), StandardCharsets.UTF_8);
    }

    /**
     * R6: el recibo ya se timbró, pero falló el guardado posterior (timbres, folio, CFDI, archivo).
     * Guarda lo esencial (el CFDI con su UUID y XML, su liga con el recibo y el archivo) y marca el
     * recibo con estatus "T" para que no se vuelva a timbrar. El XML timbrado siempre queda en el log
     * por si algún paso no se pudo guardar.
     */
    private void marcarTimbradoTrasError(RnGcNomSolicitudTrabajadorTbl soliTrabajador, String uuid) {
        Logger log = Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName());
        log.log(Level.SEVERE, "Recibo timbrado con UUID {0} con error al guardar. XML timbrado: {1}",
                new Object[]{uuid, cfdisId.getXmlTrama()});
        try {
            cfdisId = cfdisFacade.refreshFromDB(cfdisId);
            trabajadorCfdi.setSolicitudTrabajdorId(soliTrabajador);
            trabajadorCfdi.setCfdiId(cfdisId);
            trabajadorCfdi = trabajadorCfdiFacade.refreshFromDB(trabajadorCfdi);
            if (archivo.getArchivoXml() != null) {
                archivo.setCfdiId(cfdisId);
                archivo = archivoFacade.refreshFromDB(archivo);
            }
        } catch (Exception eGuardar) {
            log.log(Level.SEVERE, "No se pudo guardar el CFDI del recibo timbrado con UUID " + uuid, eGuardar);
        }
        try {
            soliTrabajador.setEstatus("T");
            ejbFacade.refreshFromDB(soliTrabajador);
        } catch (Exception eGuardar) {
            log.log(Level.SEVERE, "No se pudo marcar con \"T\" el recibo timbrado con UUID " + uuid, eGuardar);
        }
    }

    public void inicializarDatos() {
        cfdisId = new RnGcCfdisTbl();
        archivo = new RnGcArchivosTbl();
        folioSerie = new ArrayList<>();
        trabajadorCfdi = new RnGcNomTrabajadorCfdisTbl();
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId.setTipoComprobante("N");
        cfdisId.setUsoCfdi("CN01");
        cfdisId.setMoneda("MXN");
        cfdisId.setFormaPago("99");
        cfdisId.setMetodoPago("PUE");
        usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setNombreEmisor(usuario.getNombreCompleto());
        cfdisId.setRfcEmisor(usuario.getRfc());
        archivo.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setFechaCreacion(new Date());
        archivo.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setUltimaFechaActualizacion(new Date());
        trabajadorCfdi.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        trabajadorCfdi.setFechaCreacion(new Date());
        trabajadorCfdi.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        trabajadorCfdi.setUltimaFechaActualizacion(new Date());
        seleccionados = new ArrayList<>();
    }

    public File crearZip(List<File> archivos, String nombreZip) throws IOException {
        File zipFile = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/descargas/" + nombreZip));
        try (FileOutputStream fos = new FileOutputStream(zipFile);
                ZipOutputStream zos = new ZipOutputStream(fos)) {
            for (File archivo : archivos) {
                try (FileInputStream fis = new FileInputStream(archivo)) {
                    ZipEntry zipEntry = new ZipEntry(archivo.getName());
                    zos.putNextEntry(zipEntry);
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, length);
                    }
                }
            }
        }
        return zipFile;
    }

    public void descargarTimbradosSeleccionados() throws IOException {

        if (seleccionados == null || seleccionados.isEmpty()) {
            JsfUtil.addErrorMessage("No hay registros seleccionados");
            return;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(baos);

        int totalArchivos = 0; // 🔹 contador real

        try {

            for (RnGcNomSolicitudTrabajadorTbl soliTrabajador : seleccionados) {

                if ("T".equals(soliTrabajador.getEstatus())) {
                    continue;
                }

                //String estatusTimbrado = estatusCfdi(soliTrabajador);
                /*System.out.println("Estatus timbrado: " + estatusTimbrado);
                if (!"Timbrado de forma correcta".equals(estatusTimbrado)) {
                    continue; // pasa al siguiente elemento del for
                }*/
                RnGcNomTrabajadorCfdisTbl trabajadorCfdi
                        = trabajadorCfdiFacade.obtenerXSoliTrabajdorId(soliTrabajador.getId());

                if (trabajadorCfdi == null || trabajadorCfdi.getCfdiId() == null) {
                    continue;
                }

                RnGcArchivosTbl archivo
                        = archivoFacade.obtenerArchivoPorCfdiId(
                                trabajadorCfdi.getCfdiId().getId()
                        );

                if (archivo == null) {
                    continue;
                }
                //System.out.println("Se encontro archivos timbrado: " + estatusTimbrado);
                RnGcTrabajadoresTbl trabajador
                        = trabajadoresFacade.obtenerPorId(
                                soliTrabajador.getTrabajadorId().getId()
                        );

                if (trabajador == null) {
                    continue;
                }

                String nombreCompleto = trabajador.getNombre() + "_"
                        + trabajador.getApPaterno() + "_"
                        + trabajador.getApMaterno();

                nombreCompleto = nombreCompleto.replaceAll("[^a-zA-Z0-9]", "_");

                String fechaFormateada
                        = new SimpleDateFormat("yyyy_MM_dd").format(new Date());

                String nombreBase = nombreCompleto + "_" + fechaFormateada;
                System.out.println("Nombre_archivo: " + nombreBase);
                // XML
                if (archivo.getArchivoXml() != null) {
                    ZipEntry xmlEntry = new ZipEntry(nombreBase + ".xml");
                    zos.putNextEntry(xmlEntry);
                    zos.write(archivo.getArchivoXml());
                    zos.closeEntry();
                    totalArchivos++;
                }

                // PDF
                if (archivo.getArchivoPdf() != null) {
                    ZipEntry pdfEntry = new ZipEntry(nombreBase + ".pdf");
                    zos.putNextEntry(pdfEntry);
                    zos.write(archivo.getArchivoPdf());
                    zos.closeEntry();
                    totalArchivos++;
                }
            }

            zos.finish();
            zos.close();

            // 🔥 VALIDACIÓN CLAVE
            if (totalArchivos == 0) {
                JsfUtil.addErrorMessage("El ZIP está vacío. No se encontró ningún archivo de los elementos seleccionados.");
                return;
            }

            // 🔹 Solo aquí enviamos al navegador
            FacesContext fc = FacesContext.getCurrentInstance();
            HttpServletResponse response
                    = (HttpServletResponse) fc.getExternalContext().getResponse();

            response.reset();
            response.setContentType("application/zip");
            response.setHeader("Content-Disposition", "attachment; filename=Timbrados.zip");
            response.setContentLength(baos.size());

            response.getOutputStream().write(baos.toByteArray());
            response.getOutputStream().flush();

            fc.responseComplete();

        } catch (Exception e) {
            e.printStackTrace();
            JsfUtil.addErrorMessage("Error al generar el ZIP: " + e.getMessage());
        }
    }

    public void obtenerSeleccionados() throws ParseException, IOException {
        archivosZipGlobal.clear();
        List<File> archivosGenerados = new ArrayList<>();
        // CTR-15.3: cada trabajador se procesa aislado; si uno falla, el resto del lote sigue
        int timbrados = 0;
        List<String> errores = new ArrayList<>();
        try {
            // CTR-12: "Timbrar Nómina" es manual. Si el RFC de la cuenta está como Presunto o
            // Definitivo no se timbra nada; los trabajadores en lista ya se avisaron y el usuario
            // confirmó en revisarAntesDeTimbrarLote(), así que aquí no se omiten.
            RevisionListaNegraLote<RnGcNomSolicitudTrabajadorTbl> revision = revisarListaNegra(seleccionados, false);
            errores.addAll(revision.getAvisos());
            //  if (timbre != null && !timbre.isEmpty()) {
            Integer folio1 = 0;
            for (RnGcNomSolicitudTrabajadorTbl soliTrabajador : revision.getATimbrar()) {
              // A1: el error de esquema es de este trabajador; crearXML puede fallar antes de timbra.
              errorXsd = null;
              avisoIndemnizacion = null;
              try {
                // R5: un recibo "P" ya tiene su XML sellado (y su folio); se reenvía ese mismo.
                boolean reenvio = ESTATUS_PENDIENTE_PAC.equals(soliTrabajador.getEstatus());
                if (!reenvio) {
                    if (cfdisId2.getSerie() != null) {
                        cfdisId.setSerie(cfdisId2.getSerie());
                    }
                    if (cfdisId2.getFolio() != null) {
                        cfdisId.setFolio(cfdisId2.getFolio() + folio1);
                    }
                    folio1 = folio1 + 1;
                    cfdisId.setClaveRegimenFiscal(cfdisId2.getClaveRegimenFiscal());
                    cfdisId.setCertificados_Id(cfdisId2.getCertificados_Id());
                    cfdisId.setFechaExpedicion(cfdisId2.getFechaExpedicion());
                    cfdisId.setLugarExpedicion(cfdisId2.getLugarExpedicion());
                    // CondicionesDePago no debe existir en el CFDI de nómina (guía de llenado).
                    cfdisId.setCondicionPago(null);
                }
                //File archivoXml = crearXML(soliTrabajador);
                System.out.println("=== CONDICION CFDI ====");
                boolean timbro = reenvio ? reenviarPendiente(soliTrabajador) : crearXML(soliTrabajador);
                // El folio del XML sellado ya se usó si timbró o si quedó guardado para reenviarlo.
                if (!reenvio && (timbro || ESTATUS_PENDIENTE_PAC.equals(soliTrabajador.getEstatus()))) {
                    avanzarFolio();
                }
                if (timbro) {
                    System.out.println("Timbrado Correctamente");
                    if (avisoIndemnizacion != null) {
                        errores.add(nombreTrabajador(soliTrabajador) + ": se timbró, pero " + avisoIndemnizacion);
                    }
                    // R15: un timbre menos por recibo timbrado. También al recuperar uno pendiente («307 - El CFDI
                    // contiene un timbre previo»): el PAC cobró el primer envío y reembolsa el repetido, y el
                    // sistema no descontó nada mientras el recibo estuvo pendiente.
                    RnGcTimbresTbl timbreCuenta = timbre != null && !timbre.isEmpty() ? timbre.get(0) : null;
                    if (TimbradoUtil.descontarSiTimbro(timbreCuenta, true)) {
                        timbresFacade.edit(timbreCuenta);
                    }
                    if (cfdisId.getUuid() != null) {
                        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                        trabajadorCfdi.setSolicitudTrabajdorId(soliTrabajador);
                        trabajadorCfdi.setCfdiId(cfdisId);
                        trabajadorCfdi = trabajadorCfdiFacade.refreshFromDB(trabajadorCfdi);
                        System.out.println("=== CONDICION CFDI ====");
                        // R1: el XML se guarda aunque falte el PDF; el correo solo sale con PDF.
                        if (archivo.getArchivoXml() != null) {
                            archivo.setCfdiId(cfdisId);
                            System.out.println("=== Guardndo ====");
                            System.out.println("=== ID Cfdis: " + cfdisId.getId());
                            archivo = archivoFacade.refreshFromDB(archivo);
                            System.out.println("=== Guardado en la base de datos ====");
                            if (archivo.getArchivoPdf() != null) {
                                enviarCorreo2(soliTrabajador, archivo);
                            }
                        }
                        if (pdfPendiente) {
                            errores.add(nombreTrabajador(soliTrabajador) + ": se timbró con UUID " + cfdisId.getUuid()
                                    + ", pero no se pudo generar el PDF. No lo vuelva a timbrar.");
                        }
                    }
                    soliTrabajador.setEstatus("T");
                    soliTrabajador = ejbFacade.refreshFromDB(soliTrabajador);
                    // Después de guardar la "T": si ese guardado falla, el catch todavía ve el UUID (R6).
                    inicializarDatos();
                    timbrados++;
                } else {
                    // R15: no timbró (XSD, reglas de nómina o rechazo del PAC): no se gasta timbre.
                    inicializarDatos();
                    errores.add(nombreTrabajador(soliTrabajador) + ": "
                            + (errorXsd != null ? errorXsd : "ocurrió un error durante el timbrado"));
                }
              } catch (Exception e) {
                e.printStackTrace();
                String uuidTimbrado = cfdisId.getUuid();
                if (TimbradoUtil.esUuid(uuidTimbrado)) {
                    // R6: el PAC ya timbró. Se marca "T" para que no se vuelva a timbrar y se avisa.
                    errores.add(nombreTrabajador(soliTrabajador) + ": se timbró con UUID " + uuidTimbrado
                            + ", pero faltó guardar parte de sus datos (" + e.getMessage() + "). No lo vuelva a timbrar; avise a soporte.");
                    marcarTimbradoTrasError(soliTrabajador, uuidTimbrado);
                } else {
                    errores.add(nombreTrabajador(soliTrabajador) + ": " + e.getMessage());
                }
                inicializarDatos();
              }
            }
            /*if (!archivosZipGlobal.isEmpty()) {
                descargarZip();
            }*/
            if (timbrados > 0) {
                JsfUtil.addSuccessMessage("Timbrados correctamente: " + timbrados);
            }
            for (String error : errores) {
                JsfUtil.addErrorMessage(error);
            }

        } catch (Exception e) {
            e.printStackTrace();
            JsfUtil.addErrorMessage("Error general durante el proceso: " + e.getMessage());
        } finally {
            // «Facturar» va por AJAX para que la tabla y los mensajes se actualicen; el ZIP de lo
            // timbrado se descarga después con el botón oculto descargarZipTimbrados (ver List.xhtml).
            if (archivosZipGlobal != null && !archivosZipGlobal.isEmpty()) {
                org.primefaces.PrimeFaces.current().ajax().addCallbackParam("hayZip", true);
            }
        }
    }

    /**
     * Último sueldo mensual ordinario (art. 95 LISR) para SeparacionIndemnizacion: el capturado en el
     * recibo o, si está vacío, el salario base diario × 30.
     */
    private static java.math.BigDecimal ultimoSueldoMensual(RnGcNomSolicitudTrabajadorTbl recibo) {
        return SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(recibo.getUltimoSueldoMensOrd(),
                recibo.getTrabajadorId() == null ? null : recibo.getTrabajadorId().getSalarioBase());
    }

    /**
     * Lo que va en SeparacionIndemnizacion si se dejan vacíos los campos del recibo seleccionado, con
     * las percepciones que se están editando. {@code null} si no hay 022, 023 ni 025.
     */
    public SeparacionIndemnizacionNomina.Calculo getIndemnizacionPropuesta() {
        if (selected == null || selected.getTrabajadorId() == null) {
            return null;
        }
        SeparacionIndemnizacionNomina.Calculo c = SeparacionIndemnizacionNomina.calcular(listaPercepciones,
                selected.getTrabajadorId().getFechaInicio(), selected.getFechaPago(), ultimoSueldoMensual(selected));
        return c.hayIndemnizacion() ? c : null;
    }

    /**
     * Cálculo de la indemnización como va en el XML: con los años e ingresos capturados en el recibo
     * cuando no están vacíos.
     */
    private SeparacionIndemnizacionNomina.Calculo calculoIndemnizacion(RnGcNomSolicitudTrabajadorTbl recibo,
            List<RnGcNomSolicitudesLineasTbl> percepciones) {
        return SeparacionIndemnizacionNomina.calcular(percepciones, recibo.getTrabajadorId().getFechaInicio(),
                recibo.getFechaPago(), ultimoSueldoMensual(recibo), recibo.getNumAnosServicio(),
                recibo.getIngresoAcumulable(), recibo.getIngresoNoAcumulable());
    }

    /**
     * Aviso de 90 UMA por año de servicio (art. 93, fr. XIII LISR) del recibo que se está editando, con
     * los mismos datos que irán al XML; {@code null} si no pasa o no hay indemnización. Se muestra antes
     * de timbrar para corregir el gravado y el ISR a tiempo.
     */
    public String getAvisoIndemnizacionRecibo() {
        if (selected == null || selected.getTrabajadorId() == null) {
            return null;
        }
        return calculoIndemnizacion(selected, listaPercepciones).getAviso();
    }

    /** Lo que se usará si el campo del recibo seleccionado se deja vacío: salario base × 30. */
    public java.math.BigDecimal getUltimoSueldoPropuesto() {
        return SeparacionIndemnizacionNomina.ultimoSueldoMensOrd(null,
                selected == null || selected.getTrabajadorId() == null ? null : selected.getTrabajadorId().getSalarioBase());
    }

    /** Sube en uno el folio de la serie del CFDI actual, si tiene serie y folio. */
    private void avanzarFolio() {
        if (cfdisId.getFolio() == null || SerieComprobante.efectiva(cfdisId.getSerie()) == null) {
            return;
        }
        RnGcFolioserieTbl folioSerieLocal = TimbradoUtil.primerFolio(obtenerFolioPorUsuarioSerie(cfdisId.getSerie()));
        if (folioSerieLocal != null && folioSerieLocal.getFolio() != null) {
            folioSerieLocal.setFolio(folioSerieLocal.getFolio() + 1);
            folioSerieLocal.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            folioSerieLocal.setUltimaFechaActualizacion(new Date());
            folioSerieFacade.edit(folioSerieLocal);
        }
    }

    /** Recibos del lote cuyo trabajador está en una lista; los muestra el diálogo de confirmación. */
    private List<String> alertaLoteListaNegra = new ArrayList<>();
    /** CTR-12.2: cuenta o trabajadores con episodios abiertos sin resolución; los muestra el mismo diálogo. */
    private List<CoincidenciaListaNegra> sinResolucionLoteListaNegra = new ArrayList<>();

    public List<String> getAlertaLoteListaNegra() {
        return alertaLoteListaNegra;
    }

    public List<CoincidenciaListaNegra> getSinResolucionLoteListaNegra() {
        return sinResolucionLoteListaNegra;
    }

    /** Aviso de «Facturar» y «Vista Previa» cuando no hay recibos marcados en la lista. */
    static final String SIN_RECIBOS_MARCADOS = "Marque al menos un recibo de la lista.";

    static boolean hayRecibosMarcados(List<RnGcNomSolicitudTrabajadorTbl> marcados) {
        return marcados != null && !marcados.isEmpty();
    }

    /**
     * Botón «Vista Previa»: valida el formulario por ajax para que, si falta un dato, el aviso salga
     * sin cerrar el diálogo. Si todo está bien, la página dispara la descarga (callback "continuar").
     */
    public void revisarAntesDeVistaPrevia() {
        if (!hayRecibosMarcados(seleccionados)) {
            JsfUtil.addErrorMessage(SIN_RECIBOS_MARCADOS);
            return;
        }
        org.primefaces.PrimeFaces.current().ajax().addCallbackParam("continuar", true);
    }

    /** Texto de la confirmación que se muestra al pulsar «Facturar», antes de mandar al PAC. */
    public String getConfirmarAntesDeTimbrar() {
        return TimbradoUtil.CONFIRMAR_ANTES_DE_TIMBRAR;
    }

    /** «Facturar»: sin recibos marcados avisa de una vez, antes de pedir la confirmación. */
    public void revisarMarcados() {
        if (hayRecibosMarcados(seleccionados)) {
            org.primefaces.PrimeFaces.current().ajax().addCallbackParam("continuar", true);
        } else {
            JsfUtil.addErrorMessage(SIN_RECIBOS_MARCADOS);
        }
    }

    /**
     * CTR-12, botón "Facturar" de "Timbrar Nómina" (manual). Si el RFC de la cuenta está como
     * Presunto o Definitivo, se bloquea. Si algún trabajador lo está, lista esos recibos y pregunta
     * "¿Timbrar de todas formas?". También pregunta si la cuenta o un trabajador ya no está vigente
     * pero tiene episodios abiertos sin resolución (CTR-12.2). Si no hay nada, la página dispara el timbrado (callback "continuar").
     * Sin recibos marcados se avisa y el diálogo sigue abierto.
     */
    public void revisarAntesDeTimbrarLote() {
        alertaLoteListaNegra = new ArrayList<>();
        sinResolucionLoteListaNegra = new ArrayList<>();
        if (!hayRecibosMarcados(seleccionados)) {
            JsfUtil.addErrorMessage(SIN_RECIBOS_MARCADOS);
            return;
        }
        RevisionListaNegraLote<RnGcNomSolicitudTrabajadorTbl> revision = revisarListaNegra(seleccionados, false);
        if (revision.isEmisorVigente()) {
            for (String aviso : revision.getAvisos()) {
                JsfUtil.addErrorMessage(aviso);
            }
            return;
        }
        if (revision.getEnLista().isEmpty() && revision.getSinResolucion().isEmpty()) {
            org.primefaces.PrimeFaces.current().ajax().addCallbackParam("continuar", true);
            return;
        }
        alertaLoteListaNegra = revision.getEnLista();
        sinResolucionLoteListaNegra = revision.getSinResolucion();
        org.primefaces.PrimeFaces.current().ajax().update("ConfirmarTimbradoNominaListaNegraForm");
        org.primefaces.PrimeFaces.current().executeScript("PF('ConfirmarTimbradoNominaListaNegraDialog').show()");
    }

    /**
     * Revisa en listas negras el RFC de la cuenta (emisor) y el de cada trabajador del lote.
     * Con {@code bloquearTrabajadores} (proceso automático) se omiten los recibos de trabajadores en
     * lista; sin él (manual) se timbran y solo se listan en {@link RevisionListaNegraLote#getEnLista()}.
     */
    private RevisionListaNegraLote<RnGcNomSolicitudTrabajadorTbl> revisarListaNegra(List<RnGcNomSolicitudTrabajadorTbl> lote, boolean bloquearTrabajadores) {
        String rfcEmisor = cfdisId != null && cfdisId.getRfcEmisor() != null && !cfdisId.getRfcEmisor().trim().isEmpty()
                ? cfdisId.getRfcEmisor()
                : usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()).getRfc();
        return revisarLoteListaNegra(rfcEmisor, coincidenciasSinFallar(rfcEmisor), bloquearTrabajadores,
                lote == null ? Collections.<RnGcNomSolicitudTrabajadorTbl>emptyList() : lote,
                this::nombreTrabajador,
                st -> st.getTrabajadorId() != null ? st.getTrabajadorId().getRfc() : null,
                st -> coincidenciasSinFallar(st.getTrabajadorId() != null ? st.getTrabajadorId().getRfc() : null));
    }

    /** Si no se pudo revisar un RFC, no se bloquea (igual que en la facturación); solo se registra en el log. */
    private List<CoincidenciaListaNegra> coincidenciasSinFallar(String rfc) {
        if (rfc == null || rfc.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return listaNegraService.coincidencias(rfc);
        } catch (Exception ex) {
            Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING, "CTR-12: no se pudo revisar un RFC de la nómina en listas negras", ex);
            return Collections.emptyList();
        }
    }

    /**
     * CTR-12: decide qué recibos del lote se timbran. Si el RFC de la cuenta está como Presunto o
     * Definitivo no se timbra ninguno (un solo aviso), sea manual o automático. Si está en el
     * artículo 69, a mano solo se avisa (queda en {@code enLista}) y en automático no se timbra. Si un trabajador lo
     * está: con {@code bloquearTrabajadores} (proceso automático) se omite su recibo con un aviso;
     * sin él (manual, el usuario ya confirmó) se timbra. En ambos casos queda en {@code enLista}.
     */
    static <T> RevisionListaNegraLote<T> revisarLoteListaNegra(String rfcEmisor, List<CoincidenciaListaNegra> coincidenciasEmisor,
            boolean bloquearTrabajadores, List<T> recibos, Function<T, String> nombre, Function<T, String> rfc,
            Function<T, List<CoincidenciaListaNegra>> coincidencias) {
        List<T> aTimbrar = new ArrayList<>();
        List<String> avisos = new ArrayList<>();
        List<String> enLista = new ArrayList<>();
        List<CoincidenciaListaNegra> sinResolucion = new ArrayList<>();
        String bloqueo = FacturarController.mensajeBloqueo(rfcEmisor, coincidenciasEmisor, bloquearTrabajadores);
        if (bloqueo != null) {
            avisos.add("No se timbró ningún recibo. " + bloqueo);
            return new RevisionListaNegraLote<>(true, aTimbrar, avisos, enLista, sinResolucion);
        }
        // artículo 69: a mano la cuenta en la lista solo se avisa y se pide confirmar
        for (CoincidenciaListaNegra c : FacturarController.avisosCuenta(rfcEmisor, coincidenciasEmisor)) {
            enLista.add("Cuenta que timbra (RFC " + rfcEmisor + "): lista " + c.getLista() + " como " + c.getSituacion() + " del SAT.");
        }
        for (CoincidenciaListaNegra c : CoincidenciaListaNegra.sinResolucion(coincidenciasEmisor)) {
            sinResolucion.add(c.conPersona(null, "Cuenta que timbra", rfcEmisor));
        }
        for (T recibo : recibos) {
            List<CoincidenciaListaNegra> delTrabajador = coincidencias.apply(recibo);
            for (CoincidenciaListaNegra c : CoincidenciaListaNegra.sinResolucion(delTrabajador)) {
                sinResolucion.add(c.conPersona(null, "Trabajador", nombre.apply(recibo)));
            }
            List<CoincidenciaListaNegra> vigentes = FacturarController.vigentes(delTrabajador);
            if (vigentes.isEmpty()) {
                aTimbrar.add(recibo);
                continue;
            }
            StringBuilder listas = new StringBuilder();
            for (CoincidenciaListaNegra c : vigentes) {
                listas.append(listas.length() == 0 ? "" : ", ").append(c.getLista()).append(" como ").append(c.getSituacion());
            }
            enLista.add(nombre.apply(recibo) + " (RFC " + rfc.apply(recibo) + "): lista " + listas + " del SAT.");
            if (bloquearTrabajadores) {
                avisos.add("No se timbró el recibo de " + nombre.apply(recibo) + " (RFC " + rfc.apply(recibo)
                        + "): está en la lista " + listas + " del SAT. Revíselo en Listas negras > Comparación.");
            } else {
                aTimbrar.add(recibo);
            }
        }
        return new RevisionListaNegraLote<>(false, aTimbrar, avisos, enLista, sinResolucion);
    }

    /** Resultado de revisar el lote: recibos que se timbran, avisos de los que no y recibos en lista. */
    static final class RevisionListaNegraLote<T> {

        private final boolean emisorVigente;
        private final List<T> aTimbrar;
        private final List<String> avisos;
        private final List<String> enLista;
        private final List<CoincidenciaListaNegra> sinResolucion;

        RevisionListaNegraLote(boolean emisorVigente, List<T> aTimbrar, List<String> avisos, List<String> enLista,
                List<CoincidenciaListaNegra> sinResolucion) {
            this.emisorVigente = emisorVigente;
            this.aTimbrar = aTimbrar;
            this.avisos = avisos;
            this.enLista = enLista;
            this.sinResolucion = sinResolucion;
        }

        /**
         * CTR-12.2: la cuenta o los trabajadores cuyo estado ya no es vigente pero tienen episodios
         * abiertos; al timbrar a mano se muestran para que el usuario decida. No detienen el timbrado.
         */
        List<CoincidenciaListaNegra> getSinResolucion() {
            return sinResolucion;
        }

        /** Recibos cuyo trabajador está como Presunto o Definitivo (nombre, RFC, lista y situación). */
        List<String> getEnLista() {
            return enLista;
        }

        boolean isEmisorVigente() {
            return emisorVigente;
        }

        List<T> getATimbrar() {
            return aTimbrar;
        }

        List<String> getAvisos() {
            return avisos;
        }
    }

    private String nombreTrabajador(RnGcNomSolicitudTrabajadorTbl soliTrabajador) {
        if (soliTrabajador == null || soliTrabajador.getTrabajadorId() == null) {
            return "Trabajador";
        }
        return "Trabajador " + soliTrabajador.getTrabajadorId().getNoTrabajador() + " " + soliTrabajador.getTrabajadorId().getNombre();
    }

    private String descripcionRiesgoPuesto(RnGcTrabajadoresTbl trabajador) {
        if (trabajador == null || trabajador.getRiesgoPuestoTblId() == null) {
            return "";
        }
        return trabajador.getRiesgoPuestoTblId().getCveRiesgoPuesto() + " - " + trabajador.getRiesgoPuestoTblId().getDescripcion();
    }

    private void descargarArchivo(File archivo, String tipoMime) {
        try {
            FacesContext fc = FacesContext.getCurrentInstance();
            ExternalContext ec = fc.getExternalContext();

            ec.responseReset();
            ec.setResponseContentType(tipoMime);
            ec.setResponseContentLength((int) archivo.length());
            ec.setResponseHeader("Content-Disposition", "attachment; filename=\"" + archivo.getName() + "\"");

            OutputStream output = ec.getResponseOutputStream();
            Files.copy(archivo.toPath(), output);
            fc.responseComplete();
        } catch (IOException e) {
            JsfUtil.addErrorMessage("Error al descargar archivo: " + e.getMessage());
        }
    }

    /** Descarga el ZIP con el XML y el PDF de lo que se acaba de timbrar; una sola vez. */
    public void descargarZip() {
        FacesContext context = FacesContext.getCurrentInstance();
        if (archivosZipGlobal == null || archivosZipGlobal.isEmpty()) {
            JsfUtil.addErrorMessage("No hay recibos timbrados para descargar.");
            return;
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);

            for (ArchivoZipDTO archivo : archivosZipGlobal) {
                ZipEntry entry = new ZipEntry(archivo.getNombre());
                zos.putNextEntry(entry);
                zos.write(archivo.getContenido());
                zos.closeEntry();
            }

            zos.close();

            byte[] zipBytes = baos.toByteArray();

            HttpServletResponse response
                    = (HttpServletResponse) context.getExternalContext().getResponse();

            response.reset();
            response.setContentType("application/zip");
            response.setHeader("Content-Disposition", "attachment; filename=CFDIs.zip");
            response.setContentLength(zipBytes.length);

            response.getOutputStream().write(zipBytes);
            response.getOutputStream().flush();

            context.responseComplete();
            archivosZipGlobal.clear();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<RnGcFolioserieTbl> obtenerFolioPorUsuarioSerie(String serie) {
        if (!serie.isEmpty()) {
            RnGcUsuariosTbl usuario1 = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            folioSerie = folioSerieFacade.folioPorUsuarioSerie(usuario1, serie);
        } else {
            folioSerie = null;
        }
        return folioSerie;
    }

    public String totalGravado(List<RnGcNomSolicitudesLineasTbl> Percepciones) {
        BigDecimal totalGravado = BigDecimal.ZERO;
        for (RnGcNomSolicitudesLineasTbl percepcion : Percepciones) {
            totalGravado = totalGravado.add(percepcion.getTotalGravado());
        }
        return String.format("%.2f", totalGravado);
    }

    public String totalExento(List<RnGcNomSolicitudesLineasTbl> Percepciones) {
        BigDecimal totalExento = BigDecimal.ZERO;
        for (RnGcNomSolicitudesLineasTbl percepcion : Percepciones) {
            totalExento = totalExento.add(percepcion.getTotalExento());
        }
        return String.format("%.2f", totalExento);
    }

    public String totalOtraDeduccion(List<RnGcNomSolicitudesLineasTbl> Deducciones) {
        BigDecimal totalOtraDeduccion = BigDecimal.ZERO;
        for (RnGcNomSolicitudesLineasTbl deduccion : Deducciones) {
            // NOM91: el ISR es la clave 002 del catálogo, no un id de la base (en prueba es el 26).
            if (!SubsidioEmpleoNomina.DEDUCCION_ISR.equals(deduccion.getDeduccionId().getCveTipoDeduccion())) {
                totalOtraDeduccion = totalOtraDeduccion.add(deduccion.getTotalGravado());
            }
        }
        return String.valueOf(totalOtraDeduccion.doubleValue());
    }

    public String totalRetenido(List<RnGcNomSolicitudesLineasTbl> Deducciones) {
        BigDecimal totalRetenido = BigDecimal.ZERO;
        for (RnGcNomSolicitudesLineasTbl deduccion : Deducciones) {
            if (SubsidioEmpleoNomina.DEDUCCION_ISR.equals(deduccion.getDeduccionId().getCveTipoDeduccion())) {
                totalRetenido = totalRetenido.add(deduccion.getTotalGravado());
            }
        }
        return String.valueOf(totalRetenido.doubleValue());
    }

// Utilidad para formato de fechas
    private String formatFecha(Date fecha) {
        return new SimpleDateFormat("yyyy-MM-dd").format(fecha);
    }

    public boolean crearXML(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        String cadOrig = "";
        boolean valor = false;
        File tempFile = null;
        try {
            tipoContrato = new RnGcNomTipocontratoTbl();
            estado = new RnGcNomEstadosTbl();
            listaPercepciones = new ArrayList<>();
            listaDeducciones = new ArrayList<>();
            listaOtrosPagos = new ArrayList<>();
            listaIncapacidad = new ArrayList<>();

            // NOM37: gravado más exento de cada percepción (antes solo se sumaba el gravado).
            BigDecimal totalSumPercepciones = SeparacionIndemnizacionNomina.totalPercepciones(
                    solicitudLineasFacade.obtenerPercepcionesConTipoRegistro(solicitudTrabajador.getId()));
            System.out.println("Total percepciones: " + totalSumPercepciones);  // Ej: 1234.50

            // Subsidio para el empleo (SAT): OtroPago 002 en 0 y el subsidio causado restado del ISR.
            listaOtrosPagos = solicitudLineasFacade.obtenerOtrosPagosConTipoRegistro(solicitudTrabajador.getId());
            if (listaOtrosPagos == null) {
                listaOtrosPagos = new ArrayList<>();
            }
            // Copia local para el XML: el campo listaDeducciones lo guarda guardarLineas() y no debe
            // llevar el ISR ajustado.
            listaDeducciones = solicitudLineasFacade.obtenerDeduccionesConTipoRegistro(solicitudTrabajador.getId());
            List<RnGcNomSolicitudesLineasTbl> deduccionesXml = SubsidioEmpleoNomina.deducciones(
                    listaDeducciones, SubsidioEmpleoNomina.subsidioCausado(listaOtrosPagos));

            BigDecimal totalSumDeducciones = SubsidioEmpleoNomina.totalDeducciones(deduccionesXml);
            System.out.println("Total deducciones: " + totalSumDeducciones);  // Ej: 1234.50

            // NOM105: el recibo de sueldos (régimen 02) lleva el 002 aunque la plantilla no traiga subsidio.
            // Copia solo para el XML: la línea en cero no se guarda.
            String tipoRegimenXml = solicitudTrabajador.getTrabajadorId().getTipoPersona();
            List<RnGcNomSolicitudesLineasTbl> otrosPagosXml = SubsidioEmpleoNomina.conSubsidioObligatorio(listaOtrosPagos,
                    tipoRegimenXml, "02".equals(tipoRegimenXml) ? tipoOtroPagoFacade.obtenerXClave(SubsidioEmpleoNomina.OTRO_PAGO_SUBSIDIO) : null);
            BigDecimal totalSumOtrosPagos = SubsidioEmpleoNomina.totalOtrosPagos(otrosPagosXml);
            System.out.println("Total otros pagos: " + totalSumOtrosPagos);  // Ej: 1234.50

            BigDecimal totalSumIncapacida = solicitudLineasFacade.obtenerTotalIncapacidad(solicitudTrabajador.getId());
            System.out.println("Total incapacidad: " + totalSumIncapacida);  // Ej: 1234.50

            BigDecimal valorUnitario = totalSumPercepciones.add(totalSumOtrosPagos)
                    .setScale(2, RoundingMode.HALF_UP);

            // Evitar nulls
            if (totalSumPercepciones == null) {
                totalSumPercepciones = BigDecimal.ZERO;
            }
            if (totalSumDeducciones == null) {
                totalSumDeducciones = BigDecimal.ZERO;
            }
            if (totalSumOtrosPagos == null) {
                totalSumOtrosPagos = BigDecimal.ZERO;
            }
            if (totalSumIncapacida == null) {
                totalSumIncapacida = BigDecimal.ZERO;
            }

// Total del CFDI Nómina
            BigDecimal valorUnitarioTotal = totalSumPercepciones
                    .add(totalSumOtrosPagos) // sumo percepciones + otros pagos
                    .subtract(totalSumDeducciones) // resto deducciones
                    .setScale(2, RoundingMode.HALF_UP);

            System.out.println("TOTAL CFDI Nómina: " + valorUnitarioTotal);

            tipoContrato = tipoContratoFacade.obtenerXId(solicitudTrabajador.getTrabajadorId().getTipoContratoId());
            if (tipoContrato != null) {
                System.out.println("TipoContrato:");
                System.out.println("ID: " + tipoContrato.getId());
                System.out.println("Clave Tipo Contrato: " + tipoContrato.getCveTipoContrato());
                System.out.println("Descripción: " + tipoContrato.getDescripcion());

                // Agrega más campos según tenga la entidad
            } else {
                System.out.println("tipoContrato es null");
            }

            System.out.println("Id del trabajador: " + solicitudTrabajador.getTrabajadorId());
            estado = estadoFacade.obtenerXId(solicitudTrabajador.getTrabajadorId().getEntidadFederativaId().getId());
            System.out.println("Id de estado: " + solicitudTrabajador.getTrabajadorId().getEntidadFederativaId().getId());
            listaPercepciones = solicitudLineasFacade.obtenerPercepcionesConTipoRegistro(solicitudTrabajador.getId());
            System.out.println("---- Lista de Percepciones ----");
            if (listaPercepciones != null && !listaPercepciones.isEmpty()) {
                for (RnGcNomSolicitudesLineasTbl percepcion : listaPercepciones) {
                    System.out.println("ID: " + percepcion.getId());
                    System.out.println("TipoClave: " + percepcion.getTipoClave());
                    System.out.println("Descripción: " + (percepcion.getPercepcionId() != null ? percepcion.getPercepcionId().getDescripcion() : "N/A"));
                    System.out.println("Gravado: " + percepcion.getTotalGravado());
                    System.out.println("Exento: " + percepcion.getTotalExento());
                    System.out.println("------------------------------");
                }
            } else {
                System.out.println("No hay percepciones.");
            }
            System.out.println("Paso 1.");
            listaIncapacidad = solicitudLineasFacade.obtenerIncapacidadConTipoRegistro(solicitudTrabajador.getId());
            System.out.println("Paso 4.");
            // El importe del CFDI es el Total del XML (con el subsidio aplicado contra el ISR).
            cfdisId.setImporte(valorUnitarioTotal.doubleValue());
            cfdisId.setSaldoPagado(valorUnitarioTotal.doubleValue());
            cfdisId.setSaldoInsoluto(valorUnitarioTotal.doubleValue());
            cfdisId.setRfcReceptor(solicitudTrabajador.getTrabajadorId().getRfc());
            cfdisId.setNombreReceptor(solicitudTrabajador.getTrabajadorId().getNombreCompleto());
            System.out.println("Paso Final.");

            System.out.println("Construyendo XML");
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            //Raiz
            Document doc = docBuilder.newDocument();
            Element rootElement = doc.createElementNS("http://www.sat.gob.mx/cfd/4", "cfdi:Comprobante");
            doc.appendChild(rootElement);

            // xmlns:nomina12="http://www.sat.gob.mx/nomina12"
            Attr xmlnsNomina = doc.createAttribute("xmlns:nomina12");
            xmlnsNomina.setValue("http://www.sat.gob.mx/nomina12");
            rootElement.setAttributeNode(xmlnsNomina);

// xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
            Attr xmlnsXsi = doc.createAttribute("xmlns:xsi");
            xmlnsXsi.setValue("http://www.w3.org/2001/XMLSchema-instance");
            rootElement.setAttributeNode(xmlnsXsi);

            Attr schemaLocation = doc.createAttribute("xsi:schemaLocation");
            schemaLocation.setValue("http://www.sat.gob.mx/cfd/4 http://www.sat.gob.mx/sitio_internet/cfd/4/cfdv40.xsd http://www.sat.gob.mx/nomina12 http://www.sat.gob.mx/sitio_internet/cfd/nomina/nomina12.xsd");
            rootElement.setAttributeNode(schemaLocation);

            //Atributos Raiz
            Attr version = doc.createAttribute("Version");
            version.setValue("4.0");
            rootElement.setAttributeNode(version);
            // Serie opcional: solo la que eligió el usuario; sin serie no va el atributo.
            SerieComprobante.aplicar(rootElement, cfdisId.getSerie());
            if (cfdisId.getFolio() != null) {
                Attr folio1 = doc.createAttribute("Folio");
                folio1.setValue(String.valueOf(cfdisId.getFolio()));
                rootElement.setAttributeNode(folio1);
            }

            System.out.println("Datos de fecha");
            Attr fecha = doc.createAttribute("Fecha");
            fecha.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            rootElement.setAttributeNode(fecha);
            Attr sello = doc.createAttribute("Sello");
            sello.setValue("");
            rootElement.setAttributeNode(sello);

            Attr noCertificado = doc.createAttribute("NoCertificado");
            noCertificado.setValue(cfdisId.getCertificados_Id().getNumeroCertificado());
            rootElement.setAttributeNode(noCertificado);

            if (!cfdisId.getTipoComprobante().equals("T")
                    && !cfdisId.getTipoComprobante().equals("N")
                    && !cfdisId.getTipoComprobante().equals("P")) {
                Attr formaPago = doc.createAttribute("FormaPago");
                formaPago.setValue(cfdisId.getFormaPago());
                rootElement.setAttributeNode(formaPago);
            }

            Attr metodoPago = doc.createAttribute("MetodoPago");
            metodoPago.setValue(cfdisId.getMetodoPago());
            rootElement.setAttributeNode(metodoPago);
            Attr certificado1 = doc.createAttribute("Certificado");
            certificado1.setValue("");
            rootElement.setAttributeNode(certificado1);

            // CondicionesDePago no debe existir en el CFDI de nómina (guía de llenado)

            Attr subTotal = doc.createAttribute("SubTotal");
            //subTotal.setValue(String.valueOf(solicitudTrabajador.getTotalPercepciones().doubleValue()));
            subTotal.setValue(valorUnitario.toString());
            rootElement.setAttributeNode(subTotal);
            Attr moneda = doc.createAttribute("Moneda");
            moneda.setValue(cfdisId.getMoneda());
            rootElement.setAttributeNode(moneda);
            Attr total = doc.createAttribute("Total");
            cfdisId.setImporteLetra(importeLetra(valorUnitarioTotal));
            // Modificando
            //total.setValue(String.valueOf(solicitudTrabajador.getImporteNeto().doubleValue()));

            //total.setValue(String.valueOf(solicitudTrabajador.getImporteNeto().doubleValue()));
            total.setValue(valorUnitarioTotal.toString());

            rootElement.setAttributeNode(total);
            if (!deduccionesXml.isEmpty()) { // igual a TotalDeducciones (NOM22)
                Attr descuentoTotal = doc.createAttribute("Descuento");
                descuentoTotal.setValue(totalSumDeducciones.toPlainString());
                rootElement.setAttributeNode(descuentoTotal);
            }

            Attr exportacion = doc.createAttribute("Exportacion");
            exportacion.setValue(String.valueOf("01"));
            rootElement.setAttributeNode(exportacion);

            Attr tipoCfdi = doc.createAttribute("TipoDeComprobante");
            // Se quita
            //tipoCfdi.setValue(cfdisId.getTipoComprobante());
            tipoCfdi.setValue("N");
            rootElement.setAttributeNode(tipoCfdi);
            Attr lugarExp = doc.createAttribute("LugarExpedicion");
            lugarExp.setValue(mx.com.rocketnegocios.util.CodigoPostal.formatear(cfdisId.getLugarExpedicion()));
            rootElement.setAttributeNode(lugarExp);

            System.out.println("Datos del emisor");
            SustitucionNomina.agregar(doc, rootElement, solicitudTrabajador.getUuidSustituye());
            //Nodo emisor
            Element emisor = doc.createElement("cfdi:Emisor");
            rootElement.appendChild(emisor);
            //Atributos Emisor
            Attr rfcE = doc.createAttribute("Rfc");
            rfcE.setValue(cfdisId.getRfcEmisor());
            emisor.setAttributeNode(rfcE);
            Attr nombreE = doc.createAttribute("Nombre");
            nombreE.setValue(cfdisId.getNombreEmisor());
            emisor.setAttributeNode(nombreE);
            Attr regimen = doc.createAttribute("RegimenFiscal");
            regimen.setValue(cfdisId.getClaveRegimenFiscal());
            emisor.setAttributeNode(regimen);

            System.out.println("Datos de receptor");
            //nodo receptor
            Element receptor = doc.createElement("cfdi:Receptor");
            rootElement.appendChild(receptor);
            //Atributos Receptor
            System.out.println("tipoContrato 1 es null");
            Attr domicilioFiscalReceptor = doc.createAttribute("DomicilioFiscalReceptor");
            domicilioFiscalReceptor.setValue(solicitudTrabajador.getTrabajadorId().getCodigoPostal());
            receptor.setAttributeNode(domicilioFiscalReceptor);
            System.out.println("tipoContrato 2 es null");
            Attr regimenFiscalReceptor = doc.createAttribute("RegimenFiscalReceptor");
            //regimenFiscalReceptor.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getRegimenFicalId().getClaveRegimenFiscal()));
            //regimenFiscalReceptor.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getRegimenFicalId().getCveTipoRegimen()));
            // CTR-15.1: los receptores de nomina siempre son 605 (Sueldos y Asimilados), segun los CFDI reales del cliente
            regimenFiscalReceptor.setValue("605");
            receptor.setAttributeNode(regimenFiscalReceptor);
            System.out.println("tipoContrato es3  null");
            Attr rfcReceptor = doc.createAttribute("Rfc");
            rfcReceptor.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getRfc()));
            receptor.setAttributeNode(rfcReceptor);
            System.out.println("tipoContrato es null");
            Attr nombreR = doc.createAttribute("Nombre");
            nombreR.setValue(solicitudTrabajador.getTrabajadorId().getNombreCompleto());
            receptor.setAttributeNode(nombreR);
            Attr uso = doc.createAttribute("UsoCFDI");
            //uso.setValue(cfdisId.getUsoCfdi());
            uso.setValue("CN01");
            receptor.setAttributeNode(uso);

            System.out.println("Datos del concepto");
            //Nodo conceptos
            Element conceptos = doc.createElement("cfdi:Conceptos");
            rootElement.appendChild(conceptos);
            //Atributos conceptos
            Element concepto = doc.createElement("cfdi:Concepto");
            conceptos.appendChild(concepto);
            Attr claveProd = doc.createAttribute("ClaveProdServ");
            claveProd.setValue("84111505");
            concepto.setAttributeNode(claveProd);
            Attr cantidad = doc.createAttribute("Cantidad");
            cantidad.setValue("1");
            concepto.setAttributeNode(cantidad);
            Attr claveUnidad = doc.createAttribute("ClaveUnidad");
            claveUnidad.setValue("ACT");
            concepto.setAttributeNode(claveUnidad);
            Attr descripcion = doc.createAttribute("Descripcion");
            descripcion.setValue("Pago de nómina");
            concepto.setAttributeNode(descripcion);
            Attr valorUnit = doc.createAttribute("ValorUnitario");
            //valorUnit.setValue(String.valueOf(solicitudTrabajador.getTotalPercepciones().doubleValue()));
            valorUnit.setValue(valorUnitario.toString());
            concepto.setAttributeNode(valorUnit);
            Attr importe = doc.createAttribute("Importe");
            importe.setValue(valorUnitario.toString());
            concepto.setAttributeNode(importe);
            if (!deduccionesXml.isEmpty()) { // NOM22
                Attr descuento = doc.createAttribute("Descuento");
                descuento.setValue(totalSumDeducciones.toPlainString());
                concepto.setAttributeNode(descuento);
            }

            // Checar el ObjetoImpuesto
            Attr objetoImpuesto = doc.createAttribute("ObjetoImp");
            objetoImpuesto.setValue(String.valueOf("01"));
            concepto.setAttributeNode(objetoImpuesto);

            System.out.println("Datos del complemento");
            //Nodo Complemento
            Element complemento = doc.createElement("cfdi:Complemento");
            rootElement.appendChild(complemento);
            Element pagos = doc.createElement("nomina12:Nomina");
            complemento.appendChild(pagos);
            Attr versionP = doc.createAttribute("Version");
            versionP.setValue("1.2");
            pagos.setAttributeNode(versionP);
            Attr tipoNomina = doc.createAttribute("TipoNomina");
            tipoNomina.setValue(solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getTipoNominaId().getCveTipoNomina());
            //tipoNomina.setValue(nomina.getTipoNominaId().getCveTipoNomina());

            pagos.setAttributeNode(tipoNomina);
            Attr fechaPago = doc.createAttribute("FechaPago");
            fechaPago.setValue(new SimpleDateFormat("yyyy-MM-dd").format(solicitudTrabajador.getFechaPago()));
            pagos.setAttributeNode(fechaPago);
            Attr fechaInicialPago = doc.createAttribute("FechaInicialPago");
            fechaInicialPago.setValue(new SimpleDateFormat("yyyy-MM-dd").format(solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getFechaInicio()));
            pagos.setAttributeNode(fechaInicialPago);
            Attr fechaFinalPago = doc.createAttribute("FechaFinalPago");
            fechaFinalPago.setValue(new SimpleDateFormat("yyyy-MM-dd").format(solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getFechaFin()));
            pagos.setAttributeNode(fechaFinalPago);
            Attr diasPagados = doc.createAttribute("NumDiasPagados");
            diasPagados.setValue(solicitudTrabajador.getDiasPagados().toString());
            pagos.setAttributeNode(diasPagados);
            Attr totalPercepcion = doc.createAttribute("TotalPercepciones");
            //totalPercepcion.setValue(String.valueOf(solicitudTrabajador.getTotalPercepciones().doubleValue()));
            totalPercepcion.setValue(String.valueOf(totalSumPercepciones));
            pagos.setAttributeNode(totalPercepcion);
            if (!deduccionesXml.isEmpty()) { // NOM38
                Attr totalDeduccion = doc.createAttribute("TotalDeducciones");
                totalDeduccion.setValue(totalSumDeducciones.toPlainString());
                pagos.setAttributeNode(totalDeduccion);
            }

            // NOM40: con nodo OtrosPagos va TotalOtrosPagos, aunque sea 0.00 (solo el subsidio).
            if (!otrosPagosXml.isEmpty()) {
                Attr totalOtrosPagos = doc.createAttribute("TotalOtrosPagos");
                totalOtrosPagos.setValue(totalSumOtrosPagos.toPlainString());
                pagos.setAttributeNode(totalOtrosPagos);
            }

            System.out.println("Datos del emisor");
            // NOM42-44: RegistroPatronal y los datos de seguridad social solo con TipoContrato 01 a 08
            boolean conRegistroPatronal = ReglasNomina.llevaRegistroPatronal(tipoContrato.getCveTipoContrato());
            // Nómina de gobierno: la cuenta dueña de la nómina adherida al SNCF lleva EntidadSNCF (NOM45 a NOM49).
            RnGcNomNominasTbl nominaDelRecibo = solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId();
            RnGcUsuariosTbl cuentaNomina = usuarioFacade.obtenerUsuarioPorId(nominaDelRecibo.getPatronId() != null
                    ? nominaDelRecibo.getPatronId() : usuarioFirmado.obtenerIdUsuario());
            boolean nominaGobierno = cuentaNomina != null && cuentaNomina.esNominaGobierno();
            String claveOrigen = nominaDelRecibo.getOrigenRecursoId() == null ? null
                    : nominaDelRecibo.getOrigenRecursoId().getCveOrigenRecurso();
            String errorSncf = mx.com.rocketnegocios.util.EntidadSncfNomina.error(nominaGobierno, claveOrigen,
                    solicitudTrabajador.getMontoRecursoPropio());
            if (errorSncf != null) {
                errorXsd = errorSncf;
                cfdisId.setRespuestaTimbrado(errorSncf.length() > 250 ? errorSncf.substring(0, 250) : errorSncf);
                return false;
            }
            // NOM5 y NOM6: con emisor persona física (RFC de 13) va la CURP de la cuenta; con persona moral, no.
            boolean conCurpEmisor = ReglasNomina.llevaCurpEmisor(cfdisId.getRfcEmisor());
            if (conRegistroPatronal || nominaGobierno || conCurpEmisor) {
                Element emisorNom = doc.createElement("nomina12:Emisor");
                pagos.appendChild(emisorNom);
                if (conCurpEmisor && usuario != null && usuario.getCurp() != null && !usuario.getCurp().trim().isEmpty()) {
                    emisorNom.setAttribute("Curp", usuario.getCurp().trim().toUpperCase());
                }
                mx.com.rocketnegocios.util.EntidadSncfNomina.escribir(doc, emisorNom, nominaGobierno, claveOrigen,
                        solicitudTrabajador.getMontoRecursoPropio());
                //Attr rfcPatron = doc.createAttribute("RfcPatronOrigen");
                //rfcPatron.setValue(usuario.getRfc());
                //emisorNom.setAttributeNode(rfcPatron);

                if (conRegistroPatronal) {
                    Attr registroPatronal = doc.createAttribute("RegistroPatronal");
                    registroPatronal.setValue(solicitudTrabajador.getSolicitudId().getRfc());
                    emisorNom.setAttributeNode(registroPatronal);
                }
            }

            Element receptorNom = doc.createElement("nomina12:Receptor");
            pagos.appendChild(receptorNom);

            // NOM63: con CLABE (18 dígitos) no va el Banco
            if (solicitudTrabajador.getTrabajadorId().getBanco() != null
                    && ReglasNomina.llevaBanco(solicitudTrabajador.getTrabajadorId().getCuentaBancaria())) {
                Attr banco = doc.createAttribute("Banco");
                banco.setValue(solicitudTrabajador.getTrabajadorId().getBanco());
                receptorNom.setAttributeNode(banco);
            }
            Attr curp = doc.createAttribute("Curp");
            curp.setValue(solicitudTrabajador.getTrabajadorId().getCurp());
            receptorNom.setAttributeNode(curp);
            Attr noEmpleado = doc.createAttribute("NumEmpleado");
            noEmpleado.setValue(solicitudTrabajador.getTrabajadorId().getNoTrabajador());
            receptorNom.setAttributeNode(noEmpleado);
            Attr periodicidadPago = doc.createAttribute("PeriodicidadPago");
            //periodicidadPago.setValue(solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getPeriodicidadPagoId().getCvePeriodicidadPago());
            System.out.println("Valor: " + solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getPeriodicidadPagoId().getCvePeriodicidadPago());
            periodicidadPago.setValue(String.valueOf(solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getPeriodicidadPagoId().getCvePeriodicidadPago()));
            //periodicidadPago.setValue(String.valueOf("99"));
//periodicidadPago.setValue(nomina.getPeriodicidadPagoId().getCvePeriodicidadPago());
            receptorNom.setAttributeNode(periodicidadPago);
            Attr tipoContra = doc.createAttribute("TipoContrato");
            tipoContra.setValue(tipoContrato.getCveTipoContrato());
            receptorNom.setAttributeNode(tipoContra);
            Attr est = doc.createAttribute("ClaveEntFed");
            est.setValue(estado.getCveEstado());
            receptorNom.setAttributeNode(est);
            Attr tipoRegi = doc.createAttribute("TipoRegimen");
            tipoRegi.setValue(solicitudTrabajador.getTrabajadorId().getTipoPersona());
            receptorNom.setAttributeNode(tipoRegi);

            if (solicitudTrabajador.getTrabajadorId().getTipoJornadaTblId() != null) {
                Attr tipoJornada = doc.createAttribute("TipoJornada");
                tipoJornada.setValue(solicitudTrabajador.getTrabajadorId().getTipoJornadaTblId().getCveTipoJornada());
                receptorNom.setAttributeNode(tipoJornada);
            }

            // Puesto es opcional para el SAT: solo se emite si está capturado
            String puestoTrabajador = solicitudTrabajador.getTrabajadorId().getPuesto();
            if (puestoTrabajador != null && !puestoTrabajador.trim().isEmpty()) {
                Attr puesto = doc.createAttribute("Puesto");
                puesto.setValue(puestoTrabajador.trim());
                receptorNom.setAttributeNode(puesto);
            }

            if (conRegistroPatronal) {
                Attr numSeguridadSocial = doc.createAttribute("NumSeguridadSocial");
                numSeguridadSocial.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getNss()));
                receptorNom.setAttributeNode(numSeguridadSocial);

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String fechaFormateada = sdf.format(solicitudTrabajador.getTrabajadorId().getFechaInicio());

                Attr fechaInicioRelLaboral = doc.createAttribute("FechaInicioRelLaboral");
                fechaInicioRelLaboral.setValue(String.valueOf(fechaFormateada));
                receptorNom.setAttributeNode(fechaInicioRelLaboral);

                /*
                Date fechaInicio = solicitudTrabajador.getTrabajadorId().getFechaInicio();
                LocalDate inicio = fechaInicio.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate hoy = LocalDate.now();
       
                long semanas = ChronoUnit.WEEKS.between(inicio, hoy);

                if (semanas > 999) {
                    semanas = 999;
            }
            // Formato para XML CFDI: "PnnnW"
            String antiguedadFormato = String.format("P%03dW", semanas);
            System.out.println("Antigüedad para el XML: " + antiguedadFormato);
             */
            Date fechaInicio = solicitudTrabajador.getTrabajadorId().getFechaInicio();
            LocalDate inicio = fechaInicio.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            // Obtener fecha final de pago desde la entidad
            Date fechaFinPago = solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getFechaFin();
            LocalDate fechaFinalPagoCalculado = fechaFinPago.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            // Calcular antigüedad
            long dias = ChronoUnit.DAYS.between(inicio, fechaFinalPagoCalculado) + 1;
            long semanas = dias / 7;

            // CORRECCIÓN: Usamos %d para evitar ceros a la izquierda (P19W en lugar de P019W)
            String antiguedadFormato = String.format("P%dW", semanas);
            // Si semanas es 0, el SAT permite "P0W", así que esta lógica funciona para todos los casos
            System.out.println("Antigüedad para el XML: " + antiguedadFormato);

            Attr antiguedad = doc.createAttribute("Antigüedad");
            antiguedad.setValue(antiguedadFormato);
            receptorNom.setAttributeNode(antiguedad);

            Attr riesgoPuesto = doc.createAttribute("RiesgoPuesto");
            riesgoPuesto.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getRiesgoPuestoTblId().getCveRiesgoPuesto()));
            receptorNom.setAttributeNode(riesgoPuesto);

            Attr salarioDiarioIntegrado = doc.createAttribute("SalarioDiarioIntegrado");
            salarioDiarioIntegrado.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getSdi()));
            receptorNom.setAttributeNode(salarioDiarioIntegrado);
            }

            // Validar que el valor de Sindicalizado sea 'S' o 'N'
            String sindicalizadoValue = solicitudTrabajador.getTrabajadorId().getSindicalizado();
            if ("S".equals(sindicalizadoValue) || "N".equals(sindicalizadoValue)) {
                Attr sindicalizado = doc.createAttribute("Sindicalizado");
                // nomina12.xsd only accepts "Sí" (with accent) or "No"
                sindicalizado.setValue("S".equals(sindicalizadoValue) ? "Sí" : "No");
                // Agregar el atributo al nodo receptorNom
                receptorNom.setAttributeNode(sindicalizado);
            }

            if (solicitudTrabajador.getTrabajadorId().getSalarioBase() != null) {
                Attr salarioBaseCotApor = doc.createAttribute("SalarioBaseCotApor");
                salarioBaseCotApor.setValue(String.valueOf(solicitudTrabajador.getTrabajadorId().getSalarioBase()));
                receptorNom.setAttributeNode(salarioBaseCotApor);
            }
            //
            if (solicitudTrabajador.getTrabajadorId().getCuentaBancaria() != null && !solicitudTrabajador.getTrabajadorId().getCuentaBancaria().isEmpty()) {
                Attr cuentaBancaria = doc.createAttribute("CuentaBancaria");
                cuentaBancaria.setValue(solicitudTrabajador.getTrabajadorId().getCuentaBancaria());
                receptorNom.setAttributeNode(cuentaBancaria);
            }

            System.out.println("Datos de las percepciones");
            Element percepciones = doc.createElement("nomina12:Percepciones");
            pagos.appendChild(percepciones);
            // CTR-15.8: con 022, 023 o 025 los sueldos y la indemnización van en totales separados
            // (NOM70, NOM71 y NOM77) y se agrega el nodo SeparacionIndemnizacion (NOM78).
            SeparacionIndemnizacionNomina.Calculo separacion = calculoIndemnizacion(solicitudTrabajador, listaPercepciones);
            avisoIndemnizacion = separacion.getAviso();
            // NOM37: TotalSueldos lleva gravado más exento de las percepciones que no son 022, 023, 025, 039 ni 044.
            if (separacion.haySueldos()) {
                percepciones.setAttribute("TotalSueldos", separacion.getTotalSueldos().toPlainString());
            }
            if (separacion.hayIndemnizacion()) {
                percepciones.setAttribute("TotalSeparacionIndemnizacion", separacion.getTotalPagado().toPlainString());
            }
            Attr totalGravado = doc.createAttribute("TotalGravado");
            totalGravado.setValue(totalGravado(listaPercepciones));
            percepciones.setAttributeNode(totalGravado);
            Attr TotalExento = doc.createAttribute("TotalExento");
            TotalExento.setValue(totalExento(listaPercepciones));
            percepciones.setAttributeNode(TotalExento);
            for (RnGcNomSolicitudesLineasTbl percepcion : listaPercepciones) {
                Element percep = doc.createElement("nomina12:Percepcion");
                percepciones.appendChild(percep);
                Attr tipoPercepcion = doc.createAttribute("TipoPercepcion");
                tipoPercepcion.setValue(percepcion.getPercepcionId().getCveTipoPercepcion());
                percep.setAttributeNode(tipoPercepcion);
                Attr clave = doc.createAttribute("Clave");

                if ("001".equals(percepcion.getTipoClave())) {
                    clave.setValue("Sueldo");
                } else {
                    clave.setValue(mx.com.rocketnegocios.util.ConceptoNomina.clave(percepcion.getTipoClave(),
                            percepcion.getPercepcionId().getCveTipoPercepcion()));
                }

                percep.setAttributeNode(clave);
                Attr concep = doc.createAttribute("Concepto");
                //concep.setValue(stripAccents(percepcion.getPercepcionId().getDescripcion()));
                concep.setValue(mx.com.rocketnegocios.util.ConceptoNomina.concepto(percepcion.getTipoConcepto(),
                        percepcion.getPercepcionId() == null ? null : percepcion.getPercepcionId().getDescripcion()));
                percep.setAttributeNode(concep);
                Attr imporExcento = doc.createAttribute("ImporteExento");
                imporExcento.setValue(String.format("%.2f", percepcion.getTotalExento()));
                percep.setAttributeNode(imporExcento);
                Attr imporGravado = doc.createAttribute("ImporteGravado");
                imporGravado.setValue(String.valueOf(percepcion.getTotalGravado().doubleValue()));
                percep.setAttributeNode(imporGravado);
                HorasExtraNomina.agregar(doc, percep, percepcion);
            }
            SeparacionIndemnizacionNomina.agregar(doc, percepciones, separacion);

            System.out.println("Datos de las deducciones");
            // NOM38: sin deducciones (por ejemplo, el subsidio cubrió todo el ISR) no va el nodo.
            if (!deduccionesXml.isEmpty()) {
                Element deducciones = doc.createElement("nomina12:Deducciones");
                pagos.appendChild(deducciones);
                Attr totOtraDeduc = doc.createAttribute("TotalOtrasDeducciones");
                totOtraDeduc.setValue(totalOtraDeduccion(deduccionesXml));
                deducciones.setAttributeNode(totOtraDeduc);
                Double retenidos = null;
                retenidos = Double.parseDouble(totalRetenido(deduccionesXml));
                if (retenidos != null && retenidos > 0.0) {
                    Attr totalRetenido = doc.createAttribute("TotalImpuestosRetenidos");
                    totalRetenido.setValue(retenidos.toString());
                    deducciones.setAttributeNode(totalRetenido);
                }
                for (RnGcNomSolicitudesLineasTbl deduccion : deduccionesXml) {
                    Element deduc = doc.createElement("nomina12:Deduccion");
                    deducciones.appendChild(deduc);
                    Attr tipoDeduccion = doc.createAttribute("TipoDeduccion");
                    tipoDeduccion.setValue(deduccion.getDeduccionId().getCveTipoDeduccion());
                    deduc.setAttributeNode(tipoDeduccion);
                    Attr concep = doc.createAttribute("Concepto");
                    concep.setValue(mx.com.rocketnegocios.util.ConceptoNomina.concepto(deduccion.getTipoConcepto(),
                            deduccion.getDeduccionId() == null ? null : deduccion.getDeduccionId().getDescripcion()));
                    deduc.setAttributeNode(concep);
                    Attr importeDeduc = doc.createAttribute("Importe");
                    importeDeduc.setValue(String.valueOf(deduccion.getTotalGravado().doubleValue()));
                    deduc.setAttributeNode(importeDeduc);
                    Attr clave = doc.createAttribute("Clave");

                    if ("001".equals(deduccion.getDeduccionId().getCveTipoDeduccion())) {
                        clave.setValue("IMSS");
                    } else if ("002".equals(deduccion.getDeduccionId().getCveTipoDeduccion())) {
                        clave.setValue("ISR_Sueldos");
                    } else if ("003".equals(deduccion.getDeduccionId().getCveTipoDeduccion())) {
                        clave.setValue("Retencion_RCV");
                    } else {
                        clave.setValue(String.valueOf(deduccion.getDeduccionId().getCveTipoDeduccion()));
                    }

                    deduc.setAttributeNode(clave);
                }
            }

            System.out.println("Datos de otros pagos");
            if (!otrosPagosXml.isEmpty()) {
                Element otrosPagos = doc.createElement("nomina12:OtrosPagos");
                pagos.appendChild(otrosPagos);
                System.out.print("Paso a otros pagos");
                for (RnGcNomSolicitudesLineasTbl otroPagos : otrosPagosXml) {
                    System.out.print("Paso a otros pago 11");
                    Element otroPago = doc.createElement("nomina12:OtroPago");
                    otrosPagos.appendChild(otroPago);
                    System.out.print("Paso 1");
                    Attr tipoOtroPago = doc.createAttribute("TipoOtroPago");
                    tipoOtroPago.setValue(String.valueOf(otroPagos.getTipoOtroPagoId().getCveTipoOtroPago()));
                    otroPago.setAttributeNode(tipoOtroPago);
                    System.out.print("Paso 2");
                    Attr conceptoOtroPago = doc.createAttribute("Concepto");
                    conceptoOtroPago.setValue(mx.com.rocketnegocios.util.ConceptoNomina.concepto(otroPagos.getTipoConcepto(),
                            otroPagos.getTipoOtroPagoId() == null ? null : otroPagos.getTipoOtroPagoId().getDescripcion()));
                    otroPago.setAttributeNode(conceptoOtroPago);
                    System.out.print("Paso 3");
                    Attr importeOtroPago = doc.createAttribute("Importe");
                    importeOtroPago.setValue(SubsidioEmpleoNomina.importeOtroPago(otroPagos).toPlainString());
                    otroPago.setAttributeNode(importeOtroPago);
                    System.out.print("Paso 4");
                    Attr claveOtroPago = doc.createAttribute("Clave");

                    if ("002".equals(otroPagos.getTipoOtroPagoId().getCveTipoOtroPago())) {
                        claveOtroPago.setValue(String.valueOf("Subsidio"));
                    } else {
                        claveOtroPago.setValue(mx.com.rocketnegocios.util.ConceptoNomina.clave(otroPagos.getTipoClave(),
                                otroPagos.getTipoOtroPagoId().getCveTipoOtroPago()));
                    }

                    otroPago.setAttributeNode(claveOtroPago);
                    System.out.print("Paso 5");
                    if (otroPagos.getTipoOtroPagoId() != null
                            && "002".equals(otroPagos.getTipoOtroPagoId().getCveTipoOtroPago())) {
                        Element subsidioAlEmpleo = doc.createElement("nomina12:SubsidioAlEmpleo");
                        otroPago.appendChild(subsidioAlEmpleo);

                        Attr subsidioCausado = doc.createAttribute("SubsidioCausado");
                        subsidioCausado.setValue(otroPagos.getTotalGravado().setScale(2, RoundingMode.HALF_UP).toPlainString());
                        subsidioAlEmpleo.setAttributeNode(subsidioCausado);
                    }
                }
            }

            // CTR-15.8: incapacidades de la plantilla (NOM86 y NOM94); va después de OtrosPagos.
            mx.com.rocketnegocios.util.IncapacidadesNomina.agregar(doc, pagos, listaIncapacidad);

            ////
            File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0.xslt"));
            StreamSource sourceXSL = new StreamSource(xslt);
            System.out.println("Probando2");

            DOMSource source = new DOMSource(doc);
            tempFile = ImagenesImpreso.temporal(".xml");//Inicio calcula cadena original
            System.out.println("Probando3");

            StreamResult sourceXML = new StreamResult(tempFile);
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            // 3. Configurar el encoding en minúsculas
            transformer.setOutputProperty(OutputKeys.ENCODING, "utf-8");

            // 4. Configurar otras propiedades de formato si es necesario
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");

            transformer.transform(source, sourceXML);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();   //CadenaOrignal
            StreamResult cadenaOriginal = new StreamResult(baos);

            StreamSource sourceXml2 = new StreamSource(tempFile);
            TransformerFactory tFactory = TransformerFactory.newInstance();
            Transformer trasnformer2 = tFactory.newTransformer(sourceXSL);
            //trasnformer2.transform(sourceXml2, cadenaOriginal);
            trasnformer2.transform(sourceXml2, cadenaOriginal);

            cadOrig = new String(baos.toByteArray(), StandardCharsets.UTF_8); // FIX//CadenaOriginal
            //crearSello(cadOrig);
            //crearCertificado();
            System.out.println("=== XML ANTES DE APLICAR SELLO Y CERTIFICADO ===");
            System.out.println("============= Datos =============");
            System.out.println("Encoding JVM: " + System.getProperty("file.encoding"));
            System.out.println("Cadena Origen: " + cadOrig);

            // Imprimir contenido del XML generado antes de modificarlo
            try (BufferedReader reader = new BufferedReader(new FileReader(tempFile))) {
                String linea;
                while ((linea = reader.readLine()) != null) {
                    System.out.println(linea);
                }
            } catch (IOException e) {
                System.err.println("Error al leer el XML temporal: " + e.getMessage());
            }
            System.out.println("=================================================");

            //cadOrig = baos.toString("UTF-8");                                            //CadenaOriginal
            //crearSello(cadOrig);
            //crearCertificado();
            leerCfdi(tempFile);
            if (modificarXml(cadOrig, tempFile, solicitudTrabajador)) {
                valor = true;
            } else {
                valor = false;
            }
            //valor = modificarXml(selloCompl, certificado, cadenaOriginalCompl, tempFile, solicitudTrabajador);

        } catch (Exception ex) {
            System.err.println("Ocurrio un error en la creacion del XML: " + ex.getLocalizedMessage());
        } finally {
            ImagenesImpreso.borrar(tempFile);
        }

        return valor;
    }

    public boolean modificarXml(String xml, File xmlAc, RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) throws Exception {
        DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
        docFactory.setNamespaceAware(true); // 🔥 IMPORTANTE
        DocumentBuilder builder = docFactory.newDocumentBuilder();
        Document doc = builder.parse(xmlAc);
        leerCfdi(xmlAc);

        boolean valorModifica = false;
        File tempFile = xmlAc;

        // 🔹 Primero generamos una copia limpia del XML sin sello/certificado
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        Result output = new StreamResult(tempFile);
        Source input = new DOMSource(doc);
        transformer.transform(input, output);

        // 🔹 Calculamos los MD5 ANTES de modificar el XML
        System.out.println("=== HASHES ANTES DE SELLO Y CERTIFICADO ===");
        System.out.println("MD5 de la cadena original: " + getMD5FromString(xml));
        System.out.println("MD5 del archivo temporal (sin sello/certificado): " + getMD5FromFile(tempFile));
        System.out.println("===========================================");

        // 🔹 Imprimir contenidos
        System.out.println("=== CONTENIDO DE LA CADENA ORIGINAL (String xml) ===");
        System.out.println(xml);  // aquí imprimes directamente el string que usas para crear el sello
        System.out.println("===================================================");

        System.out.println("=== CONTENIDO DEL ARCHIVO TEMPORAL (XML sin sello/certificado) ===");
        try (BufferedReader reader = new BufferedReader(new FileReader(tempFile))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                System.out.println(linea);
            }
        } catch (IOException e) {
            System.err.println("Error al leer el XML temporal: " + e.getMessage());
        }
        System.out.println("=================================================================");

        // 🔹 Ahora sí: modificamos el XML con sello y certificado
        NodeList items = doc.getElementsByTagName("cfdi:Comprobante");
        for (int i = 0; i < items.getLength(); i++) {
            Element element = (Element) items.item(i);
            element.setAttribute("Sello", crearSello(xml));
            element.setAttribute("Certificado", crearCertificado());
        }

        // Guardamos de nuevo el archivo ya modificado
        transformer = TransformerFactory.newInstance().newTransformer();
        // Forzar UTF-8 (Muy importante)
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        transformer.setOutputProperty(OutputKeys.METHOD, "xml");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");

        output = new StreamResult(tempFile);
        input = new DOMSource(doc);
        transformer.transform(input, output);

        // 🔹 Si quieres, también puedes imprimir el MD5 después de aplicar sello
        System.out.println("MD5 del archivo temporal (con sello/certificado): " + getMD5FromFile(tempFile));

        if (timbra(tempFile.getPath(), xml, solicitudTrabajador)) {
            valorModifica = true;
        }
        return valorModifica;
    }

    public boolean timbra(String nombre, String cadOriginal, RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        System.out.println("nombre: " + nombre + " | cadOriginal: " + cadOriginal);
        leerCfdi(new File(nombre));
        boolean valorTimbra = false;
        pdfPendiente = false;
        errorXsd = null;
        try {
            System.out.println("PARTE 1");
            String xml = new String(Files.readAllBytes(new File(nombre).toPath()), StandardCharsets.UTF_8);
            System.out.println("PARTE 2");
            // A1: si el XML no cumple los XSD del SAT, no se manda al PAC ni se gasta un timbre.
            List<String> erroresFechas = ReglasNomina.fechasInvertidas(xml);
            if (!erroresFechas.isEmpty()) {
                errorXsd = ReglasNomina.resumen(erroresFechas, 1000);
                cfdisId.setRespuestaTimbrado(ReglasNomina.resumen(erroresFechas, 250));
                return false;
            }
            List<String> erroresXsd = ValidadorXsd.revisar(xml);
            if (!erroresXsd.isEmpty()) {
                errorXsd = ValidadorXsd.resumen(erroresXsd, 1000);
                cfdisId.setRespuestaTimbrado(ValidadorXsd.resumen(erroresXsd, 250));
                return false;
            }
            // CTR-15.7: reglas de la matriz de nómina rev. E que el XSD no revisa (mismo campo de error).
            List<String> erroresMatriz = ReglasNomina.revisar(xml);
            if (!erroresMatriz.isEmpty()) {
                errorXsd = ReglasNomina.resumen(erroresMatriz, 1000);
                cfdisId.setRespuestaTimbrado(ReglasNomina.resumen(erroresMatriz, 250));
                return false;
            }

            Sefactura sf = mx.com.rocketnegocios.util.PacSimulado.clienteParaTimbrar(); // URL y credenciales: ConfigPac; null con el PAC simulado
            System.out.println("PARTE 222");
            System.out.println("resultadoEmma: " + sf);
            // R5: si el PAC no responde, se reenvía una vez el mismo XML sellado. Si sigue sin responder, se
            // guarda ese XML para reenviarlo igual en el siguiente intento, sin volver a sellar.
            RespuestaTimbrado rt;
            try {
                rt = mx.com.rocketnegocios.util.PacSimulado.pedirTimbreConReenvio(sf, xml);
            } catch (Exception sinRespuesta) {
                guardarPendiente(solicitudTrabajador, xml, "el PAC no respondió (" + sinRespuesta.getMessage() + ")");
                return false;
            }
            System.out.println("PARTE 22");
            System.out.println("resultado: " + rt.getResultado());
            // R8: solo cuenta como timbrado si regresa un TimbreFiscalDigital con UUID válido.
            RespuestaPac.Timbre timbre = RespuestaPac.leer(rt.getXml());
            if (timbre == null && rt.getResultado() != null && rt.getResultado().length() > 0) {
                System.out.println("Error al generar timbrado: " + rt.getResultado());
                // Un solo mensaje por recibo, con el nombre del trabajador y la respuesta del PAC.
                errorXsd = TimbradoUtil.avisoRechazoPac(rt.getResultado());
                cfdisId.setRespuestaTimbrado(rt.getResultado());
            } else if (timbre == null) {
                // R8 y R17: sin error y sin timbre no se sabe si timbró; se guarda para reenviarlo igual.
                guardarPendiente(solicitudTrabajador, xml, "el PAC respondió sin TimbreFiscalDigital");
            } else {
                String selloSAT = " ";
                String noCertSAT = " ";
                String fechaTimbrado = " ";
                String Uuid = " ";
                String selloCFDI = " ";
                String xmlTimbrado = rt.getXml();
                String rfcProvCertif = " ";
                cfdisId.setXmlTrama(xmlTimbrado);
                System.out.println("ProbandoT");
                // R3: si el PAC no manda el QR, se arma con los datos del CFDI.
                byte[] codQR = RespuestaPac.qr(rt.getCadenaCodigo(), timbre);
                archivo.setArchivoQR(codQR);
                byte[] xmlTimbradoB = xmlTimbrado.getBytes("UTF-8");
                selloSAT = timbre.getSelloSat();
                noCertSAT = timbre.getNoCertificadoSat();
                fechaTimbrado = timbre.getFechaTimbrado();
                Uuid = timbre.getUuid();
                selloCFDI = timbre.getSelloCfd();
                rfcProvCertif = timbre.getRfcProvCertif();
                cfdisId.setUuid(Uuid);
                archivo.setArchivoXml(xmlTimbradoB);
                //String nombreXml = cfdisId.getSerie() + "_" + cfdisId.getFolio() + ".xml";
                String nombreXml = Uuid + ".xml";
                archivosZipGlobal.add(new ArchivoZipDTO(nombreXml, xmlTimbradoB));
                cfdisId.setEstatus("Timbrado");
                cfdisId.setRespuestaTimbrado("Timbrado de forma correcta");
                System.out.println("PARTE 3");
                System.out.println(noCertSAT + " | " + fechaTimbrado + " | " + Uuid + " | " + selloCFDI + " | " + selloSAT + " | " + rfcProvCertif);
                // R1: el PAC ya timbró; si falla el PDF, el recibo se guarda igual y se avisa.
                valorTimbra = true;
                if (cfdisId.getTipoComprobante().equals("N")) {
                    try {
                        crearPDF(selloSAT, noCertSAT, fechaTimbrado, Uuid, selloCFDI, codQR, cadOriginal, rfcProvCertif, solicitudTrabajador);
                        // crearPDF atrapa por su cuenta los errores de Jasper: revisar que sí haya PDF.
                        if (archivo.getArchivoPdf() == null) {
                            pdfPendiente = true;
                        }
                    } catch (Exception ePdf) {
                        pdfPendiente = true;
                        Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.SEVERE,
                                "Recibo timbrado con UUID " + Uuid + ", pero no se pudo generar el PDF", ePdf);
                    }
                    System.out.println("Paso if");
                } else {
                    //crearPDFPago(selloSAT, noCertSAT, fechaTimbrado, Uuid, selloCFDI, codQR, cadOriginal, rfcProvCertif);
                    System.out.println("El CFDI no es tipo de comprobante para Nomina");
                }
                System.out.println("ProbandoT6");
                //crearArchivo(xmltimbrado);
                System.out.println("Ya termine ");
            }
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getLocalizedMessage());
            e.printStackTrace();
        }
        System.out.println("PARTE 4");
        return valorTimbra;
    }

    public static String hashMD5(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public static String hashSHA256(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private String getMD5FromString(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] messageDigest = md.digest(input.getBytes("UTF-8"));
        BigInteger no = new BigInteger(1, messageDigest);
        String hashtext = no.toString(16);
        while (hashtext.length() < 32) {
            hashtext = "0" + hashtext;
        }
        return hashtext;
    }

    private String getMD5FromFile(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] fileBytes = Files.readAllBytes(file.toPath());
        byte[] digest = md.digest(fileBytes);
        BigInteger no = new BigInteger(1, digest);
        String hashtext = no.toString(16);
        while (hashtext.length() < 32) {
            hashtext = "0" + hashtext;
        }
        return hashtext;
    }

    public String crearSello(String xml) throws Exception {
        String xml1 = xml.replace("FILTRO ACEITE", "Filtro Aceite");
        PKCS8Key pkcs8 = new PKCS8Key(cfdisId.getCertificados_Id().getLlavePrivada(), cfdisId.getCertificados_Id().getContraseniaLlavePrivada().toCharArray());
        KeyFactory privateKeyFact = KeyFactory.getInstance("RSA");
        PKCS8EncodedKeySpec pkcs8Encoded = new PKCS8EncodedKeySpec(pkcs8.getDecryptedBytes());
        PrivateKey privateKey = privateKeyFact.generatePrivate(pkcs8Encoded);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        byte[] cadenaOriginalArray = xml1.getBytes(StandardCharsets.UTF_8);
        signature.update(cadenaOriginalArray);
        String firma = new String(Base64.getEncoder().encode(signature.sign()));
        System.out.println("firma: " + firma);
        System.out.println("Sello: " + firma);
        System.out.println("MD5 sello: " + hashMD5(firma));
        return firma;
    }

    public String crearCertificado() throws Exception {
        String certificadoB64 = new String(Base64.getEncoder().encode(cfdisId.getCertificados_Id().getCertificadoSelloDigital()));
        System.out.println("certificado: " + certificadoB64);
        return certificadoB64;
    }

    public String leerCfdi(File xml) {
        File archivo1 = xml;
        FileReader fr = null;
        BufferedReader br = null;
        String linea = " ";
        String contenido = null;
        try {
            //fr = new FileReader(archivo1);
            //br = new BufferedReader(fr);
            br = new BufferedReader(new InputStreamReader(new FileInputStream(archivo1), StandardCharsets.UTF_8));

            while ((linea = br.readLine()) != null) {
                System.out.println("Lineas del archivo XML Nomina: " + linea);
                contenido = linea;
                cfdisId.setXmlTrama(linea);
            }
        } catch (IOException ex) {
            ex.getMessage();
        } finally {
            try {
                if (fr != null) {
                    fr.close();
                }
            } catch (IOException e) {
                e.getMessage();
            }
        }
        return contenido;
    }

    public static String stripAccents(String str) {
        if (str == null) {
            return null;
        }
        char[] array = str.toCharArray();
        for (int index = 0; index < array.length; index++) {
            int pos = ORIGINAL.indexOf(array[index]);
            if (pos > -1) {
                array[index] = REPLACEMENT.charAt(pos);
            }
        }
        return new String(array);
    }

    public void crearPDF(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, byte[] codigoQR, String cadenaOrig, String rfcProvCertif, RnGcNomSolicitudTrabajadorTbl soliTrsbajador) throws JRException, IOException, ParseException {
        try (ImagenesImpreso imagenes = new ImagenesImpreso(obtenerImagen(), codigoQR)) {
            crearPDF(selloSAT, noCertSAT, fechaTimbrado, Uuid, selloCFDI, imagenes, rfcProvCertif, soliTrsbajador);
        }
    }

    private void crearPDF(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, ImagenesImpreso imagenes, String rfcProvCertif, RnGcNomSolicitudTrabajadorTbl soliTrsbajador) throws JRException, IOException, ParseException {
        System.out.println("Generando PDF");
        tipoContrato = new RnGcNomTipocontratoTbl();
        estado = new RnGcNomEstadosTbl();
        listaPercepciones = new ArrayList<>();
        listaDeducciones = new ArrayList<>();
        tipoContrato = tipoContratoFacade.obtenerXId(soliTrsbajador.getTrabajadorId().getTipoContratoId());
        estado = estadoFacade.obtenerXId(soliTrsbajador.getTrabajadorId().getEntidadFederativaId().getId());
        listaPercepciones = solicitudLineasFacade.obtenerPercepciones(soliTrsbajador.getId());
        // Los mismos importes que el XML: subsidio aplicado contra el ISR y OtroPago 002 en 0.
        List<RnGcNomSolicitudesLineasTbl> otrosPagosPdf = solicitudLineasFacade.obtenerOtrosPagosConTipoRegistro(soliTrsbajador.getId());
        listaDeducciones = solicitudLineasFacade.obtenerDeducciones(soliTrsbajador.getId());
        List<RnGcNomSolicitudesLineasTbl> deduccionesPdf = SubsidioEmpleoNomina.deducciones(
                listaDeducciones, SubsidioEmpleoNomina.subsidioCausado(otrosPagosPdf));
        BigDecimal subtotalPdf = SeparacionIndemnizacionNomina.totalPercepciones(listaPercepciones)
                .add(SubsidioEmpleoNomina.totalOtrosPagos(otrosPagosPdf)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal descuentoPdf = SubsidioEmpleoNomina.totalDeducciones(deduccionesPdf);
        BigDecimal totalPdf = subtotalPdf.subtract(descuentoPdf);
        cfdisId.setImporte(totalPdf.doubleValue());
        cfdisId.setSaldoPagado(totalPdf.doubleValue());
        cfdisId.setSaldoInsoluto(totalPdf.doubleValue());
        System.out.println("Generando PDF - Parte 3");
        Map<String, Object> parametros = new HashMap<String, Object>();
        parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
        parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
        parametros.put("Nombre_Receptor", soliTrsbajador.getTrabajadorId().getNombreCompleto());
        parametros.put("RFC_Receptor", soliTrsbajador.getTrabajadorId().getRfc());
        parametros.put("RegimenFiscal", cfdisId.getClaveRegimenFiscal());
        parametros.put("NoSerie_CSD", SerieComprobante.efectiva(cfdisId.getSerie())); // sin serie no sale en el PDF
        parametros.put("Folio_Fiscal", cfdisId.getFolio());
        parametros.put("CodigoPostal", String.format("%05d", cfdisId.getLugarExpedicion())); // 06060, no 6060
        parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
        parametros.put("QR", imagenes.getQr());
        parametros.put("Logo", imagenes.getLogo());
        System.out.println("Generando PDF - Parte 4");
        if (cfdisId.getClaveRegimenFiscal() != null) {
            switch (cfdisId.getClaveRegimenFiscal()) {
                case "601":
                    parametros.put("RegimenFiscal", "601 - General de Ley Personas Morales");
                    break;
                case "603":
                    parametros.put("RegimenFiscal", "603 - Personas Morales con Fines no Lucrativos");
                    break;
                case "605":
                    parametros.put("RegimenFiscal", "605 - Sueldos y Salarios e Ingresos Asimilados a Salarios");
                    break;
                case "606":
                    parametros.put("RegimenFiscal", "606 - Arrendamiento");
                    break;
                case "608":
                    parametros.put("RegimenFiscal", "608 - Demás Ingresos");
                    break;
                case "609":
                    parametros.put("RegimenFiscal", "609 - Consolidación");
                    break;
                case "610":
                    parametros.put("RegimenFiscal", "610 - Residentes en el Extranjero sin Establecimiento Permanente en México");
                    break;
                case "611":
                    parametros.put("RegimenFiscal", "611 - Ingresos por Dividendos (socios y accionistas)");
                    break;
                case "612":
                    parametros.put("RegimenFiscal", "612 - Personas Físicas con Actividades Empresariales y Profesionales");
                    break;
                case "614":
                    parametros.put("RegimenFiscal", "614 - Ingresos por Intereses");
                    break;
                case "616":
                    parametros.put("RegimenFiscal", "616 - Sin Obligaciones Fiscales");
                    break;
                case "620":
                    parametros.put("RegimenFiscal", "620 - Sociedades Cooperativas de Producción que Optan por Diferir sus Ingresos");
                    break;
                case "621":
                    parametros.put("RegimenFiscal", "621 - Incorporación Fiscal");
                    break;
                case "622":
                    parametros.put("RegimenFiscal", "622 - Actividades Agricolas, Ganaderas, Silvícolas y Pesqueras");
                    break;
                case "623":
                    parametros.put("RegimenFiscal", "623 - Opcional para Grupos de Sociedades");
                    break;
                case "624":
                    parametros.put("RegimenFiscal", "624 - Coordinados");
                    break;
                case "628":
                    parametros.put("RegimenFiscal", "628 - Hidrocarburos");
                    break;
                case "607":
                    parametros.put("RegimenFiscal", "607 - Régimen de Enajenación o Adquisicion de Bienes");
                    break;
                case "629":
                    parametros.put("RegimenFiscal", "629 - De los Regímenes Fiscales Preferentes y de las Empresas Multinacionales");
                    break;
                case "630":
                    parametros.put("RegimenFiscal", "630 - Enajenación de Acciones en Bolsa de Valores");
                    break;
                case "615":
                    parametros.put("RegimenFiscal", "615 - Régimen de los Ingresos por Obtencion de Premios");
                    break;
                default:
                    parametros.put("RegimenFiscal", "-");
                    break;
            }
        }
        System.out.println("Generando PDF - Parte 5");
        parametros.put("EfectoComprobante", "N - Nomina");
        parametros.put("Uso_CFDI", "CN01 - Nómina"); // mismo UsoCFDI que el XML
        parametros.put("FormaPago", null); // el XML de nómina no lleva FormaPago (crearXML lo omite con TipoComprobante N)
        parametros.put("MetodoPago", "PUE - Pago en una sola exhibicion");
        parametros.put("moneda", "MXN - Peso Mexicano");
        parametros.put("listaPercepciones", listaPercepciones);
        parametros.put("listaDeducciones", deduccionesPdf);
        parametros.put("otrosPagos", SubsidioEmpleoNomina.textoRecibo(otrosPagosPdf, listaDeducciones));
        parametros.put("valorUnitario", subtotalPdf);
        parametros.put("importe", subtotalPdf);
        parametros.put("descuento", descuentoPdf);
        parametros.put("Subtotal", subtotalPdf);
        parametros.put("Total", totalPdf);
        parametros.put("CURP_Receptor", soliTrsbajador.getTrabajadorId().getCurp());
        parametros.put("NSS_Receptor", soliTrsbajador.getTrabajadorId().getNss());
        parametros.put("puesto", soliTrsbajador.getTrabajadorId().getPuesto());
        parametros.put("riesgoPuesto", descripcionRiesgoPuesto(soliTrsbajador.getTrabajadorId()));
        parametros.put("tipoContrato", tipoContrato.getCveTipoContrato() + " - " + tipoContrato.getDescripcion());
        parametros.put("tipoRegimen", soliTrsbajador.getTrabajadorId().getTipoPersona());
        parametros.put("banco", soliTrsbajador.getTrabajadorId().getBanco());
        parametros.put("cuentaBancaria", soliTrsbajador.getTrabajadorId().getCuentaBancaria());
        if (soliTrsbajador.getTrabajadorId().getTipoJornadaTblId() != null) {
            parametros.put("tipoJornada", soliTrsbajador.getTrabajadorId().getTipoJornadaTblId().getCveTipoJornada() + " - " + soliTrsbajador.getTrabajadorId().getTipoJornadaTblId().getDescripcion());
        }
        System.out.println("Generando PDF - Parte medio");
        parametros.put("claveFederativa", estado.getCveEstado());
        parametros.put("N_empleado", soliTrsbajador.getTrabajadorId().getNoTrabajador());
        leyendasRecibo(parametros, soliTrsbajador.getTrabajadorId());
        parametros.put("importeLetra", importeLetra(totalPdf));
        parametros.put("tipoNomina", soliTrsbajador.getSolicitudId().getPeriodoNominaId().getNominaId().getTipoNominaId().getCveTipoNomina() + " - " + soliTrsbajador.getSolicitudId().getPeriodoNominaId().getNominaId().getTipoNominaId().getDescripcion());
        parametros.put("fechaInicialPago", solicitud.getPeriodoNominaId().getFechaInicio());
        parametros.put("diasPagados", soliTrsbajador.getDiasPagados());
        parametros.put("fechaPago", soliTrsbajador.getFechaPago());
        parametros.put("fechaFinalPago", solicitud.getPeriodoNominaId().getFechaFin());
        // D2 de la plantilla (se guarda en rfc); D3, guardado en registroPatronal, es la razón social
        parametros.put("registroPatronal", tipoContrato != null && ReglasNomina.llevaRegistroPatronal(tipoContrato.getCveTipoContrato()) ? solicitud.getRfc() : null);
        parametros.put("fechaInicioLaboral", soliTrsbajador.getTrabajadorId().getFechaInicio());
        parametros.put("totalPercepciones", String.valueOf(subtotalPdf.doubleValue()));
        parametros.put("totalDeducciones", String.valueOf(descuentoPdf.doubleValue()));
        parametros.put("importeNeto", String.valueOf(totalPdf.doubleValue()));
        parametros.put("Uuid", Uuid);
        parametros.put("rfcProvCertif", rfcProvCertif);
        parametros.put("noCertificadoSAT", noCertSAT);
        parametros.put("fechaCertificacion", fechaTimbrado);
        RespuestaPac.ponerEnReporte(parametros, cfdisId.getXmlTrama());
        parametros.put("sello_CFDI", selloCFDI);
        parametros.put("sello_SAT", selloSAT);
        // El PDF lleva solo los datos del trabajador que trae el XML timbrado (Antigüedad incluida)
        ReceptorReciboPdf.soloLoDelXml(parametros, ReceptorReciboPdf.datosDelXml(cfdisId.getXmlTrama()));
        NominaPdf.ponerEnReporte(parametros, cfdisId.getXmlTrama());

        //Guardar PDF físicamente en la ruta de timbrados con el nombre del UUID
        try {
            System.out.println("Generando PDF - Parte 6");
            File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/complemento_nomina.jasper"));

            if (!jasper.exists()) {
                System.err.println("El archivo .jasper no existe en: " + jasper.getAbsolutePath());
                return;
            }

            JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());
            byte[] pdf = JasperExportManager.exportReportToPdf(jasperPrint);
            archivo.setArchivoPdf(pdf);

            // Guardar en variable global
            //setArchivoPdfGlobal(pdf);
            //String nombrePdf = cfdisId.getSerie() + "_" + cfdisId.getFolio() + ".pdf";
            String nombrePdf = Uuid + ".pdf";
            archivosZipGlobal.add(new ArchivoZipDTO(nombrePdf, pdf));
            System.out.println("Generando PDF - Parte 7");

            /*String rutaTimbrados = "C:\\Users\\Joaquin\\Documents\\NetBeansProjects\\RN_GC\\web\\resources\\Archivos\\timbrados";
            String nombreArchivoPDF = "CFDI_TIMBRADO_" + Uuid + ".pdf";
            File archivoPDF = new File(rutaTimbrados, nombreArchivoPDF);
            FileOutputStream fosPdf = new FileOutputStream(archivoPDF);
            fosPdf.write(pdf);
            fosPdf.close();*/
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error al generar el PDF: " + e.getMessage());
        }
        System.out.println("Generando PDF - Final");
    }

    public void descargarVistaPrevia() {
        System.out.println("Inicando vista previa");
        try (ImagenesImpreso imagenes = new ImagenesImpreso(obtenerImagen(), null)) {
            if (seleccionados != null && !seleccionados.isEmpty() && seleccionados.size() > 0) {
                System.out.println("Entro al if");
                cfdisId.setClaveRegimenFiscal(cfdisId2.getClaveRegimenFiscal());
                cfdisId.setLugarExpedicion(cfdisId2.getLugarExpedicion());
                List<byte[]> pdfs = new ArrayList<>();
                System.out.println("Parte 2");
                for (RnGcNomSolicitudTrabajadorTbl soliTrabajador : seleccionados) {
                    nomina = new RnGcNomNominasTbl();
                    tipoContrato = new RnGcNomTipocontratoTbl();
                    estado = new RnGcNomEstadosTbl();
                    //tipoJornada = new RnGcNomTipojornadaTbl();
                    //riesgoPuesto = new RnGcNomRiesgopuestoTbl();

                    listaPercepciones = new ArrayList<>();
                    listaDeducciones = new ArrayList<>();

                    nomina = nominaFacade.obtenerNominaPorIdUnico(soliTrabajador.getSolicitudId().getNominaId());
                    tipoContrato = tipoContratoFacade.obtenerXId(soliTrabajador.getTrabajadorId().getTipoContratoId());
                    estado = estadoFacade.obtenerXId(soliTrabajador.getTrabajadorId().getEntidadFederativaId().getId());
                    System.out.println("Id de estado: " + soliTrabajador.getTrabajadorId().getEntidadFederativaId().getId());

                    listaPercepciones = solicitudLineasFacade.obtenerPercepciones(soliTrabajador.getId());
                    listaDeducciones = solicitudLineasFacade.obtenerDeducciones(soliTrabajador.getId());
                    System.out.println("Prueba fase 1");
                    cfdisId.setImporte(soliTrabajador.getImporteNeto().doubleValue());
                    cfdisId.setSaldoPagado(soliTrabajador.getImporteNeto().doubleValue());
                    cfdisId.setSaldoInsoluto(soliTrabajador.getImporteNeto().doubleValue());
                    System.out.println("Prueba fase 2");


                    System.out.println("Parte Media");
                    Map<String, Object> parametros = new HashMap<String, Object>();
                    parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
                    parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
                    parametros.put("Nombre_Receptor", soliTrabajador.getTrabajadorId().getNombreCompleto());
                    parametros.put("RFC_Receptor", soliTrabajador.getTrabajadorId().getRfc());
                    parametros.put("CodigoPostalReceptor", soliTrabajador.getTrabajadorId().getCodigoPostal());
                    parametros.put("RegimenFiscalReceptor", NominaPdf.REGIMEN_RECEPTOR);
                    parametros.put("RegimenFiscal", cfdisId.getClaveRegimenFiscal());
                    System.out.println("Parte Media 0");
                    parametros.put("NoSerie_CSD", SerieComprobante.efectiva(cfdisId.getSerie())); // sin serie no sale en el PDF
                    parametros.put("Folio_Fiscal", cfdisId.getFolio());
                    parametros.put("CodigoPostal", String.format("%05d", cfdisId.getLugarExpedicion())); // 06060, no 6060
                    parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
                    parametros.put("QR", null); // sin timbre no hay QR
                    parametros.put("Logo", imagenes.getLogo());
                    System.out.println("Parte Media 1");
                    if (cfdisId.getClaveRegimenFiscal() != null) {
                        switch (cfdisId.getClaveRegimenFiscal()) {
                            case "601":
                                parametros.put("RegimenFiscal", "601 - General de Ley Personas Morales");
                                break;
                            case "603":
                                parametros.put("RegimenFiscal", "603 - Personas Morales con Fines no Lucrativos");
                                break;
                            case "605":
                                parametros.put("RegimenFiscal", "605 - Sueldos y Salarios e Ingresos Asimilados a Salarios");
                                break;
                            case "606":
                                parametros.put("RegimenFiscal", "606 - Arrendamiento");
                                break;
                            case "608":
                                parametros.put("RegimenFiscal", "608 - Demás Ingresos");
                                break;
                            case "609":
                                parametros.put("RegimenFiscal", "609 - Consolidación");
                                break;
                            case "610":
                                parametros.put("RegimenFiscal", "610 - Residentes en el Extranjero sin Establecimiento Permanente en México");
                                break;
                            case "611":
                                parametros.put("RegimenFiscal", "611 - Ingresos por Dividendos (socios y accionistas)");
                                break;
                            case "612":
                                parametros.put("RegimenFiscal", "612 - Personas Físicas con Actividades Empresariales y Profesionales");
                                break;
                            case "614":
                                parametros.put("RegimenFiscal", "614 - Ingresos por Intereses");
                                break;
                            case "616":
                                parametros.put("RegimenFiscal", "616 - Sin Obligaciones Fiscales");
                                break;
                            case "620":
                                parametros.put("RegimenFiscal", "620 - Sociedades Cooperativas de Producción que Optan por Diferir sus Ingresos");
                                break;
                            case "621":
                                parametros.put("RegimenFiscal", "621 - Incorporación Fiscal");
                                break;
                            case "622":
                                parametros.put("RegimenFiscal", "622 - Actividades Agricolas, Ganaderas, Silvícolas y Pesqueras");
                                break;
                            case "623":
                                parametros.put("RegimenFiscal", "623 - Opcional para Grupos de Sociedades");
                                break;
                            case "624":
                                parametros.put("RegimenFiscal", "624 - Coordinados");
                                break;
                            case "628":
                                parametros.put("RegimenFiscal", "628 - Hidrocarburos");
                                break;
                            case "607":
                                parametros.put("RegimenFiscal", "607 - Régimen de Enajenación o Adquisicion de Bienes");
                                break;
                            case "629":
                                parametros.put("RegimenFiscal", "629 - De los Regímenes Fiscales Preferentes y de las Empresas Multinacionales");
                                break;
                            case "630":
                                parametros.put("RegimenFiscal", "630 - Enajenación de Acciones en Bolsa de Valores");
                                break;
                            case "615":
                                parametros.put("RegimenFiscal", "615 - Régimen de los Ingresos por Obtencion de Premios");
                                break;
                            default:
                                parametros.put("RegimenFiscal", "-");
                                break;
                        }
                    }
                    parametros.put("EfectoComprobante", "N - Nomina");
                    parametros.put("Uso_CFDI", "CN01 - Nómina"); // mismo UsoCFDI que el XML
                    parametros.put("FormaPago", null); // el XML de nómina no lleva FormaPago (crearXML lo omite con TipoComprobante N)
                    parametros.put("MetodoPago", "PUE - Pago en una sola exhibicion");
                    parametros.put("moneda", "MXN - Peso Mexicano");
                    System.out.println("Parte Media 109");
                    parametros.put("listaPercepciones", listaPercepciones);
                    // Igual que el recibo timbrado: el ISR ya con el subsidio restado, para que cuadre con el total.
                    List<RnGcNomSolicitudesLineasTbl> otrosPagosPdf = solicitudLineasFacade.obtenerOtrosPagosConTipoRegistro(soliTrabajador.getId());
                    parametros.put("listaDeducciones", SubsidioEmpleoNomina.deducciones(listaDeducciones,
                            SubsidioEmpleoNomina.subsidioCausado(otrosPagosPdf)));
                    parametros.put("otrosPagos", SubsidioEmpleoNomina.textoRecibo(otrosPagosPdf, listaDeducciones));
                    System.out.println("Parte Media 11");
                    parametros.put("valorUnitario", soliTrabajador.getTotalPercepciones());
                    parametros.put("importe", soliTrabajador.getTotalPercepciones());
                    parametros.put("descuento", soliTrabajador.getTotalDeducciones());
                    parametros.put("Subtotal", soliTrabajador.getTotalPercepciones());
                    parametros.put("Total", soliTrabajador.getImporteNeto());
                    parametros.put("CURP_Receptor", soliTrabajador.getTrabajadorId().getCurp());
                    parametros.put("NSS_Receptor", soliTrabajador.getTrabajadorId().getNss());
                    parametros.put("puesto", soliTrabajador.getTrabajadorId().getPuesto());
                    parametros.put("riesgoPuesto", descripcionRiesgoPuesto(soliTrabajador.getTrabajadorId()));
                    parametros.put("tipoContrato", tipoContrato.getCveTipoContrato() + " - " + tipoContrato.getDescripcion());
                    parametros.put("tipoRegimen", soliTrabajador.getTrabajadorId().getTipoPersona());
                    System.out.println("Parte Media 133");
                    parametros.put("banco", soliTrabajador.getTrabajadorId().getBanco());
                    System.out.println("Parte Media 133-1");
                    parametros.put("cuentaBancaria", soliTrabajador.getTrabajadorId().getCuentaBancaria());
                    System.out.println("Parte Media 133-2");

                    if (soliTrabajador.getTrabajadorId().getTipoJornadaTblId() != null) {
                        parametros.put("tipoJornada", soliTrabajador.getTrabajadorId().getTipoJornadaTblId().getCveTipoJornada() + " - " + soliTrabajador.getTrabajadorId().getTipoJornadaTblId().getDescripcion());
                    }

                    System.out.println("Parte Media 133-4");
                    parametros.put("claveFederativa", estado.getCveEstado());
                    System.out.println("Parte Media 1334");
                    parametros.put("N_empleado", soliTrabajador.getTrabajadorId().getNoTrabajador());
                    leyendasRecibo(parametros, soliTrabajador.getTrabajadorId());
                    parametros.put("importeLetra", importeLetra(soliTrabajador.getImporteNeto()));
                    parametros.put("tipoNomina", nomina.getTipoNominaId().getCveTipoNomina() + " - " + nomina.getTipoNominaId().getDescripcion());
                    System.out.println("Parte Media 1335");
                    parametros.put("fechaInicialPago", solicitud.getPeriodoNominaId().getFechaInicio());
                    parametros.put("diasPagados", soliTrabajador.getDiasPagados());
                    parametros.put("fechaPago", soliTrabajador.getFechaPago());
                    parametros.put("fechaFinalPago", solicitud.getPeriodoNominaId().getFechaFin());
                    // D2 de la plantilla (se guarda en rfc); D3, guardado en registroPatronal, es la razón social
                    parametros.put("registroPatronal", tipoContrato != null && ReglasNomina.llevaRegistroPatronal(tipoContrato.getCveTipoContrato()) ? solicitud.getRfc() : null);
                    parametros.put("fechaInicioLaboral", soliTrabajador.getTrabajadorId().getFechaInicio());
                    System.out.println("Parte Media 1337");
                    parametros.put("totalPercepciones", String.valueOf(soliTrabajador.getTotalPercepciones().doubleValue()));
                    parametros.put("totalDeducciones", String.valueOf(soliTrabajador.getTotalDeducciones().doubleValue()));
                    parametros.put("importeNeto", String.valueOf(soliTrabajador.getImporteNeto().doubleValue()));
                    System.out.println("Parte Media 189");
                    System.out.println("Parte Media 189-1");

                    System.out.println("Parte Media 189-2");
                    parametros.put("sindicalizado", soliTrabajador.getTrabajadorId().getSindicalizado());
                    // Aún no hay XML timbrado: los mismos datos que llevará el XML del recibo
                    ReceptorReciboPdf.soloLoDelXml(parametros, ReceptorReciboPdf.datosEsperados(soliTrabajador.getTrabajadorId(),
                            tipoContrato == null ? null : tipoContrato.getCveTipoContrato(), solicitud.getRfc(), solicitud.getPeriodoNominaId().getFechaFin()));
                    System.out.println("Parte Media final");
                    File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/complemento_nomina.jasper"));

                    try {
                        JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());
                        pdfs.add(JasperExportManager.exportReportToPdf(jasperPrint));
                    } catch (Exception e) {
                        System.out.println("Error al generar el PDF para " + soliTrabajador.getTrabajadorId().getNombreCompleto());
                        e.printStackTrace();
                    }
                    System.out.println("Parte 3");
                    System.out.println("Total de PDFs generados: " + pdfs.size());
                }

                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                ZipOutputStream zout = new ZipOutputStream(bos);
                System.out.println("Parte 4");
                for (int i = 0; i < pdfs.size(); i++) {
                    System.out.println("pdfs2: " + pdfs.get(i) + " | " + new SimpleDateFormat("dd-MM-yyyy_HH:mm:ss").format(new Date()) + " | " + (i + 1));
                    ZipEntry entry = new ZipEntry("VistaPreviaNomina_" + seleccionados.get(i).getTrabajadorId().getNombre() + "_" + new SimpleDateFormat("dd-MM-yyyy_HH:mm:ss").format(new Date()) + ".pdf");
                    zout.putNextEntry(entry);
                    zout.write(pdfs.get(i));
                    zout.closeEntry();
                }
                zout.finish();
                zout.flush();
                zout.close();
                System.out.println("Descarga1");
                ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
                InputStream streamPdf = bis;
                downLoadFile = new DefaultStreamedContent(streamPdf, "application/zip", "Factura_Nomina_" + new SimpleDateFormat("dd-MM-yyyy_HH:mm:ss").format(new Date()) + ".zip");
                System.out.println("Descarga2");
            } else {
                System.out.println("No entro al if");
                JsfUtil.addSuccessMessage("No se seleccionaron trabajadores");
            }
        } catch (Exception ex) {
            System.out.println("Ocurrio un error en la descarga del archivo zip");
        }
    }

    public byte[] obtenerImagen() {
        RnGcUsuariosTbl usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcImagenesTbl imagenId = imagenesFacade.obtenerImagenPorRFC(usuarioId.getRfc());
        if (imagenId == null) {
            imagenId = imagenesFacade.obtenerImagenPorRFC("ADMINISTRADOR");
        }
        return imagenId == null ? null : imagenId.getFoto(); // sin logo, el impreso deja el espacio en blanco
    }

    public String importeLetra(BigDecimal importeNeto) {
        NumeroALetra numLetra = new NumeroALetra();
        String importeLetra = String.valueOf(new DecimalFormat("0.00").format(importeNeto.doubleValue()));
        cfdisId.setImporteLetra(numLetra.Convertir(importeLetra, false));
        return numLetra.Convertir(importeLetra, false);
    }

    /**
     * E7: manda el PDF, el XML y el QR del recibo al trabajador con el servicio único de correo
     * ({@code mail/RNGC}); ya no hay cuenta ni contraseña en el código.
     */
    public void enviarCorreo2(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador, RnGcArchivosTbl archivo) {
        if (solicitudTrabajador.getTrabajadorId().getEmail1() != null && !solicitudTrabajador.getTrabajadorId().getEmail1().isEmpty()
                && solicitudTrabajador.getTrabajadorId().getEmail1().contains("@")) {
            enviarReciboNomina(solicitudTrabajador, archivo, usuario);
        }
    }

    /**
     * Envío común de {@link #enviarCorreo2} y {@link #enviarCorreo}: mismo destinatario (correo 1
     * del trabajador), asunto (nombre de la nómina), remitente mostrado (nombre del emisor) y
     * adjuntos de siempre, más la leyenda fija de los CFDI.
     */
    private void enviarReciboNomina(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador, RnGcArchivosTbl archivo, RnGcUsuariosTbl emisor) {
        String correo = solicitudTrabajador.getTrabajadorId().getEmail1();
        String nombreNomina = solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getNombreNomina();
        String nombreEmisor = emisor != null ? emisor.getNombreCompleto() : null;
        String texto = nombreNomina + "\n\n" + ServicioCorreo.leyendaCfdi(nombreEmisor);
        List<ServicioCorreo.Adjunto> adjuntos = new ArrayList<>();
        adjuntos.add(new ServicioCorreo.Adjunto("archivoPdf.pdf", "application/pdf", archivo.getArchivoPdf()));
        adjuntos.add(new ServicioCorreo.Adjunto("xmlTimbrado.xml", "text/xml", archivo.getArchivoXml()));
        adjuntos.add(new ServicioCorreo.Adjunto("qr.png", "image/png", archivo.getArchivoQR()));
        try {
            servicioCorreo.enviarConAdjuntos(Collections.singletonList(correo), nombreEmisor, nombreNomina, texto, adjuntos);
            JsfUtil.addSuccessMessage("Archivos enviados al correo " + correo);
        } catch (MessagingException | RuntimeException ex) {
            Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING, "No se pudo enviar el recibo de nómina", ex);
            // El recibo ya quedó timbrado; solo falló el correo.
            JsfUtil.addWarningMessage("No se pudo enviar el recibo al correo " + correo + ".");
        }
    }

    public String parseDate(Date fecha1, String formato) {
        return new SimpleDateFormat(formato).format(fecha1);
    }

    public String estatusCfdi(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        RnGcNomTrabajadorCfdisTbl trabajadorCFDILocal = new RnGcNomTrabajadorCfdisTbl();
        trabajadorCFDILocal = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);
        String estado = null;
        if (trabajadorCFDILocal != null && trabajadorCFDILocal.getCfdiId() != null
                && trabajadorCFDILocal.getCfdiId().getRespuestaTimbrado().equals("Timbrado de forma correcta")) {
            System.out.println("estatusCfdi: " + trabajadorCFDILocal.getCfdiId());
            estado = trabajadorCFDILocal.getCfdiId().getRespuestaTimbrado();
        } else if (trabajadorCFDILocal != null && trabajadorCFDILocal.getCfdiId() != null
                && trabajadorCFDILocal.getCfdiId().getRespuestaTimbrado().contains("UUID CANCELADO CORRECTAMENTE")) {
            estado = "UUID CANCELADO CORRECTAMENTE";
        } else {
            estado = "No Timbrado";
        }
        return estado;
    }

    public byte[] agregarMarcaAgua(byte[] pdfOriginal, String texto) {
        try {
            PdfReader reader = new PdfReader(new ByteArrayInputStream(pdfOriginal));
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            PdfStamper stamper = new PdfStamper(reader, baos);

            int totalPaginas = reader.getNumberOfPages();

            // Fuente
            BaseFont baseFont = BaseFont.createFont(
                    BaseFont.HELVETICA,
                    BaseFont.WINANSI,
                    BaseFont.EMBEDDED
            );

            for (int i = 1; i <= totalPaginas; i++) {
                PdfContentByte canvas = stamper.getOverContent(i);

                // Transparencia
                PdfGState gs = new PdfGState();
                gs.setFillOpacity(0.3f);
                canvas.setGState(gs);

                canvas.beginText();
                canvas.setFontAndSize(baseFont, 60);
                canvas.setColorFill(BaseColor.RED);

                // Posición centrada y rotada
                canvas.showTextAligned(
                        com.itextpdf.text.Element.ALIGN_CENTER,
                        texto,
                        300, // X
                        400, // Y
                        45 // Rotación
                );

                canvas.endText();
            }

            stamper.close();
            reader.close();

            return baos.toByteArray();

        } catch (Exception e) {
            e.printStackTrace();
            return pdfOriginal;
        }
    }

    public void descargarPDF(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {

        RnGcNomTrabajadorCfdisTbl trabajadorCFDILocal
                = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);

        System.out.println("DescargarPDF1: " + solicitudTrabajador + " | " + trabajadorCFDILocal);

        if (trabajadorCFDILocal == null || trabajadorCFDILocal.getCfdiId() == null) {
            JsfUtil.addErrorMessage("No se encontró el PDF en el sistema");
            return;
        }

        RnGcArchivosTbl archivos
                = archivoFacade.obtenerArchivo(trabajadorCFDILocal.getCfdiId());

        System.out.println("DescargarPDF2: " + archivos);

        if (archivos == null || archivos.getArchivoPdf() == null) {
            JsfUtil.addErrorMessage("No se encontró el PDF en el sistema");
            return;
        }

        InputStream streamPlantilla;

        // 🔥 OBTENER ESTATUS
        String estatus = estatusCfdi(solicitudTrabajador);
        // 🔥 PDF ORIGINAL
        byte[] pdfFinal = archivos.getArchivoPdf();
        String nombre_pdf = "Nomina"
                + solicitudTrabajador.getTrabajadorId().getNombre()
                + "_" + trabajadorCFDILocal.getCfdiId().getUuid()
                + "_" + new SimpleDateFormat("dd-MM-yyyy_HH-mm-ss").format(new Date())
                + ".pdf";
        // 🔥 SI ESTÁ CANCELADO → agregar marca de agua
        if ("UUID CANCELADO CORRECTAMENTE".equals(estatus)) {
            JsfUtil.addWarningMessage("⚠ Este CFDI está CANCELADO");

            pdfFinal = agregarMarcaAgua(pdfFinal, "CANCELADO");
            nombre_pdf = "CANCELADO_Nomina"
                    + solicitudTrabajador.getTrabajadorId().getNombre()
                    + "_" + trabajadorCFDILocal.getCfdiId().getUuid()
                    + "_" + new SimpleDateFormat("dd-MM-yyyy_HH-mm-ss").format(new Date())
                    + ".pdf";
            streamPlantilla
                    = new ByteArrayInputStream(pdfFinal);
        } else {
            streamPlantilla
                    = new ByteArrayInputStream(archivos.getArchivoPdf());
        }

        downLoadFile = new DefaultStreamedContent(
                streamPlantilla,
                "application/pdf", // ✅ corregido
                nombre_pdf
        );
    }

    public void descargarXml(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {

        RnGcNomTrabajadorCfdisTbl trabajadorCFDILocal
                = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);

        System.out.println("DescargarPDF1: " + solicitudTrabajador + " | " + trabajadorCFDILocal);

        if (trabajadorCFDILocal == null || trabajadorCFDILocal.getCfdiId() == null) {
            JsfUtil.addErrorMessage("No se encontró el XML en el sistema");
            return;
        }

        RnGcArchivosTbl archivos
                = archivoFacade.obtenerArchivo(trabajadorCFDILocal.getCfdiId());

        System.out.println("DescargarXml2: " + archivos);

        if (archivos == null || archivos.getArchivoXml() == null) {
            JsfUtil.addErrorMessage("No se encontró el XML en el sistema");
            return;
        }

        InputStream xmlStream = new ByteArrayInputStream(archivos.getArchivoXml());

        downLoadFileXml = new DefaultStreamedContent(
                xmlStream,
                "application/xml",
                "Nomina"
                + solicitudTrabajador.getTrabajadorId().getNombre()
                + "_" + trabajadorCFDILocal.getCfdiId().getUuid()
                + "_" + new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date())
                + ".xml"
        );
    }

    public void enviarCorreo(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        System.out.println("solicitudTrabajadorEnviarCoreo: " + solicitudTrabajador);
        if (solicitudTrabajador != null && solicitudTrabajador.getTrabajadorId().getEmail1() != null
                && solicitudTrabajador.getTrabajadorId().getEmail1().contains("@")) {
            RnGcNomTrabajadorCfdisTbl trabajadorCFDI = new RnGcNomTrabajadorCfdisTbl();
            RnGcArchivosTbl archivos = new RnGcArchivosTbl();
            RnGcUsuariosTbl emisor = new RnGcUsuariosTbl();
            trabajadorCFDI = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);
            archivos = archivoFacade.obtenerArchivo(trabajadorCFDI.getCfdiId());
            emisor = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());

            enviarReciboNomina(solicitudTrabajador, archivos, emisor);
        } else {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("El correo " + solicitudTrabajador.getTrabajadorId().getEmail1() + " no es válido"));
        }
    }

    /** Abre el diálogo de cancelación para el recibo elegido. */
    public void prepararCancelacion(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        solicitudCancelar = solicitudTrabajador;
        motivoCancelacion = null;
        folioSustitucion = null;
    }

    /**
     * Cancela el recibo elegido con cancelacion40 y el motivo del diálogo. Solo
     * con la respuesta del PAC se marca cancelado, se descuenta el timbre (201)
     * y se guarda el acuse; si no, el CFDI queda como estaba.
     */
    public void cancelarTimbre() {
        RnGcNomSolicitudTrabajadorTbl solicitudTrabajador = solicitudCancelar;
        if (solicitudTrabajador == null || cfdisId2.getCertificados_Id() == null
                || cfdisId2.getClaveRegimenFiscal() == null || cfdisId2.getLugarExpedicion() <= 0) {
            JsfUtil.addErrorMessage("Se esperan los siguientes datos: Clave Regimen Fiscal, Certificado, Lugar Expedicion");
            return;
        }
        RnGcNomTrabajadorCfdisTbl trabajadorCFDI = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);
        RnGcCfdisTbl cfdiCancela = trabajadorCFDI == null ? null : trabajadorCFDI.getCfdiId();
        if (cfdiCancela == null || cfdiCancela.getUuid() == null) {
            JsfUtil.addErrorMessage("El recibo no tiene un CFDI timbrado para cancelar.");
            return;
        }
        String error = CancelacionCfdi.validarMotivo(motivoCancelacion, folioSustitucion, cfdiCancela.getUuid());
        if (error != null) {
            JsfUtil.addErrorMessage(error);
            return;
        }
        RnGcUsuariosTbl usuarioId = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<RnGcTimbresTbl> timbresId = timbresFacade.obtenerTimbre("Proveedor", usuarioId);
        if (timbresId == null || timbresId.isEmpty()) {
            JsfUtil.addErrorMessage("Se han terminado los timbres que tenias asignados");
            return;
        }
        RnGcCertificadosTbl certificado = cfdisId2.getCertificados_Id();
        String folio = CancelacionCfdi.folioParaEnviar(motivoCancelacion, folioSustitucion);
        String rfcEmisor = cfdiCancela.getRfcEmisor() != null ? cfdiCancela.getRfcEmisor() : usuarioId.getRfc();
        String rfcReceptor = cfdiCancela.getRfcReceptor() != null ? cfdiCancela.getRfcReceptor()
                : solicitudTrabajador.getTrabajadorId().getRfc();
        double total = cfdiCancela.getImporte() != null ? cfdiCancela.getImporte()
                : solicitudTrabajador.getImporteNeto().doubleValue();
        String respuesta;
        try {
            if (mx.com.rocketnegocios.util.PacSimulado.activo()) {
                Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING,
                        "PAC SIMULADO ({0}): la cancelación no es real", mx.com.rocketnegocios.util.PacSimulado.escenario());
                respuesta = mx.com.rocketnegocios.util.PacSimulado.cancelar(cfdiCancela.getUuid(), motivoCancelacion, folio, rfcEmisor);
            } else {
                Sefactura sf = mx.com.rocketnegocios.util.ConfigPac.clienteCancelacion();
                respuesta = sf.cancelacion40(cfdiCancela.getUuid(), motivoCancelacion, folio,
                        certificado.getLlavePrivada(), certificado.getCertificadoSelloDigital(),
                        certificado.getContraseniaLlavePrivada(), rfcEmisor, rfcReceptor, total);
            }
        } catch (Exception ex) {
            Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING,
                    "Error durante la cancelacion del timbre " + cfdiCancela.getUuid(), ex);
            JsfUtil.addErrorMessage(CancelacionCfdi.mensajeFalla(ex));
            return;
        }
        System.out.println("Respuesta Cancelacion: " + respuesta);
        CancelacionCfdi.Resultado resultado = CancelacionCfdi.interpretar(respuesta);
        if (!resultado.isCancelado()) {
            JsfUtil.addErrorMessage(resultado.getMensaje());
            return;
        }
        cfdiCancela.setRespuestaTimbrado(CancelacionCfdi.RESPUESTA_CANCELADO);
        cfdiCancela.setEstatus("Cancelado");
        cfdiCancela.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdiCancela.setUltimaFechaActualizacion(new Date());
        cfdisFacade.edit(cfdiCancela);
        if (TimbradoUtil.descontarSiTimbro(timbresId.get(0), resultado.isDescontarTimbre())) {
            timbresFacade.edit(timbresId.get(0));
        }
        seleccionados = new ArrayList<>();
        solicitudCancelar = null;
        JsfUtil.addSuccessMessage(resultado.getMensaje());
        // Con 202 la respuesta no trae el acuse: se pide aparte.
        String acuseXml = resultado.getAcuseXml() != null ? resultado.getAcuseXml()
                : CancelacionCfdi.recuperarAcuse(rfcEmisor, cfdiCancela.getUuid());
        DescargaAcuse.guardar(acuseCancelacionFacade, cfdiCancela, motivoCancelacion, folio, resultado.getCodigo(),
                certificado.getNumeroCertificado(), acuseXml, usuarioFirmado.obtenerIdUsuario());
        if (acuseXml == null) {
            JsfUtil.addWarningMessage(CancelacionCfdi.SIN_ACUSE);
        } else {
            mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl acuse = new mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl();
            acuse.setMotivo(motivoCancelacion);
            acuse.setFolioSustitucion(folio);
            acuse.setNumeroCertificado(certificado.getNumeroCertificado());
            acuse.setAcuseXml(acuseXml.getBytes(StandardCharsets.UTF_8));
            enviarAcuseCancelacion(solicitudTrabajador, cfdiCancela, acuse, usuarioId);
            // La página descarga el acuse en cuanto termina la cancelación
            reciboConAcuse = solicitudTrabajador;
            org.primefaces.PrimeFaces.current().ajax().addCallbackParam("acuseListo", true);
        }
    }

    /** Descarga automática del acuse del recibo que se acaba de cancelar. */
    public void descargarAcuseRecienCancelado() {
        if (reciboConAcuse == null) {
            JsfUtil.addErrorMessage("No hay un acuse de cancelación reciente para descargar.");
            return;
        }
        descargarAcuseCancelacion(reciboConAcuse);
        reciboConAcuse = null;
    }

    /**
     * Manda el acuse de cancelación al correo del trabajador, como el recibo timbrado. Si falla,
     * la cancelación ya quedó registrada; solo se avisa.
     */
    private void enviarAcuseCancelacion(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador, RnGcCfdisTbl cfdi,
            mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl acuse, RnGcUsuariosTbl emisor) {
        String uuid = cfdi.getUuid();
        String correo = solicitudTrabajador.getTrabajadorId() == null ? null : solicitudTrabajador.getTrabajadorId().getEmail1();
        if (correo == null || correo.trim().isEmpty()) {
            JsfUtil.addErrorMessage("El trabajador no tiene correo; el acuse de cancelación no se envió.");
            return;
        }
        String nombreNomina = solicitudTrabajador.getSolicitudId().getPeriodoNominaId().getNominaId().getNombreNomina();
        String nombreEmisor = emisor != null ? emisor.getNombreCompleto() : null;
        String texto = CancelacionCfdi.textoCorreoAcuse(nombreNomina, uuid, acuse.getMotivo()) + "\n\n" + ServicioCorreo.leyendaCfdi(nombreEmisor);
        List<ServicioCorreo.Adjunto> adjuntos = new ArrayList<>();
        adjuntos.add(new ServicioCorreo.Adjunto(CancelacionCfdi.nombreArchivoAcuse(uuid), "text/xml", acuse.getAcuseXml()));
        byte[] pdf = DescargaAcuse.pdf(acuse, cfdi, imagenesFacade);
        if (pdf != null) {
            adjuntos.add(new ServicioCorreo.Adjunto(CancelacionCfdi.nombreArchivoAcusePdf(uuid), "application/pdf", pdf));
        }
        try {
            servicioCorreo.enviarConAdjuntos(Collections.singletonList(correo.trim()), nombreEmisor,
                    CancelacionCfdi.asuntoCorreoAcuse(nombreNomina), texto, adjuntos);
            JsfUtil.addSuccessMessage("Acuse de cancelación enviado al correo " + correo.trim());
        } catch (MessagingException | RuntimeException ex) {
            Logger.getLogger(RnGcNomSolicitudTrabajadorTblController.class.getName()).log(Level.WARNING,
                    "No se pudo enviar el acuse de cancelación de " + uuid, ex);
            JsfUtil.addErrorMessage("El recibo se canceló, pero no se pudo enviar el acuse por correo.");
        }
    }

    /** Descarga el PDF del acuse de cancelación del recibo. */
    public void descargarAcuseCancelacion(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        descargarAcuse(solicitudTrabajador, true);
    }

    /** Descarga el XML del acuse, que es el que trae el sello del SAT. */
    public void descargarAcuseXml(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador) {
        descargarAcuse(solicitudTrabajador, false);
    }

    private void descargarAcuse(RnGcNomSolicitudTrabajadorTbl solicitudTrabajador, boolean pdf) {
        downLoadFileAcuse = null;
        RnGcNomTrabajadorCfdisTbl trabajadorCFDI = trabajadorCfdiFacade.obtenerXSoliTrabajdor(solicitudTrabajador);
        RnGcCfdisTbl cfdi = trabajadorCFDI == null ? null : trabajadorCFDI.getCfdiId();
        String rfcEmisor = cfdi != null && cfdi.getRfcEmisor() != null ? cfdi.getRfcEmisor()
                : usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()).getRfc();
        mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl acuse = DescargaAcuse.obtener(acuseCancelacionFacade, cfdi,
                rfcEmisor, usuarioFirmado.obtenerIdUsuario());
        if (acuse != null) {
            downLoadFileAcuse = pdf ? DescargaAcuse.archivoPdf(acuse, cfdi, imagenesFacade) : DescargaAcuse.archivoXml(acuse, cfdi);
        }
    }

    public StreamedContent getDownLoadFileAcuse() {
        return downLoadFileAcuse;
    }

    public RnGcNomSolicitudTrabajadorTbl getSolicitudCancelar() {
        return solicitudCancelar;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public String getFolioSustitucion() {
        return folioSustitucion;
    }

    public void setFolioSustitucion(String folioSustitucion) {
        this.folioSustitucion = folioSustitucion;
    }

}
