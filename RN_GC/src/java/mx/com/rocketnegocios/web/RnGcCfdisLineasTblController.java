package mx.com.rocketnegocios.web;

import mx.com.rocketnegocios.beans.ServicioCorreo;

import com.itextpdf.kernel.colors.DeviceRgb;
import com.sefactura.ResultadoCancelacion;
import com.sefactura.ConsultaCancelacion;
import com.sefactura.SolCancelacion;
import com.sefactura.pac.client.RespuestaTimbrado;
import com.sefactura.pac.client.Sefactura;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import mx.com.rocketnegocios.web.util.JsfUtil;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import mx.com.rocketnegocios.beans.RnGcCfdisLineasTblFacade;
import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.net.URISyntaxException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.inject.Inject;
import javax.inject.Named;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.persistence.NoResultException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import mx.com.rocketnegocios.beans.RnGcArchivosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCatalogosusosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcDocumentosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcFirmasTblFacade;
import mx.com.rocketnegocios.beans.RnGcImagenesTblFacade;
import mx.com.rocketnegocios.beans.RnGcPagosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcPersonasTblFacade;
import mx.com.rocketnegocios.beans.RnGcRegimenfiscalTblFacade;
import mx.com.rocketnegocios.beans.RnGcTimbresTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcArchivosTbl;
import mx.com.rocketnegocios.entities.RnGcCatalogosusosTbl;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcDocumentosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcFirmasTbl;
import mx.com.rocketnegocios.entities.RnGcImagenesTbl;
import mx.com.rocketnegocios.entities.RnGcPagosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcPersonasTbl;
import mx.com.rocketnegocios.entities.RnGcProductserviciosTbl;
import mx.com.rocketnegocios.entities.RnGcRegimenfiscalTbl;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.apache.commons.io.FileUtils;
import org.apache.commons.ssl.PKCS8Key;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.AffineTransform;
import com.itextpdf.kernel.pdf.PdfPage;
//import javafx.scene.text.TextAlignment;
import org.apache.poi.ss.usermodel.Color;



@Named("rnGcCfdisLineasTblController")
@SessionScoped
public class RnGcCfdisLineasTblController implements Serializable {

    @EJB
    private mx.com.rocketnegocios.beans.ServicioCorreo servicioCorreo;
    @EJB
    private RnGcArchivosTblFacade archivosFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcCfdisLineasTblFacade ejbFacade;

    @EJB
    private RnGcCfdisTblFacade cfdisFacade;

    @EJB
    private RnGcPersonasTblFacade personaFacade;
    @Inject
    private FacturarController facturarController;

    @EJB
    private RnGcUsuariosTblFacade usuarioFacade;

    @EJB
    private RnGcTimbresTblFacade timbresFacade;

    @EJB
    private RnGcCertificadosTblFacade certificadosFacade;

    @EJB
    private RnGcFirmasTblFacade firmasFacade;
    
    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    @EJB
    private RnGcImagenesTblFacade imagenesFacade;
    
    @EJB
    private RnGcCatalogosusosTblFacade usosFacade;
    
    @EJB
    private RnGcRegimenfiscalTblFacade regimenFacade;
    
    @EJB
    private RnGcDocumentosRelacionadosTblFacade documentosRelacionadosFacade;

    @EJB
    private RnGcPagosRelacionadosTblFacade pagosRelacionadosFacade;

    private List<RnGcCfdisLineasTbl> items = null;
    private RnGcCfdisLineasTbl selected;
    private final UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private List<RnGcArchivosTbl> itemsDocs = null;
    private StreamedContent downLoadFile;
    private List<RnGcCfdisLineasTbl> itemsLineas = null;
    private RnGcCfdisLineasTbl lineasConceptos;
    private RnGcCfdisTbl cfdiId;
    private List<RnGcCfdisTbl> listaCfdis;
    private RnGcArchivosTbl archivo;
    private List<RnGcCfdisTbl> filteredEmitidos;
    private List<RnGcCfdisTbl> filteredRecibidos;
    private RnGcPersonasTbl persona;
    private List<RnGcCfdisTbl> recibidos;
    private List<RnGcCfdisTbl> emitidos;
    private RnGcUsuariosTbl usuario;
    private List<RnGcTimbresTbl> timbres;
    private RnGcCertificadosTbl certificados;
    private RnGcCfdisTbl cfdiUuid;
    private RnGcCfdisTbl cfdi2;
    private Double saldoPagar = 0.0;
    private int parcialidad = 0;
    private Double monto = 0.0;
    private Double montoTotal = 0.0;
    private Double saldoIinsoluto = 0.0;
    private List<RnGcCfdisTbl> listaCfdisRelacionados;
    private RnGcCfdisTbl cfdiRelacionado;
    private RnGcFirmasTbl firmas;
    private RnGcProductserviciosTbl producServicio2;
    private RnGcProductserviciosTbl producServicio;
    private RnGcDocumentosRelacionadosTbl cfdisRelacionados;
    private List<RnGcDocumentosRelacionadosTbl> listaDocumentosRelacionados;
    private RnGcPagosRelacionadosTbl pagosRelacionados;
    private List<RnGcPagosRelacionadosTbl> listaPagosRelacionados;
    private String motivo = "", uuidRelacionado = "";
    private Date ini, fin;
    private List<RnGcCfdisTbl> listaCfdisSustitucion;
    private RnGcCfdisTbl cfdiSustitucion;
    private StreamedContent downLoadFileC;

    public void setDownLoadFileC(StreamedContent downLoadFileC) {
        this.downLoadFileC = downLoadFileC;
    }

    public StreamedContent getDownLoadFileC() {
        return downLoadFileC;
    }

    public String getUuidRelacionado() {
        return uuidRelacionado;
    }

    public void setUuidRelacionado(String uuidRelacionado) {
        this.uuidRelacionado = uuidRelacionado;
    }

    
    
    public RnGcCfdisTbl getCfdiSustitucion() {
        if(cfdiSustitucion == null)
            cfdiSustitucion = new RnGcCfdisTbl();
        return cfdiSustitucion;
    }

    public void setCfdiSustitucion(RnGcCfdisTbl cfdiSustitucion) {
        this.cfdiSustitucion = cfdiSustitucion;
    }

    public List<RnGcCfdisTbl> getListaCfdisSustitucion() {
        return listaCfdisSustitucion;
    }

    public void setListaCfdisSustitucion(List<RnGcCfdisTbl> listaCfdisSustitucion) {
        this.listaCfdisSustitucion = listaCfdisSustitucion;
    }

    public Date getIni() {
        return ini;
    }

    public void setIni(Date ini) {
        this.ini = ini;
    }

    public Date getFin() {
        return fin;
    }

    public void setFin(Date fin) {
        this.fin = fin;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public Double getSaldoPagar() {
        return saldoPagar;
    }

    public void setSaldoPagar(Double saldoPagar) {
        this.saldoPagar = saldoPagar;
    }

    public List<RnGcPagosRelacionadosTbl> getListaPagosRelacionados() {
        if (listaPagosRelacionados == null) {
            this.listaPagosRelacionados = new ArrayList<>();
        }
        return listaPagosRelacionados;
    }

    public void setListaPagosRelacionados(List<RnGcPagosRelacionadosTbl> listaPagosRelacionados) {
        this.listaPagosRelacionados = listaPagosRelacionados;
    }

    public RnGcPagosRelacionadosTbl getPagosRelacionados() {
        if (pagosRelacionados == null) {
            this.pagosRelacionados = new RnGcPagosRelacionadosTbl();
        }
        return pagosRelacionados;
    }

    public void setPagosRelacionados(RnGcPagosRelacionadosTbl pagosRelacionados) {
        this.pagosRelacionados = pagosRelacionados;
    }

    public RnGcProductserviciosTbl getProducServicio() {
        if (producServicio == null) {
            this.producServicio = new RnGcProductserviciosTbl();
        }
        return producServicio;
    }

    public void setProducServicio(RnGcProductserviciosTbl producServicio) {
        this.producServicio = producServicio;
    }

    public RnGcProductserviciosTbl getProducServicio2() {
        if (producServicio2 == null) {
            this.producServicio2 = new RnGcProductserviciosTbl();
        }
        return producServicio2;
    }

    public void setProducServicio2(RnGcProductserviciosTbl producServicio2) {
        this.producServicio2 = producServicio2;
    }

    public RnGcCfdisTbl getCfdiRelacionado() {
        if (cfdiRelacionado == null) {
            this.cfdiRelacionado = new RnGcCfdisTbl();
        }
        return cfdiRelacionado;
    }

    public void setCfdiRelacionado(RnGcCfdisTbl cfdiRelacionado) {
        this.cfdiRelacionado = cfdiRelacionado;
    }

    public List<RnGcCfdisTbl> getListaCfdis() {
        if (listaCfdis == null) {
            this.listaCfdis = new ArrayList<>();
        }
        return listaCfdis;
    }

    public void setListaCfdis(List<RnGcCfdisTbl> listaCfdis) {
        this.listaCfdis = listaCfdis;
    }

    public List<RnGcCfdisTbl> getListaCfdisRelacionados() {
        if (listaCfdisRelacionados == null) {
            this.listaCfdisRelacionados = new ArrayList<>();
        }
        return listaCfdisRelacionados;
    }

    public void setListaCfdisRelacionados(List<RnGcCfdisTbl> listaCfdisRelacionados) {
        this.listaCfdisRelacionados = listaCfdisRelacionados;
    }

    public RnGcFirmasTbl getFirmas() {
        return firmas;
    }

    public void setFirmas(RnGcFirmasTbl firmas) {
        this.firmas = firmas;
    }

    public int getParcialidad() {
        return parcialidad;
    }

    public void setParcialidad(int parcialidad) {
        this.parcialidad = parcialidad;
    }

    public RnGcCfdisLineasTblController() {
    }

    public RnGcCfdisLineasTbl getSelected() {
        if (selected == null) {
            selected = new RnGcCfdisLineasTbl();
        }
        return selected;
    }

    public Double getMonto() {
        return monto;
    }

    public void setMonto(Double monto) {
        this.monto = monto;
    }

    public Double getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(Double montoTotal) {
        this.montoTotal = montoTotal;
    }

    public Double getSaldoIinsoluto() {
        return saldoIinsoluto;
    }

    public void setSaldoIinsoluto(Double saldoIinsoluto) {
        this.saldoIinsoluto = saldoIinsoluto;
    }

    public RnGcCfdisTbl getCfdiUuid() {
        if (cfdiUuid == null) {
            this.cfdiUuid = new RnGcCfdisTbl();
        }
        return cfdiUuid;
    }

    public void setCfdiUuid(RnGcCfdisTbl cfdiUuid) {
        this.cfdiUuid = cfdiUuid;
    }

    public RnGcCfdisTbl getCfdi2() {
        if (cfdi2 == null) {
            this.cfdi2 = new RnGcCfdisTbl();
        }
        return cfdi2;
    }

    public void setCfdi2(RnGcCfdisTbl cfdi2) {
        this.cfdi2 = cfdi2;
    }

    public RnGcArchivosTbl getArchivo() {
        if (archivo == null) {
            this.archivo = new RnGcArchivosTbl();
        }
        return archivo;
    }

    public RnGcUsuariosTbl getUsuario() {
        if (usuario == null) {
            this.usuario = new RnGcUsuariosTbl();
        }
        return usuario;
    }

    public RnGcCertificadosTbl getCertificados() {
        if (certificados == null) {
            this.certificados = new RnGcCertificadosTbl();
        }
        return certificados;
    }

    public void setCertificados(RnGcCertificadosTbl certificados) {
        this.certificados = certificados;
    }

    public void setUsuario(RnGcUsuariosTbl usuario) {
        this.usuario = usuario;
    }

    public void setArchivo(RnGcArchivosTbl archivo) {
        this.archivo = archivo;
    }

    public RnGcPersonasTbl getPersona() {
        if (persona == null) {
            this.persona = new RnGcPersonasTbl();
        }
        return persona;
    }

    public void setPersona(RnGcPersonasTbl persona) {
        this.persona = persona;
    }

    public RnGcCfdisLineasTbl getLineasConceptos() {
        if (lineasConceptos == null) {
            this.lineasConceptos = new RnGcCfdisLineasTbl();
        }
        return lineasConceptos;
    }

    public List<RnGcCfdisTbl> getFilteredEmitidos() {
        return filteredEmitidos;
    }

    public void setFilteredEmitidos(List<RnGcCfdisTbl> filteredEmitidos) {
        this.filteredEmitidos = filteredEmitidos;
    }

    public List<RnGcCfdisTbl> getFilteredRecibidos() {
        return filteredRecibidos;
    }

    public List<RnGcCfdisTbl> getEmitidos() {
        if (recibidos == null) {
            this.recibidos = new ArrayList<>();
        }
        return emitidos;
    }

    public void setEmitidos(List<RnGcCfdisTbl> emitidos) {
        this.emitidos = emitidos;
    }

    public List<RnGcCfdisTbl> getRecibidos() {
        if (emitidos == null) {
            this.emitidos = new ArrayList<>();
        }
        return recibidos;
    }

    public void setRecibidos(List<RnGcCfdisTbl> recibidos) {
        this.recibidos = recibidos;
    }

    public void setFilteredRecibidos(List<RnGcCfdisTbl> filteredRecibidos) {
        this.filteredRecibidos = filteredRecibidos;
    }

    public void setLineasConceptos(RnGcCfdisLineasTbl lineasConceptos) {
        this.lineasConceptos = lineasConceptos;
    }

    public RnGcCfdisTbl getCfdiId() {
        if (cfdiId == null) {
            this.cfdiId = new RnGcCfdisTbl();
        }
        return cfdiId;
    }

    public void setCfdiId(RnGcCfdisTbl cfdiId) {
        this.cfdiId = cfdiId;
    }

    public void setSelected(RnGcCfdisLineasTbl selected) {
        this.selected = selected;
    }

    public RnGcDocumentosRelacionadosTbl getCfdisRelacionados() {
        if (cfdisRelacionados == null) {
            this.cfdisRelacionados = new RnGcDocumentosRelacionadosTbl();
        }
        return cfdisRelacionados;
    }

    public void setCfdisRelacionados(RnGcDocumentosRelacionadosTbl cfdisRelacionados) {
        this.cfdisRelacionados = cfdisRelacionados;
    }

    protected void setEmbeddableKeys() {
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
    }

    protected void embeddable() {
        archivo = new RnGcArchivosTbl();
        archivo.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setFechaCreacion(new Date());
        archivo.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setUltimaFechaActualizacion(new Date());
    }

    protected void initializeEmbeddableKey() {
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
    }

    private RnGcCfdisLineasTblFacade getFacade() {
        return ejbFacade;
    }

    public RnGcCfdisLineasTbl prepareCreate() {
        System.out.println("PrepareCreate");
        selected = new RnGcCfdisLineasTbl();
        initializeEmbeddableKey();
        return selected;
    }

    public void prepareCfdi2() {
        cfdi2 = new RnGcCfdisTbl();
    }

    public void actualizarDatos() throws ParseException {
        if (cfdiId.getSerie() == null || !cfdiId.getSerie().isEmpty()) {
            cfdiId.setFolio(null);
        }
        cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdiId.setUltimaFechaActualizacion(new Date());
        cfdiId = cfdisFacade.refreshFromDB(cfdiId);
        System.out.println("fechaExpedicion: " + cfdiId.getFechaExpedicion());
        listaCfdisRelacionados = new ArrayList<>();
        cfdisRelacionados = new RnGcDocumentosRelacionadosTbl();
        JsfUtil.addSuccessMessage("Datos Actualizados");
    }

    public void create() {
        System.out.println("Probando");
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCfdisLineasTblCreated"));
        if (!JsfUtil.isValidationFailed()) {
            items = null;    // Invalidate list of items to trigger re-query.
        }
    }

    public void update() {
        System.out.println("update()");
        persistLinea(PersistAction.UPDATE);
    }

    public void destroy() {
        System.out.println("destroy()");
        persistLinea(PersistAction.DELETE);
        if (!JsfUtil.isValidationFailed()) {
            selected = null; // Remove selection
            items = null;    // Invalidate list of items to trigger re-query.
        }
        System.out.println("Item Eliminado");
    }

    private void persistLinea(PersistAction persistAction) {
        if (selected != null) {
            setEmbeddableKeys();
            try {
                if (persistAction != persistAction.DELETE) {
                    JsfUtil.addSuccessMessage("Concepto actualizado");
                    System.out.println("cfdiId: " + cfdiId);
                    selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                    selected.setUltimaFechaActualizacion(new Date());
                    getFacade().edit(selected);
                } else {
                    itemsLineas.remove(selected);
                    getFacade().remove(selected);
                    JsfUtil.addSuccessMessage("Concepto eliminado");
                }
            } catch (EJBException ex) {
                JsfUtil.addErrorMessage("Error durante el proceso");
            }
        } else {
            System.out.println("selected vacio");
        }
    }

    public List<RnGcCfdisLineasTbl> getItems() {
        items = getFacade().findAll();
        return items;
    }

    public void facturar(RnGcCfdisTbl cfdis) throws Exception {
        try {
            itemsLineas = getFacade().obtenerCfdisLineas(cfdis);
            embeddable();
            usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            timbres = timbresFacade.obtenerTimbre(cfdiId.getProveedorTimbres(), usuario);
            if (timbres != null && !timbres.isEmpty()) {
                if (timbres.get(0).getTimbresRestantes() > 0) {
                    timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                    timbres.get(0).setUltimaFechaActualizacion(new Date());
                    timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                    timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                    timbres.get(0).setTimbresTotal(timbres.get(0).getTimbresRestantes());
                    if (crearXML()) {
                        timbresFacade.edit(timbres.get(0));
                        cfdiId = cfdisFacade.refreshFromDB(cfdiId);
                        archivo.setCfdiId(cfdiId);
                        archivosFacade.edit(archivo);
                        persona = personaFacade.obtenerporRfcCreadoPor(cfdiId.getRfcReceptor(), usuarioFirmado.obtenerIdUsuario());
                        if (crearFirmas()) {
                            firmas.setCfdiId(cfdiId);
                            firmasFacade.edit(firmas);
                        }
                        enviarCorreo(persona, archivo, cfdiId);
                        JsfUtil.addSuccessMessage(cfdiId.getRespuestaTimbrado());
                        System.out.println("getFacade().edit(selected)");
                    } else {
                        cfdiId = cfdisFacade.refreshFromDB(cfdiId);
                        JsfUtil.addSuccessMessage(cfdiId.getRespuestaTimbrado());
                    }
                } else {
                    JsfUtil.addErrorMessage("El número de timbres asignados se ha terminado");
                }
            } else {
                JsfUtil.addErrorMessage("Los timbres que tenia asignados se han terminado");
            }
        } catch (NullPointerException ex) {
            JsfUtil.addErrorMessage("No se escogio alguna factura");
        }
        actualizarDatos();
        System.out.println("cfdiId: " + cfdiId.getUuid() + " | " + cfdiId.getRespuestaTimbrado() + " | " + cfdiId + " | " + emitidos);
    }

    private void persist(PersistAction persistAction, String successMessage) {
        System.out.println("persist | " + persistAction);
        try {
            if (persistAction != PersistAction.DELETE) {
                embeddable();
                System.out.println("cfdiId1: " + cfdiId.getFechaExpedicion() + " | " + cfdiId.getRfcReceptor()
                        + " | " + cfdiId.getNombreReceptor());
                cfdiId.setImporte(calcularTotal());
                cfdisFacade.edit(cfdiId);
                if (crearXML()) {
                    cfdisFacade.edit(cfdiId);
                    archivo.setCfdiId(cfdiId);
                    archivosFacade.edit(archivo);
                    System.out.println("cfdiId2: " + cfdiId.getFechaExpedicion() + " | " + cfdiId.getRfcReceptor()
                            + " | " + cfdiId.getNombreReceptor());
                    System.out.println("archivo: " + archivo.getArchivoPdf() + " | " + archivo.getArchivoXml()
                            + " | " + archivo.getArchivoQR() + " | " + archivo.getCfdiId());
                    System.out.println("getFacade().edit(selected)");
                    JsfUtil.addSuccessMessage(cfdiId.getRespuestaTimbrado());
                    cfdiId = null;
                    archivo = null;
                    selected = null;
                    itemsLineas.clear();
                } else {
                    cfdisFacade.edit(cfdiId);
                    System.out.println("cfdiId3: " + cfdiId.getFechaExpedicion() + " | " + cfdiId.getRfcReceptor()
                            + " | " + cfdiId.getNombreReceptor());
                    JsfUtil.addSuccessMessage(cfdiId.getRespuestaTimbrado());
                    cfdiId = null;
                    selected = null;
                    itemsLineas.clear();
                }
            } else {
                getFacade().remove(selected);
                System.out.println("getFacade().remove(selected)");
            }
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

    public RnGcCfdisLineasTbl getRnGcCfdisLineasTbl(java.lang.Integer id) {
        return getFacade().find(id);
    }

    public List<RnGcCfdisLineasTbl> getItemsAvailableSelectMany() {
        return getFacade().findAll();
    }

    public List<RnGcCfdisLineasTbl> getItemsAvailableSelectOne() {
        return getFacade().findAll();
    }

    @FacesConverter(forClass = RnGcCfdisLineasTbl.class)
    public static class RnGcCfdisLineasTblControllerConverter implements Converter {

        @Override
        public Object getAsObject(FacesContext facesContext, UIComponent component, String value) {
            if (value == null || value.length() == 0) {
                return null;
            }
            RnGcCfdisLineasTblController controller = (RnGcCfdisLineasTblController) facesContext.getApplication().getELResolver().
                    getValue(facesContext.getELContext(), null, "rnGcCfdisLineasTblController");
            return controller.getRnGcCfdisLineasTbl(getKey(value));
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
            if (object instanceof RnGcCfdisLineasTbl) {
                RnGcCfdisLineasTbl o = (RnGcCfdisLineasTbl) object;
                return getStringKey(o.getId());
            } else {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, "object {0} is of type {1}; expected type: {2}", new Object[]{object, object.getClass().getName(), RnGcCfdisLineasTbl.class.getName()});
                return null;
            }
        }
    }

    public void prepareLineas(RnGcCfdisTbl cfdiId) {
        System.out.println("Cfdi: " + cfdiId.getUsoCfdi() + " | " + cfdiId.getMoneda() + " | " + cfdiId.getImporte() + " | " + cfdiId);
        if (cfdiId != null) {
            itemsLineas = getFacade().obtenerCfdisLineas(cfdiId);
            firmas = firmasFacade.obtenerFirmasPorCfdi(cfdiId);
            //obtenerDocumentosRelacionados(cfdiId);
            //sobtenerPagosRelacionados(cfdiId);
        }
    }

    public void preparedocs(RnGcCfdisTbl cfdiId) {
        if (cfdiId != null) {
            itemsDocs = getFacade().obtenerDocs(cfdiId);
            for (int i = 0; i < itemsDocs.size(); i++) {
                byte[] pdf = itemsDocs.get(i).getArchivoPdf();
                InputStream streamPdf = new ByteArrayInputStream(pdf);
                System.out.println("namepdf: " + streamPdf);
                downLoadFile = new DefaultStreamedContent(streamPdf, "Document/pdf", streamPdf.toString().concat(".pdf"));
                System.out.println("Archivo Descargado");
            }
        }
    }

    public List<RnGcCfdisLineasTbl> getItemsLineas() {
        return itemsLineas;
    }

    public void setItemsLineas(List<RnGcCfdisLineasTbl> itemsLineas) {
        this.itemsLineas = itemsLineas;
    }

    public List<RnGcArchivosTbl> getItemsDocs() {
        return itemsDocs;
    }

    public void setItemsDocs(List<RnGcArchivosTbl> itemsDocs) {
        this.itemsDocs = itemsDocs;
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    public String calcularImporte(Double cantidad, Double valorUnit) {
        System.out.println("Datos: " + cantidad + " | " + valorUnit);
        Double importe = 0.0;
        if (cantidad > 0.0 && valorUnit > 0.0) {
            importe = cantidad * valorUnit;
        }
        selected.setBase(importe);
        selected.setImporte(importe);
        System.out.println("calcularImporte: " + importe);
        return new DecimalFormat("0.00").format(importe);
    }

    public String calcularImporteImpuesto(String porcent, Double cantidad, Double valorUnit) {
        Double importeImpuesto = 0.0;
        Double importe = 0.0;
        if (!porcent.isEmpty()) {
            if (Double.parseDouble(porcent) > 1.0) {
                importe = Double.parseDouble(calcularImporte(cantidad, valorUnit));
                importeImpuesto = importe * (Double.parseDouble(porcent) / 100);
            } else {
                importe = Double.parseDouble(calcularImporte(cantidad, valorUnit));
                importeImpuesto = importe * Double.parseDouble(porcent);
            }
        }
        return new DecimalFormat("0.00").format(importeImpuesto);
    }

    public String calcularSubtotal() {
        Double subTotal = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                System.out.println("itemsLineas: " + itemsLineas.get(i).getImporte() + " | " + itemsLineas.size());
                subTotal += itemsLineas.get(i).getImporte();
            }
        }
        return new DecimalFormat("0.00").format(subTotal);
    }

    public Double calcularTotal() {
        Double total = 0.0;
        total = Double.parseDouble(calcularSubtotal()) + Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()) + Double.parseDouble(trasladadoIEPS()) - Double.parseDouble(retenidosISR()) - Double.parseDouble(retenidosIva()) - Double.parseDouble(retenidosIEPS()) - Double.parseDouble(calcularDescuento());
        cfdiId.setImporte(total);
        cfdiId.setSaldoInsoluto(total);
        cfdiId.setSaldoPagado(total);
        cfdiId.setSaldoPagar(0.0);
        return total;
    }

    public String trasladadoIva() {
        Double trasladosIva = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("002") && itemsLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladosIva += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("002") && itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladosIva += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("002") && itemsLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladosIva += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("002") && itemsLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladosIva += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIva);
    }

    public String trasladadoISR() {
        Double trasladosIsr = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("001") && itemsLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladosIsr += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("001") && itemsLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladosIsr += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("001") && itemsLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladosIsr += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("001") && itemsLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladosIsr += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIsr);
    }

    public String trasladadoIEPS() {
        Double trasladadosIEPS = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("003") && itemsLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladadosIEPS += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("003") && itemsLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladadosIEPS += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("003") && itemsLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladadosIEPS += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("003") && itemsLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladadosIEPS += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladadosIEPS);
    }

    public String retenidosIva() {
        Double retenidosIva = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("002") && itemsLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIva += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("002") && itemsLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIva += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("002") && itemsLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIva += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("002") && itemsLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIva += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIva);
    }

    public String retenidosISR() {
        Double retenidosIsr = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("001") && itemsLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIsr += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("001") && itemsLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIsr += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("001") && itemsLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIsr += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("001") && itemsLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIsr += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIsr);
    }

    public String retenidosIEPS() {
        Double retenidosIEPS = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getImpuesto().equals("003") && itemsLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIEPS += itemsLineas.get(i).getImporteimpuesto();
                }
                if (itemsLineas.get(i).getImpuesto2() != null && itemsLineas.get(i).getImpuesto2().equals("003") && itemsLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIEPS += itemsLineas.get(i).getImporteImpuesto2();
                }
                if (itemsLineas.get(i).getImpuesto3().equals("003") && itemsLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIEPS += itemsLineas.get(i).getImporteImpuesto3();
                }
                if (itemsLineas.get(i).getImpuesto4().equals("003") && itemsLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIEPS += itemsLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIEPS);
    }

    /**
     * Arma, sella y timbra el CFDI en versión 4.0 con los constructores de FacturarController (el 3.3
     * dejó de ser válido el 01/04/2023), por el PAC o por el simulado si está activo. En CFDI 4.0 el
     * receptor lleva su régimen fiscal y su código postal, que se toman de su registro en Clientes.
     */
    public boolean crearXML() throws Exception {
        RnGcPersonasTbl receptor = personaFacade.obtenerporRfcCreadoPor(cfdiId.getRfcReceptor(), usuarioFirmado.obtenerIdUsuario());
        if (receptor == null) {
            cfdiId.setRespuestaTimbrado(receptorNoRegistrado(cfdiId.getRfcReceptor()));
            return false;
        }
        FacturarController.DatosCfdi datos = new FacturarController.DatosCfdi();
        datos.cfdi = cfdiId;
        datos.lineas = itemsLineas;
        datos.receptor = receptor;
        datos.archivo = archivo;
        return facturarController.timbrarDesdeOtraPantalla(datos);
    }

    /** Aviso cuando el RFC del receptor no está en Clientes: sin él no se tiene su régimen ni su CP. */
    static String receptorNoRegistrado(String rfc) {
        return "El receptor " + rfc + " no está registrado en Clientes; para CFDI 4.0 se necesitan su régimen fiscal y su código postal";
    }

    public String calcularDescuento() {
        Double descuento = 0.0;
        if (itemsLineas != null) {
            for (int i = 0; i < itemsLineas.size(); i++) {
                if (itemsLineas.get(i).getDescuento() != null) {
                    descuento += itemsLineas.get(i).getDescuento();
                }
            }
        }
        return new DecimalFormat("0.00").format(descuento);
    }

    public void descargaXml(RnGcCfdisTbl cfdisId) {
        System.out.println("cfdisId: " + cfdisId);
        if (cfdisId != null) {
            try {
                archivo = new RnGcArchivosTbl();
                archivo = archivosFacade.obtenerArchivo(cfdisId);
                byte[] xml = archivo.getArchivoXml();
                InputStream streamXml = new ByteArrayInputStream(xml);
                downLoadFile = new DefaultStreamedContent(streamXml, "document/xml", cfdisId.getUuid().concat(".xml"));
                JsfUtil.addErrorMessage("Archivo XML descargado");
                System.out.println("Archivo: " + downLoadFile.getName());
                archivo = new RnGcArchivosTbl();
            } catch (NullPointerException ex) {
                JsfUtil.addErrorMessage("Error al intentar descargar archivo XML. No se encontro archivo.");
                System.out.println("Error al descargar XML: " + ex);
                archivo = new RnGcArchivosTbl();
            }
        }
    }

    public void descargaPdf(RnGcCfdisTbl cfdisId) {
        System.out.println("cfdisId: " + cfdisId);
        if (cfdisId != null) {
            try {
                archivo = archivosFacade.obtenerArchivo(cfdisId);
                byte[] pdf = archivo.getArchivoPdf();
                InputStream streamPdf = new ByteArrayInputStream(pdf);
                downLoadFile = new DefaultStreamedContent(streamPdf, "document/pdf", cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() +".pdf");
                JsfUtil.addErrorMessage("Archivo PDF descargado");
                System.out.println("Archivo: " + downLoadFile.getName());
                archivo = new RnGcArchivosTbl();
            } catch (NullPointerException ex) {
                JsfUtil.addErrorMessage("Error al intentar descargar archivo PDF. No se encontro archivo.");
                System.out.println("Error al descargar PDF: " + ex);
                archivo = new RnGcArchivosTbl();
            }
        }
    }
    
    
     public byte[] obtenerImagen() {
        RnGcUsuariosTbl usuarioId = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcImagenesTbl imagenId = imagenesFacade.obtenerImagenPorRFC(usuarioId.getRfc());
        if (imagenId == null) {
            imagenId = imagenesFacade.obtenerImagenPorRFC("ADMINISTRADOR");
        }
        System.out.println("Imagen: " + imagenId.getNombreImagen() + imagenId.getRfc());
        return imagenId.getFoto();
    }
    
    public void descargaCancelado(RnGcCfdisTbl cfdisId) {
    try {
            System.out.println("ENTRO ACUSE CANCELACION");
            FileOutputStream fos = new FileOutputStream(new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/images/responsivo.png")));
            fos.write(obtenerImagen());
            fos.close();
            String imagenLogo = FacesContext.getCurrentInstance()
                    .getExternalContext()
                    .getRealPath("/resources/images/responsivo.png");//*/
            String imagenqr = FacesContext.getCurrentInstance()
                    .getExternalContext()
                    .getRealPath("/resources/images/qr.png");
            //Crea el Map para setear los valores de la factura
            Map<String, Object> parametros = new HashMap<String, Object>();
            parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
            parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
            parametros.put("RFC_Receptor", cfdisId.getRfcReceptor());
            parametros.put("Nombre_Receptor", cfdisId.getNombreReceptor());
            parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
            parametros.put("Folio_Fiscal", cfdisId.getFolio());
            parametros.put("NoSerie_CSD", cfdisId.getSerie());
            parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
            parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            parametros.put("FechaCancelacion", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getUltimaFechaActualizacion()));
            parametros.put("QR", imagenqr);
            parametros.put("Logo", imagenLogo);
            parametros.put("Uuid", cfdisId.getUuid());

            if (cfdisId.getTipoComprobante() != null) {
                switch (cfdisId.getTipoComprobante()) {
                    case "I":
                        parametros.put("EfectoComprobante", "I - Ingreso");
                        break;
                    case "E":
                        parametros.put("EfectoComprobante", "E - Egreso");
                        break;
                    case "T":
                        parametros.put("EfectoComprobante", "T - Traslado");
                        break;
                    case "P":
                        parametros.put("EfectoComprobante", "P - Pago");
                        break;
                }
            }
            List<RnGcCatalogosusosTbl> listaUsos = usosFacade.findAll();
            if (cfdisId.getUsoCfdi() != null) {
                for(RnGcCatalogosusosTbl us : listaUsos){
                    if(cfdisId.getUsoCfdi().equals(us.getCUsoCFDI()))
                        parametros.put("Uso_CFDI", us.getCUsoCFDI() + " - " + us.getDescripcion());
                }
            }
            List<RnGcRegimenfiscalTbl> listaRegimen = regimenFacade.findAll();
            if (cfdisId.getClaveRegimenFiscal() != null) {
                for(RnGcRegimenfiscalTbl reg : listaRegimen){
                    if(cfdisId.getClaveRegimenFiscal().equals(String.valueOf(reg.getClaveRegimenFiscal())))
                        parametros.put("RegimenFiscal", reg.getClaveRegimenFiscal() + " - " + reg.getDescripcion());
                }
            }
            parametros.put("Moneda", cfdisId.getMoneda());
            if (cfdisId.getMoneda() != null) {
                if (cfdisId.getMoneda().equals("MXN") || cfdisId.getMoneda().equals("XXX")) {
                    parametros.put("tipoCambio", 1);
                } else {
                    parametros.put("tipoCambio", cfdisId.getTipoCambio());
                }
            }
            
            if (cfdisId.getFormaPago() != null) {
                switch (cfdisId.getFormaPago()) {

                    case "01":
                        parametros.put("FormaPago", "01 - Efectivo");
                        break;
                    case "02":
                        parametros.put("FormaPago", "02 - Cheque Nominativo");
                        break;
                    case "03":
                        parametros.put("FormaPago", "03 - Transferencia electrónica de fondos");
                        break;
                    case "04":
                        parametros.put("FormaPago", "04 - Tarjeta de crédito");
                        break;
                    case "05":
                        parametros.put("FormaPago", "05 - Monedero electrónico");
                        break;
                    case "06":
                        parametros.put("FormaPago", "06 - Dinero electrónico");
                        break;
                    case "08":
                        parametros.put("FormaPago", "08 - Vales de despensa");
                        break;
                    case "12":
                        parametros.put("FormaPago", "12 - Dación en pago");
                        break;
                    case "13":
                        parametros.put("FormaPago", "13 - Pago por subrogación");
                        break;
                    case "14":
                        parametros.put("FormaPago", "14 - Pago por consignación");
                        break;
                    case "15":
                        parametros.put("FormaPago", "15 - Condonación");
                        break;
                    case "17":
                        parametros.put("FormaPago", "17 - Compensación");
                        break;
                    case "23":
                        parametros.put("FormaPago", "23 - Novación");
                        break;
                    case "24":
                        parametros.put("FormaPago", "24 - Confución");
                        break;
                    case "25":
                        parametros.put("FormaPago", "25 - Remisión de deuda");
                        break;
                    case "26":
                        parametros.put("FormaPago", "26 - Prescripción");
                        break;
                    case "27":
                        parametros.put("FormaPago", "27 - A satisfacción del acreedor");
                        break;
                    case "28":
                        parametros.put("FormaPago", "28 - Trajeta de débito");
                        break;
                    case "29":
                        parametros.put("FormaPago", "29 - Tarjeta de servicios");
                        break;
                    case "30":
                        parametros.put("FormaPago", "30 - Aplicación de anticipos");
                        break;
                    case "31":
                        parametros.put("FormaPago", "31 - Intermediario de pagos");
                        break;
                    case "99":
                        parametros.put("FormaPago", "99 - Por definir");
                        break;
                    default:
                        parametros.put("FormaPago", " ");
                        break;
                }
            }

            if (cfdisId.getMetodoPago() != null) {
                if (cfdisId.getMetodoPago().equals("PUE")) {
                    parametros.put("MetodoPago", "PUE - Pago en una sola exhibición");
                }
                if (cfdisId.getMetodoPago().equals("PPD")) {
                    parametros.put("MetodoPago", "PPD - Pago en parcialidades o diferido");
                }
            }
            if (cfdisId.getTexto()!= null && !cfdisId.getTexto().isEmpty()) {
                parametros.put("texto", cfdisId.getTexto());
            }
            parametros.put("importeLetra", cfdisId.getImporteLetra());
            System.out.println("llego hasta aqui");
            // Antes de crear el archivo PDF
            System.out.println("Antes de crear el archivo PDF");

            File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/AcuseCancelacion.jasper"));
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());

            // Después de crear el archivo PDF
            System.out.println("Después de crear el archivo PDF");

            byte[] pdf = JasperExportManager.exportReportToPdf(jasperPrint);
            InputStream streamPdf = new ByteArrayInputStream(pdf);

            // Antes de establecer la DefaultStreamedContent
            System.out.println("Antes de establecer la DefaultStreamedContent");

            downLoadFileC = new DefaultStreamedContent(streamPdf, "document/pdf", "AcuseCancelacion-" +cfdisId.getSerie() + "-" + cfdisId.getFolio() + ".pdf");

            // Después de establecer la DefaultStreamedContent
            System.out.println("Después de establecer la DefaultStreamedContent");
    }  catch (Exception ex) {
    System.out.println("Ocurrió un error al descargar el Acuse de Cancelación");
    ex.printStackTrace(); // Agrega esta línea para imprimir la traza de la excepción
    JsfUtil.addErrorMessage("Ocurrió un error al descargar el Acuse de Cancelación");
}

}

    public String importeLetra() {
        NumeroALetra numLetra = new NumeroALetra();
        String importeLetra = String.valueOf(new DecimalFormat("0.00").format(calcularTotal()));
        cfdiId.setImporteLetra(numLetra.Convertir(importeLetra, false));
        return numLetra.Convertir(importeLetra, false);
    }

    /**
     * Manda el PDF y el XML timbrados al receptor con el servicio único de correo
     * ({@code mail/RNGC}, respeta {@code rn.gc.correo.redirigir}). Antes usaba una cuenta fija en el
     * código y adjuntaba el XML de un archivo fijo de la carpeta web.
     */
    public void enviarCorreo(RnGcPersonasTbl persona, RnGcArchivosTbl archivoId, RnGcCfdisTbl cfdiId) {
        if (persona == null || persona.getEmail() == null || !persona.getEmail().contains("@")) {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("El correo " + (persona != null ? persona.getEmail() : null) + " no es válido"));
            return;
        }
        List<String> correos = new ArrayList<>();
        correos.add(persona.getEmail());
        if (persona.getEmail2() != null && persona.getEmail2().contains("@") && !"-".equals(persona.getEmail2())) {
            correos.add(persona.getEmail2());
        }
        List<ServicioCorreo.Adjunto> adjuntos = new ArrayList<>();
        adjuntos.add(new ServicioCorreo.Adjunto("archivoPdf.pdf", "application/pdf", archivoId.getArchivoPdf()));
        adjuntos.add(new ServicioCorreo.Adjunto("xmlTimbrado.xml", "text/xml", archivoId.getArchivoXml()));
        try {
            servicioCorreo.enviarConAdjuntos(correos, cfdiId.getNombreEmisor(), cfdiId.getNombreEmisor(),
                    "Factura timbrada correctamente.\n\n" + ServicioCorreo.leyendaCfdi(cfdiId.getNombreEmisor()), adjuntos);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Archivos enviados al correo " + persona.getEmail()));
        } catch (javax.mail.MessagingException | RuntimeException ex) {
            java.util.logging.Logger.getLogger(RnGcCfdisLineasTblController.class.getName()).log(java.util.logging.Level.WARNING, "No se pudo enviar el correo de la factura", ex);
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Error al enviar correo"));
        }
    }

    public List<RnGcCfdisTbl> obtenerEmitidos() {
        try {
            usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            if (usuarioFirmado.esAdministrador()) {
                emitidos = cfdisFacade.findAll();
            } else {
                emitidos = cfdisFacade.obtenerEmitidosPorRfcs(obtenerRfcsAlcance());
            }
        } catch (NoResultException ex) {
            ex.printStackTrace();
        }
        return emitidos;
    }

    public List<RnGcCfdisTbl> obtenerRecibidos() {
        try {
            usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            if (usuarioFirmado.esAdministrador()) {
                recibidos = cfdisFacade.findAll();
            } else {
                recibidos = cfdisFacade.obtenerRecibidosPorRfcs(obtenerRfcsAlcance());
            }
        } catch (NoResultException ex) {
            ex.printStackTrace();
        }
        return recibidos;
    }

    private List<String> obtenerRfcsAlcance() {
        List<String> rfcs = new ArrayList<>();
        for (Integer id : usuarioFirmado.obtenerIdsAlcance()) {
            RnGcUsuariosTbl u = usuarioFacade.obtenerUsuarioPorId(id);
            if (u != null && u.getRfc() != null) {
                rfcs.add(u.getRfc());
            }
        }
        return rfcs;
    }


    public void cancelarFactura(RnGcCfdisTbl cfdi) throws Exception {
        Sefactura sf = mx.com.rocketnegocios.util.ConfigPac.cliente(); // antes: http://www.jonima.com.mx:3014 (ver ConfigPac)
        SolCancelacion cancelacion = new SolCancelacion();
        System.out.println("UUID: " + cfdi.getUuid());
        System.out.println("Certificado: " + Base64.getEncoder().encodeToString(cfdi.getCertificados_Id().getCertificadoSelloDigital()));
        String respuestaCancelar = sf.cancela(cfdi.getUuid(), Base64.getEncoder().encodeToString(cfdi.getCertificados_Id().getLlavePrivada()),
                Base64.getEncoder().encodeToString(cfdi.getCertificados_Id().getCertificadoSelloDigital()),
                Base64.getEncoder().encodeToString(cfdi.getCertificados_Id().getContraseniaLlavePrivada().getBytes()));
    }

    public void buscarCfdi() {
        if (cfdiUuid != null) {
            cfdi2 = cfdiUuid;
        }
        cfdiUuid = null;
    }

    public Double calcularsaldoInsoluto(Double saldoPagado, Double saldoAnterior) {
        monto = cfdiId.getMontoPago();
        Double cantidadPagada = 0.0;
        if (saldoPagado > 0.0) {
            System.out.println(saldoAnterior + " | " + saldoPagado);
            montoTotal += saldoPagado;
            if (montoTotal <= monto) {
                saldoIinsoluto = saldoAnterior - saldoPagado;
                if (cfdi2.getSaldoPagar() != null) {
                    cantidadPagada = cfdi2.getSaldoPagar() + saldoPagar;
                }
                cfdi2.setNumeroParcialidad(parcialidad);
                cfdi2.setSaldoPagar(cantidadPagada);
                cfdi2.setCantidadPagada(saldoPagar);
            }
        }
        System.out.println("Insoluto: " + cfdi2.getSaldoInsoluto());
        return saldoIinsoluto;
    }

    public void eliminarRelacionados() {
        System.out.println("listaCfdisRelacionados: " + listaCfdisRelacionados.size() + " | " + cfdiRelacionado);
        listaCfdisRelacionados.remove(cfdiRelacionado);
        cfdiRelacionado = new RnGcCfdisTbl();
        System.out.println("listaCfdisRelacionados2: " + listaCfdisRelacionados.size() + " | " + cfdiRelacionado);
    }

    public void eliminarDocsRelacionados() {
        System.out.println("listaCfdis: " + listaCfdis.size() + " | " + cfdiUuid);
        listaCfdis.remove(cfdiUuid);
        cfdiUuid = new RnGcCfdisTbl();
        System.out.println("listaCfdis2: " + listaCfdis.size() + " | " + cfdiUuid);
    }

    public void agregarRelacionados() {
        System.out.println("agregarRelacionados");
        if (cfdiRelacionado != null) {
            listaCfdisRelacionados.add(cfdiRelacionado);
            cfdiRelacionado = new RnGcCfdisTbl();
        } else {
            JsfUtil.addErrorMessage("No se pudo agregar el CFDI");
        }
    }

    public boolean crearFirmas() {
        boolean valor = false;
        if (firmas.getCargo1() != null && firmas.getNombre1() != null) {
            firmas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setFechaCreacion(new Date());
            firmas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setUltimaFechaActualizacion(new Date());
            valor = true;
        }
        if (firmas.getCargo2() != null && firmas.getNombre2() != null) {
            firmas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setFechaCreacion(new Date());
            firmas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setUltimaFechaActualizacion(new Date());
            valor = true;
        }
        if (firmas.getCargo3() != null && firmas.getNombre3() != null) {
            firmas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setFechaCreacion(new Date());
            firmas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setUltimaFechaActualizacion(new Date());
            valor = true;
        }
        if (firmas.getCargo4() != null && firmas.getNombre4() != null) {
            firmas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setFechaCreacion(new Date());
            firmas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setUltimaFechaActualizacion(new Date());
            valor = true;
        }
        if (firmas.getCargo5() != null && firmas.getNombre5() != null) {
            firmas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setFechaCreacion(new Date());
            firmas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            firmas.setUltimaFechaActualizacion(new Date());
            valor = true;
        }
        System.out.println("Valor: " + valor);
        return valor;
    }

    public void buscarProdServ() {
        if (producServicio2 != null) {
            producServicio = producServicio2;
            selected.setClaveProdServ(producServicio.getClaveProductServ());
            selected.setNoIdentificacion(producServicio.getClaveProductServ());
            selected.setClaveUnidad(producServicio.getClaveUnidad());
            selected.setUnidad(producServicio.getUnidad());
            selected.setDescripcion(producServicio.getDescripcion());
            selected.setValorUnit(producServicio.getValorunitario());
            selected.setTipoImpuesto(producServicio.getTipoImpuesto());
            selected.setImpuesto(producServicio.getImpuesto());
            selected.setTipoFactor(producServicio.getTipofactor());
            selected.setTipoTasa(producServicio.getTipoTasa());
            if (producServicio.getTipoImpuesto2() != null) {
                selected.setTipoImpuesto2(producServicio.getTipoImpuesto2());
                selected.setImpuesto2(producServicio.getImpuesto2());
                selected.setTipoFactor2(producServicio.getTipoFactor2());
                selected.setTipoTasa2(producServicio.getTipoTasa2());
            }
            if (producServicio.getTipoImpuesto3() != null) {
                selected.setTipoImpuesto3(producServicio.getTipoImpuesto3());
                selected.setImpuesto3(producServicio.getImpuesto3());
                selected.setTipoFactor3(producServicio.getTipoFactor3());
                selected.setTipoTasa3(producServicio.getTipoTasa3());
            }
            if (producServicio.getTipoImpuesto4() != null) {
                selected.setTipoImpuesto4(producServicio.getTipoImpuesto4());
                selected.setImpuesto4(producServicio.getImpuesto4());
                selected.setTipoFactor4(producServicio.getTipoFactor4());
                selected.setTipoTasa4(producServicio.getTipoTasa4());
            }
        }
        producServicio2 = new RnGcProductserviciosTbl();
    }

    public List<RnGcCfdisLineasTbl> agregarLinea() {
        System.out.println("CfdiId: " + cfdiId);
        selected.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        selected.setFechaCreacion(new Date());
        selected.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        selected.setUltimaFechaActualizacion(new Date());
        selected.setCfdisId(cfdiId);
        itemsLineas.add(selected);
        getFacade().edit(selected);
        selected = new RnGcCfdisLineasTbl();
        return itemsLineas;
    }

    public List<RnGcCfdisTbl> obtenerDocumentosRelacionados(RnGcCfdisTbl cfdiId) {
        listaDocumentosRelacionados = documentosRelacionadosFacade.obtenerDocumentos(cfdiId);
        listaCfdisRelacionados = new ArrayList<>();
        if (listaDocumentosRelacionados.size() > 0) {
            for (int i = 0; i < listaDocumentosRelacionados.size(); i++) {
                RnGcCfdisTbl cfdi1 = cfdisFacade.obtenerPorUuid(listaDocumentosRelacionados.get(i).getIdDocumento());
                listaCfdisRelacionados.add(cfdi1);
            }
        }
        return listaCfdisRelacionados;
    }

    public List<RnGcCfdisTbl> obtenerPagosRelacionados(RnGcCfdisTbl cfdiId) {
        listaPagosRelacionados = pagosRelacionadosFacade.obtenerPagosRelacionado(cfdiId);
        listaCfdis = new ArrayList<>();
        if (listaPagosRelacionados.size() > 0) {
            for (int i = 0; i < listaPagosRelacionados.size(); i++) {
                RnGcCfdisTbl cfdi1 = cfdisFacade.obtenerPorUuid(listaPagosRelacionados.get(i).getIdDocumento());
                listaCfdis.add(cfdi1);
            }
        }
        return listaCfdis;
    }

    public void agregarFactura() {
        System.out.println("agregarFactura");
        if (cfdi2 != null) {
            System.out.println("calculo: " + montoTotal + " | " + monto);
            if (montoTotal <= monto) {
                System.out.println("calculo2: " + montoTotal + " | " + monto);
                System.out.println(cfdi2.getSaldoPagar() + " | " + cfdi2.getSaldoPagado() + " | " + cfdi2.getSaldoInsoluto() + " | " + cfdi2.getCantidadPagada());
                cfdi2.setSaldoInsoluto(cfdi2.getSaldoPagado() - cfdi2.getCantidadPagada());
                listaCfdis.add(cfdi2);
            } else {
                montoTotal -= saldoPagar;
                System.out.println("montoTotal: " + montoTotal);
                JsfUtil.addErrorMessage("No se agrego la factura se ha excedido el monto de pago");
            }
        } else {
            JsfUtil.addErrorMessage("No se agrego la factura");
        }
        saldoPagar = 0.0;
        parcialidad = 0;
        saldoIinsoluto = 0.0;
        cfdi2 = new RnGcCfdisTbl();
        System.out.println("Fin agregarFactura");
    }
    
    public void actualizarEstatus() throws IOException, Exception{
        File cert = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/certificado.cer"));
        FileUtils.writeByteArrayToFile(cert, certificados.getCertificadoSelloDigital());

        File key = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/llavePrivada.key"));
        FileUtils.writeByteArrayToFile(key, certificados.getLlavePrivada());
        //Sefactura sf = new Sefactura("http://www.jonima.com.mx:3014", "VICA840114RZ4", "VICA840114RZ4"); //Desarrollo
        Sefactura sf = mx.com.rocketnegocios.util.ConfigPac.cliente(); // antes: https://www.sefactura.com.mx //Produccion (ver ConfigPac)
        
        ResultadoCancelacion resCancel = sf.consultaCancelacion(cfdiId.getRfcEmisor(), cfdiId.getRfcReceptor(), cfdiId.getUuid(), cfdiId.getImporte(), motivo, "AFC060520V16", "AFC060520V16");
        String respuesta = resCancel.getEstado();
        //String respuesta = sf.cancelaAcuse(cfdiId.getUuid(), key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada());
        System.out.println("respuesta -: codigo estatus: " + resCancel.getCodigoEstatus() + " | estatus: " + resCancel.getEstado() + " | estatusCancel: " + resCancel.getEstatusCancelacion());
        if(respuesta.contains("Cancelado")){
            System.out.println("CFDI " + cfdiId.getUuid() + " actualizado");
            cfdiId.setRespuestaTimbrado("UUID con resultado: 801 - En proceso - UUID CANCELADO CORRECTAMENTE en el UUID: " + cfdiId.getUuid());
            cfdiId.setEstatus("Cancelado");
            cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            cfdiId.setUltimaFechaActualizacion(new Date());
            cfdisFacade.edit(cfdiId);
            JsfUtil.addSuccessMessage("Estatus: " + cfdiId.getUuid() + " se encuentra cancelado");
        }else{
            JsfUtil.addSuccessMessage("Estatus: " + respuesta);
        }
    }

    public void cancelarComplemento() {
        try {
            System.out.println("DatosFactura: " + cfdiId);
            if (cfdiId != null) {
                System.out.println("tipoComprobante: " + cfdiId.getTipoComprobante());
                if (cfdiId.getTipoComprobante().equals("P")) {
                    usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
                    List<RnGcTimbresTbl> timbres = new ArrayList<>();
                    timbres = timbresFacade.obtenerTimbre("Proveedor", usuario);
                    if (timbres != null && !timbres.isEmpty()) {
                        System.out.println("Timbres: " + timbres.get(0).getTimbresRestantes());

                        File cert = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/certificado.cer"));
                        FileUtils.writeByteArrayToFile(cert, certificados.getCertificadoSelloDigital());

                        File key = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/llavePrivada.key"));
                        FileUtils.writeByteArrayToFile(key, certificados.getLlavePrivada());

                        //Sefactura sf = new Sefactura("http://www.jonima.com.mx:3014", "VICA840114RZ4", "VICA840114RZ4"); //Desarrollo
                        Sefactura sf = mx.com.rocketnegocios.util.ConfigPac.cliente(); // antes: https://www.sefactura.com.mx //Produccion (ver ConfigPac)
                        
                        System.out.println("dato 1 :" + cfdiId.getUuid());
                        System.out.println("dato 2: " + motivo );
                        String respuesta;
                        ////respuesta = "UUID CANCELADO CORRECTAMENTE"; ////////emmanuel
                        if(motivo.equals(01)){
                            System.out.println("|"+cfdiId.getUuid()+"|"+ motivo+"|" + uuidRelacionado +"|");
                            // Se espera la siguiente estructura en el atributo uuids: |UUID|Motivo|FolioSustitucion|
                        respuesta = sf.cancelacion40(cfdiId.getUuid(), motivo, uuidRelacionado, key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada(),cfdiId.getRfcEmisor(),cfdiId.getRfcReceptor(),cfdiId.getImporte());
                        }else{
                            System.out.println("|"+cfdiId.getUuid()+"|"+motivo+"|"+"|");
                            // Se espera la siguiente estructura en el atributo uuids: |UUID|Motivo||
                            //respuesta = sf.cancela("|"+cfdiId.getUuid()+"|"+motivo+"|"+"|", key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada());
                        respuesta = sf.cancelacion40(cfdiId.getUuid(), motivo, "", key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada(),cfdiId.getRfcEmisor(),cfdiId.getRfcReceptor(),cfdiId.getImporte());
                        }
                        System.out.println("respuesta: " + respuesta);
                        if (respuesta.contains("UUID CANCELADO CORRECTAMENTE")) {
                            cfdiId.setRespuestaTimbrado(respuesta);
                            cfdiId.setEstatus("Cancelado");
                            cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            cfdiId.setUltimaFechaActualizacion(new Date());
                            cfdisFacade.edit(cfdiId);
                            
                            
                            descargaCancelado2(cfdiId);

                            listaPagosRelacionados = pagosRelacionadosFacade.obtenerPagosRelacionado(cfdiId);
                            if (listaPagosRelacionados != null && !listaPagosRelacionados.isEmpty()) {
                                for (RnGcPagosRelacionadosTbl pagoRelacionado : listaPagosRelacionados) {
                                    RnGcCfdisTbl cfdi = new RnGcCfdisTbl();
                                    cfdi = cfdisFacade.obtenerPorUuid(pagoRelacionado.getIdDocumento());
                                    cfdi.setSaldoPagado(cfdi.getSaldoPagado() - (pagoRelacionado.getImporteSaldoAnterior() - pagoRelacionado.getImporteInsoluto()));
                                    cfdi.setSaldoInsoluto(cfdi.getSaldoInsoluto() + (pagoRelacionado.getImporteSaldoAnterior() - pagoRelacionado.getImporteInsoluto()));
                                    cfdi.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                                    cfdi.setUltimaFechaActualizacion(new Date());
                                    cfdi = cfdisFacade.refreshFromDB(cfdi);
                                }
                            } else {
                                System.out.println("Else de lista pago relacionado 1");
                                cfdiId = new RnGcCfdisTbl();
                                certificados = new RnGcCertificadosTbl();
                            }
                            timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                            timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            timbresFacade.edit(timbres.get(0));
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " fue cancelado correctamente");
                            JsfUtil.addSuccessMessage("El CFDI con el UUID " + cfdiId.getUuid() + " fue cancelado correctamente");
                            
                            cfdiId = new RnGcCfdisTbl();
                            certificados = new RnGcCertificadosTbl();
                        } else if (respuesta.contains("En proceso")) {
                            cfdiId.setRespuestaTimbrado(respuesta);
                            cfdiId.setEstatus("En proceso");
                            cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            cfdiId.setUltimaFechaActualizacion(new Date());
                            cfdisFacade.edit(cfdiId);

                            listaPagosRelacionados = pagosRelacionadosFacade.obtenerPagosRelacionado(cfdiId);
                            if (listaPagosRelacionados != null && !listaPagosRelacionados.isEmpty()) {
                                for (RnGcPagosRelacionadosTbl pagoRelacionado : listaPagosRelacionados) {
                                    RnGcCfdisTbl cfdi = new RnGcCfdisTbl();
                                    cfdi = cfdisFacade.obtenerPorUuid(pagoRelacionado.getIdDocumento());
                                    cfdi.setSaldoPagado(cfdi.getSaldoPagado() - (pagoRelacionado.getImporteSaldoAnterior() - pagoRelacionado.getImporteInsoluto()));
                                    cfdi.setSaldoInsoluto(cfdi.getSaldoInsoluto() + (pagoRelacionado.getImporteSaldoAnterior() - pagoRelacionado.getImporteInsoluto()));
                                    cfdi.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                                    cfdi.setUltimaFechaActualizacion(new Date());
                                    cfdi = cfdisFacade.refreshFromDB(cfdi);
                                }
                            } else {
                                System.out.println("Else de lista pago relacionado - en proceso -");
                                cfdiId = new RnGcCfdisTbl();
                                certificados = new RnGcCertificadosTbl();
                            }
                            timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                            timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            timbresFacade.edit(timbres.get(0));
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " esta en proceso de cancelación");
                            JsfUtil.addSuccessMessage("El CFDI con el UUID " + cfdiId.getUuid() + " esta en proceso de cancelación");
                            cfdiId = new RnGcCfdisTbl();
                            certificados = new RnGcCertificadosTbl();
                        }else{
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " no se pudo cancelar");
                            JsfUtil.addErrorMessage("El CFDI con el UUID " + cfdiId.getUuid() + " no se pudo cancelar");
                            cfdiId = new RnGcCfdisTbl();
                            certificados = new RnGcCertificadosTbl();
                        }
                    } else {
                        System.out.println("No tienes timbres restantes");
                        JsfUtil.addErrorMessage("No tienes timbres restantes para realizar la operación");
                        cfdiId = new RnGcCfdisTbl();
                        certificados = new RnGcCertificadosTbl();
                    }
                } else {
                    usuario = usuarioFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
                    List<RnGcTimbresTbl> timbres = new ArrayList<>();
                    timbres = timbresFacade.obtenerTimbre("Proveedor", usuario);
                    if (timbres != null && !timbres.isEmpty()) {
                        File cert = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/certificado.cer"));
                        FileUtils.writeByteArrayToFile(cert, certificados.getCertificadoSelloDigital());
                        
                        File key = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/llavePrivada.key"));
                        FileUtils.writeByteArrayToFile(key, certificados.getLlavePrivada());
                        
                        //Sefactura sf = new Sefactura("http://www.jonima.com.mx:3014", "VICA840114RZ4", "VICA840114RZ4"); //Desarrollo
                        Sefactura sf = mx.com.rocketnegocios.util.ConfigPac.cliente(); // antes: https://www.sefactura.com.mx //Produccion (ver ConfigPac)

                        System.out.println("dato 1: " + cfdiId.getUuid());
                        System.out.println("dato 2: " + motivo );
                        String respuesta;
 //                       respuesta ="UUID CANCELADO CORRECTAMENTE";
                        if(motivo.equals("01")){
                            System.out.println("--------- Cancelacion40 ---------");
                            System.out.println("--------- con sustitucion ---------");
                            System.out.println("|"+cfdiId.getUuid()+"|"+ motivo+"|" + uuidRelacionado +"|");
                            // Se espera la siguiente estructura en el atributo uuids: |UUID|Motivo|FolioSustitucion|
                        respuesta = sf.cancelacion40(cfdiId.getUuid(), motivo, uuidRelacionado, key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada(),cfdiId.getRfcEmisor(),cfdiId.getRfcReceptor(),cfdiId.getImporte());
                        }else{
                            System.out.println("--------- Cancelacion40 ---------");
                            System.out.println("|"+cfdiId.getUuid()+"|"+motivo+"|"+"|");
                            //Se espera la siguiente estructura en el atributo uuids: |UUID|Motivo||
                            //respuesta = sf.cancela("|"+cfdiId.getUuid()+"|"+motivo+"|"+"|", key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada());
                        respuesta = sf.cancelacion40(cfdiId.getUuid(), motivo, "", key.getPath(), cert.getPath(), certificados.getContraseniaLlavePrivada(),cfdiId.getRfcEmisor(),cfdiId.getRfcReceptor(),cfdiId.getImporte());
                        }
                        System.out.println("respuesta: " + respuesta);
                        if(respuesta.contains("UUID CANCELADO CORRECTAMENTE")){
                            cfdiId.setRespuestaTimbrado(respuesta);
                            cfdiId.setEstatus("Cancelado");
                            cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            cfdiId.setUltimaFechaActualizacion(new Date());
                            cfdisFacade.edit(cfdiId);

                            timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                            timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            timbresFacade.edit(timbres.get(0));
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " fue cancelado correctamente");
                            JsfUtil.addSuccessMessage("El CFDI con el UUID " + cfdiId.getUuid() + " fue cancelado correctamente");
                        }else if(respuesta.contains("En proceso")){
                            cfdiId.setRespuestaTimbrado(respuesta);
                            cfdiId.setEstatus("En proceso");
                            cfdiId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            cfdiId.setUltimaFechaActualizacion(new Date());
                            cfdisFacade.edit(cfdiId);

                            timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                            timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            timbresFacade.edit(timbres.get(0));
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " esta en proceso de cancelación");
                            JsfUtil.addSuccessMessage("El CFDI con el UUID " + cfdiId.getUuid() + " esta en proceso de cancelación");
                        }else{
                            System.out.println("El CFDI con el UUID " + cfdiId.getUuid() + " no se pudo cancelar");
                            JsfUtil.addErrorMessage("El CFDI con el UUID " + cfdiId.getUuid() + " no se pudo cancelar");
                        }
                        cfdiSustitucion = new RnGcCfdisTbl();
                        cfdiId = new RnGcCfdisTbl();
                        certificados = new RnGcCertificadosTbl();
                    } else {
                        System.out.println("No tienes timbres restantes");
                        JsfUtil.addErrorMessage("No tienes timbres restantes para realizar la operación");
                        cfdiId = new RnGcCfdisTbl();
                        certificados = new RnGcCertificadosTbl();
                    }
                }
            } else {
                System.out.println("No se selecciono CFDI");
                JsfUtil.addErrorMessage("No se selecciono CFDI");
            }
        } catch (Exception ex) {
            System.out.println("Error durante la cancelacion del timbre: " + ex.getLocalizedMessage());
            JsfUtil.addErrorMessage("Error durante la cancelacion del timbre");
            cfdiId = new RnGcCfdisTbl();
            certificados = new RnGcCertificadosTbl();
        }
    }

    public String parseDate(Date fecha1, String formato) {
        String fecha = "";
        fecha = new SimpleDateFormat(formato).format(fecha1);
        return fecha;
    }

    public boolean estadoCFDI(RnGcCfdisTbl cfdi) {
        boolean valor = true;
        if (cfdi != null && cfdi.getRespuestaTimbrado() != null
                && !cfdi.getRespuestaTimbrado().contains("UUID con resultado: 801 - En proceso - UUID CANCELADO CORRECTAMENTE en el UUID: ")
                && !cfdi.getRespuestaTimbrado().contains("3004 - 202 - UUID previamente cancelado en el UUID: ")) {
            valor = false;
        }
        return valor;
    }

    public RnGcPersonasTbl buscarPersona(RnGcCfdisTbl cfdi) {
        System.out.println("cfdi: " + cfdi);
        if (cfdi != null) {
            RnGcPersonasTbl persona = new RnGcPersonasTbl();
            persona = personaFacade.obtenerporRfcCreadoPor(cfdi.getRfcReceptor(), usuarioFirmado.obtenerIdUsuario());
        } else {
            JsfUtil.addErrorMessage("No se ha escogido un CFDI");
        }
        System.out.println("buscarPersona: " + persona);
        return persona;
    }
    
    public void buscarFacturasRFCFecha(){
        cfdiSustitucion = new RnGcCfdisTbl();
        listaCfdisSustitucion = new ArrayList();
        List<RnGcCfdisTbl> lista = cfdisFacade.obtenerXRFCReceptorFecha(cfdiId.getRfcReceptor(), ini, fin);
        if(lista != null && !lista.isEmpty()){
            listaCfdisSustitucion = lista;
        }else
            JsfUtil.addErrorMessage("No se encontraron facturas");
    }
    
    public void limpiarListaSustitucion(){
        listaCfdisSustitucion = new ArrayList();
        uuidRelacionado = cfdiSustitucion.getUuid();
    }



public void descargaCancelado2(RnGcCfdisTbl cfdisId) {
    if (cfdisId != null) {
        try {
            archivo = archivosFacade.obtenerArchivo(cfdisId);
            byte[] pdfBytes = archivo.getArchivoPdf();

            try (ByteArrayOutputStream modifiedPdfStream = new ByteArrayOutputStream()) {
                // Crear un nuevo documento PDF con iText
                PdfWriter writer = new PdfWriter(modifiedPdfStream);
                PdfDocument pdfDocument = new PdfDocument(new PdfReader(new ByteArrayInputStream(pdfBytes)), writer);

                // Obtener la primera página del documento existente
                PdfPage firstPage = pdfDocument.getFirstPage();

                // Configurar la apariencia de la marca de agua
                float fontSize = 90;
                float transparency = 0.8f;
                String watermarkText = "CANCELADO";

                // Configurar fuente y color
                PdfFont font = PdfFontFactory.createFont();
                DeviceRgb redColor = new DeviceRgb(255, 0, 0);  // RGB para rojo

                // Crear un lienzo para agregar la marca de agua en la misma página
                PdfCanvas canvas = new PdfCanvas(firstPage.newContentStreamAfter(), firstPage.getResources(), pdfDocument);
                canvas.setFontAndSize(font, fontSize);

                // Ajustar la transformación de la matriz para poner el texto en diagonal
                float x = 100;
                float y = 400;
                float angle = (float) (Math.PI / 4); // Ángulo en radianes (45 grados)

                // Agregar marca de agua con color rojo en diagonal
                canvas.saveState();
                canvas.setExtGState(new PdfExtGState().setFillOpacity(transparency));
                canvas.setFillColor(redColor);

                // Ajustar la transformación de la matriz para poner el texto en diagonal
                canvas.concatMatrix(Math.cos(angle), Math.sin(angle), -Math.sin(angle), Math.cos(angle), x, y);

                canvas.beginText().setFontAndSize(font, fontSize);
                canvas.showText(watermarkText);
                canvas.endText();

                canvas.restoreState();

                // Cerrar el documento iText
                pdfDocument.close();

                // Crear un nuevo InputStream desde el array de bytes modificado
                InputStream streamPdf = new ByteArrayInputStream(modifiedPdfStream.toByteArray());

                // Crear el archivo descargable
                downLoadFileC = new DefaultStreamedContent(streamPdf, "application/pdf", "archivo_con_marca_de_agua.pdf");

               // JsfUtil.addSuccessMessage("Archivo PDF descargado con marca de agua");
                archivo = new RnGcArchivosTbl();
            } catch (IOException ex) {
                handleException(ex, "Error al agregar marca de agua.");
            }
        } catch (NullPointerException ex) {
            handleException(ex, "No se encontró archivo.");
        } catch (Exception ex) {
            handleException(ex, "Error inesperado al intentar descargar archivo PDF: " + ex.getMessage());
        }
    }
}




// Método para manejar excepciones y agregar mensajes de error
private void handleException(Exception ex, String errorMessage) {
    JsfUtil.addErrorMessage("Error al intentar descargar archivo PDF. " + errorMessage);
    Logger.getLogger(getClass().getName()).log(Level.SEVERE, "Error al descargar PDF", ex);
    archivo = new RnGcArchivosTbl();
}
}