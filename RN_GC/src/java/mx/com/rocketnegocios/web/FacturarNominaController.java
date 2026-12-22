package mx.com.rocketnegocios.web;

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
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.DecimalFormat;
import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.ejb.EJBException;
import javax.enterprise.context.SessionScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import mx.com.rocketnegocios.beans.RnGcCfdisLineasTblFacade;
import mx.com.rocketnegocios.beans.RnGcCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcDireccionesUsuariosTblFacade;
import mx.com.rocketnegocios.beans.RnGcPersonasTblFacade;
import mx.com.rocketnegocios.beans.RnGcTipospersonasTblFacade;
import mx.com.rocketnegocios.beans.RnGcUsuariosTblFacade;
import mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcDireccionesUsuariosTbl;
import mx.com.rocketnegocios.entities.RnGcPersonasTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.ImagenesImpreso;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.web.util.JsfUtil;
import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.Document;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.event.ActionEvent;
import javax.mail.MessagingException;
import mx.com.rocketnegocios.beans.ServicioCorreo;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import mx.com.rocketnegocios.beans.RnGcArchivosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade;
import mx.com.rocketnegocios.entities.RnGcArchivosTbl;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import org.apache.commons.ssl.PKCS8Key;
import org.w3c.dom.NodeList;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerException;
import mx.com.rocketnegocios.beans.RnGcDocumentosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcFirmasTblFacade;
import mx.com.rocketnegocios.beans.RnGcFolioserieTblFacade;
import mx.com.rocketnegocios.beans.RnGcImagenesTblFacade;
import mx.com.rocketnegocios.beans.RnGcImpuestosCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcImpuestosLocalesTblFacade;
import mx.com.rocketnegocios.beans.RnGcPagosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcProductserviciosTblFacade;
import mx.com.rocketnegocios.beans.RnGcTimbresTblFacade;
import mx.com.rocketnegocios.beans.RnGcTrabajadoresTblFacade;
import mx.com.rocketnegocios.entities.RnGcDocumentosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcFirmasTbl;
import mx.com.rocketnegocios.entities.RnGcFolioserieTbl;
import mx.com.rocketnegocios.entities.RnGcImagenesTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosLocalesTbl;
import mx.com.rocketnegocios.entities.RnGcPagosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcProductserviciosTbl;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.primefaces.event.CellEditEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;

@SessionScoped
@Named("facturarNominaContoller")
public class FacturarNominaController implements Serializable {

    private static final String ORIGINAL
            = "ÁáÉéÍíÓóÚúÑñÜü";
    private static final String REPLACEMENT
            = "AaEeIiOoUuNnUu";

    public FacturarNominaController() {
        /*this.listaUsuarios = null;
        if (cfdisId == null) {
            cfdisId = new RnGcCfdisTbl();
        }

        if (lineas == null) {
            lineas = new RnGcCfdisLineasTbl();
        }

        if (personas == null) {
            personas = new RnGcPersonasTbl();
        }*/
    }

    /** Esta pantalla no carga el receptor; sin su RFC, régimen y CP no se puede armar el CFDI 4.0. */
    static final String SIN_RECEPTOR = "El CFDI no tiene receptor (RFC); no se puede timbrar";

    @Inject
    private FacturarController facturarController;
    @EJB
    private RnGcCfdisTblFacade cfdisFacade;
    /** E7: correo de la nómina con la cuenta global ({@code mail/RNGC}). */
    @EJB
    private ServicioCorreo servicioCorreo;
    /** CTR-12: en el timbrado manual solo se avisa; timbrar o no es decisión de quien factura. */
    @EJB
    private mx.com.rocketnegocios.beans.ListaNegraService listaNegraService;
    /** CTR-12: coincidencias vigentes del emisor o del receptor que se muestran en la confirmación. */
    private List<CoincidenciaListaNegra> alertaListaNegra = new ArrayList<>();

    @EJB
    private RnGcCfdisLineasTblFacade lineasCfdisFacade;

    @EJB
    private RnGcUsuariosTblFacade usuariosFacade;

    @EJB
    private RnGcTipospersonasTblFacade tiposPersonasFacade;

    @EJB
    private RnGcPersonasTblFacade personasFacade;

    @EJB
    private RnGcDireccionesUsuariosTblFacade dirUsuarioFacade;

    @EJB
    private RnGcArchivosTblFacade archivosFacade;

    @EJB
    private RnGcCertificadosTblFacade certificadosTbl;

    @EJB
    private RnGcFolioserieTblFacade folioSerieFacade;

    @EJB
    private RnGcProductserviciosTblFacade producServicioFacade;

    @EJB
    private RnGcTimbresTblFacade timbresFacade;

    @EJB
    private RnGcFirmasTblFacade firmasFacade;

    @EJB
    private RnGcImpuestosLocalesTblFacade impLocalesFacade;

    @EJB
    private RnGcImpuestosCfdisTblFacade impCfdisFacade;

    @EJB
    private RnGcDocumentosRelacionadosTblFacade docsRelacionadosFacade;

    @EJB
    private RnGcPagosRelacionadosTblFacade pagorelacionadoFacade;

    @EJB
    private RnGcImagenesTblFacade imagenesFacade;

    @EJB
    private RnGcTrabajadoresTblFacade trabajadoresFacade;

    private List<RnGcCfdisLineasTbl> cfdisLineas = new ArrayList<>();
    private RnGcCfdisTbl cfdisId;
    private RnGcCfdisLineasTbl lineas;
    private RnGcCfdisLineasTbl selectedLinea;
    private RnGcCfdisTbl complementoPago;
    private RnGcCfdisTbl complementoPago2;
    private RnGcPersonasTbl personas;
    private RnGcPersonasTbl personas2;
    private RnGcPersonasTbl personas3;
    private final UsuarioFirmado usuarioFirmado = new UsuarioFirmado();
    private RnGcUsuariosTbl usuario = new RnGcUsuariosTbl();
    private List<RnGcUsuariosTbl> listaUsuarios;
    private List<RnGcDireccionesUsuariosTbl> listaDirUsuario;
    private List<RnGcCfdisLineasTbl> itemsFactura = null;
    private RnGcArchivosTbl archivo = new RnGcArchivosTbl();
    private RnGcCertificadosTbl certificado;
    private List<RnGcFolioserieTbl> itemsFolio;
    private RnGcFolioserieTbl folio;
    private RnGcProductserviciosTbl producServicio;
    private RnGcProductserviciosTbl producServicio2;
    private List<RnGcProductserviciosTbl> listaProductosServicios;
    private List<RnGcPersonasTbl> listaPersonas;
    private List<RnGcTimbresTbl> timbres;
    private List<RnGcTimbresTbl> listaTimbres;
    private RnGcCfdisLineasTbl lineasSelected;
    private List<RnGcCfdisTbl> listaCfdis = null;
    private List<RnGcCfdisTbl> listaCfdisSeleccion = null;
    private RnGcCfdisTbl cfdiUuid = null;
    private List<RnGcCfdisTbl> listaCfdisRelacionados;
    private List<RnGcCfdisTbl> listaComplemntosPago;
    private RnGcCfdisTbl cfdiRelacionado;
    private RnGcCfdisTbl cfdi2;
    private Double saldoPagar = 0.0;
    private Double monto = 0.0;
    private Double montoTotal = 0.0;
    private int parcialidad = 0;
    private Double saldoIinsoluto = 0.0;
    private RnGcFirmasTbl firmas;
    private List<RnGcImpuestosLocalesTbl> listaImpLocales;
    private RnGcImpuestosLocalesTbl impLocales;
    private RnGcImpuestosLocalesTbl impLocales2;
    private RnGcImpuestosCfdisTbl impuestosCfdis;
    private List<RnGcImpuestosCfdisTbl> listaImpuestosCfdis = null;
    private List<RnGcImpuestosCfdisTbl> listaImpuestosCfdisXLinea;
    private RnGcDocumentosRelacionadosTbl docsRelacionados;
    private RnGcPagosRelacionadosTbl pagoRelacionado;
    private List<RnGcPagosRelacionadosTbl> listaPagosRelacionado;
    private RnGcTrabajadoresTbl trabajador = new RnGcTrabajadoresTbl();
    private RnGcTrabajadoresTbl trabajador2 = new RnGcTrabajadoresTbl();
    private RnGcTrabajadoresTbl trabajador3 = new RnGcTrabajadoresTbl();
    private List<RnGcTrabajadoresTbl> listaTrabajadores;
    private List<RnGcTrabajadoresTbl> listaTrabajadoresAux;
    private StreamedContent downLoadFile;

    public Double getSaldoIinsoluto() {
        return saldoIinsoluto;
    }

    public void setSaldoIinsoluto(Double saldoIinsoluto) {
        this.saldoIinsoluto = saldoIinsoluto;
    }

    public RnGcCfdisTbl getComplementoPago() {
        return complementoPago;
    }

    public void setComplementoPago(RnGcCfdisTbl complementoPago) {
        this.complementoPago = complementoPago;
    }

    public RnGcCfdisTbl getComplementoPago2() {
        if (complementoPago2 == null) {
            this.complementoPago2 = new RnGcCfdisTbl();
        }
        return complementoPago2;
    }

    public void setComplementoPago2(RnGcCfdisTbl complementoPago2) {
        this.complementoPago2 = complementoPago2;
    }

    public List<RnGcCfdisTbl> getListaCfdisSeleccion() {
        if (listaCfdisSeleccion == null) {
            this.listaCfdisSeleccion = new ArrayList<>();
        }
        return listaCfdisSeleccion;
    }

    public void setListaCfdisSeleccion(List<RnGcCfdisTbl> listaCfdisSeleccion) {
        this.listaCfdisSeleccion = listaCfdisSeleccion;
    }

    public RnGcCfdisLineasTbl getSelectedLinea() {
        if (selectedLinea == null) {
            this.selectedLinea = new RnGcCfdisLineasTbl();
        }
        return selectedLinea;
    }

    public void setSelectedLinea(RnGcCfdisLineasTbl selectedLinea) {
        this.selectedLinea = selectedLinea;
    }

    public List<RnGcImpuestosCfdisTbl> getListaImpuestosCfdisXLinea() {
        if (listaImpuestosCfdisXLinea == null) {
            this.listaImpuestosCfdisXLinea = new ArrayList<>();
        }
        return listaImpuestosCfdisXLinea;
    }

    public void setListaImpuestosCfdisXLinea(List<RnGcImpuestosCfdisTbl> listaImpuestosCfdisXLinea) {
        this.listaImpuestosCfdisXLinea = listaImpuestosCfdisXLinea;
    }

    public RnGcDocumentosRelacionadosTbl getDocsRelacionados() {
        if (docsRelacionados == null) {
            this.docsRelacionados = new RnGcDocumentosRelacionadosTbl();
        }
        return docsRelacionados;
    }

    public void setDocsRelacionados(RnGcDocumentosRelacionadosTbl docsRelacionados) {
        this.docsRelacionados = docsRelacionados;
    }

    public List<RnGcImpuestosCfdisTbl> getListaImpuestosCfdis() {
        if (listaImpuestosCfdis == null) {
            this.listaImpuestosCfdis = new ArrayList<>();
        }
        return listaImpuestosCfdis;
    }

    public void setListaImpuestosCfdis(List<RnGcImpuestosCfdisTbl> listaImpuestosCfdis) {
        this.listaImpuestosCfdis = listaImpuestosCfdis;
    }

    public RnGcImpuestosCfdisTbl getImpuestosCfdis() {
        if (impuestosCfdis == null) {
            this.impuestosCfdis = new RnGcImpuestosCfdisTbl();
        }
        return impuestosCfdis;
    }

    public void setImpuestosCfdis(RnGcImpuestosCfdisTbl impuestosCfdis) {
        this.impuestosCfdis = impuestosCfdis;
    }

    public RnGcImpuestosLocalesTbl getImpLocales2() {
        if (impLocales2 == null) {
            this.impLocales2 = new RnGcImpuestosLocalesTbl();
        }
        return impLocales2;
    }

    public void setImpLocales2(RnGcImpuestosLocalesTbl impLocales2) {
        this.impLocales2 = impLocales2;
    }

    public RnGcImpuestosLocalesTbl getImpLocales() {
        if (impLocales == null) {
            this.impLocales = new RnGcImpuestosLocalesTbl();
        }
        return impLocales;
    }

    public void setImpLocales(RnGcImpuestosLocalesTbl impLocales) {
        this.impLocales = impLocales;
    }

    public List<RnGcImpuestosLocalesTbl> getListaImpLocales() {
        if (listaImpLocales == null) {
            this.listaImpLocales = new ArrayList<>();
        }
        return listaImpLocales;
    }

    public void setListaImpLocales(List<RnGcImpuestosLocalesTbl> listaImpLocales) {
        this.listaImpLocales = listaImpLocales;
    }

    public RnGcCfdisTbl getCfdisId() {
        if (cfdisId == null) {
            this.cfdisId = new RnGcCfdisTbl();
        }
        return cfdisId;
    }

    public RnGcFirmasTbl getFirmas() {
        if (firmas == null) {
            this.firmas = new RnGcFirmasTbl();
        }
        return firmas;
    }

    public void setFirmas(RnGcFirmasTbl firmas) {
        this.firmas = firmas;
    }

    public Double getSaldoPagar() {
        return saldoPagar;
    }

    public void setSaldoPagar(Double saldoPagar) {
        this.saldoPagar = saldoPagar;
    }

    public Double getMonto() {
        return monto;
    }

    public void setMonto(Double monto) {
        this.monto = monto;
    }

    public int getParcialidad() {
        return parcialidad;
    }

    public void setParcialidad(int parcialidad) {
        this.parcialidad = parcialidad;
    }

    public List<RnGcPersonasTbl> getListaPersonas() {
        if (listaPersonas == null) {
            this.listaPersonas = new ArrayList<>();
        }
        return listaPersonas;
    }

    public void setListaPersonas(List<RnGcPersonasTbl> listaPersonas) {
        this.listaPersonas = listaPersonas;
    }

    public RnGcCfdisLineasTbl getLineasSelected() {
        if (lineasSelected == null) {
            lineasSelected = new RnGcCfdisLineasTbl();
        }
        return lineasSelected;
    }

    public void setLineasSelected(RnGcCfdisLineasTbl lineasSelected) {
        this.lineasSelected = lineasSelected;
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

    public List<RnGcCfdisTbl> getListaComplemntosPago() {
        if (listaComplemntosPago == null) {
            this.listaComplemntosPago = new ArrayList<>();
        }
        System.out.println("listaComplemntosPago: " + listaComplemntosPago);
        return listaComplemntosPago;
    }

    public void setListaComplemntosPago(List<RnGcCfdisTbl> listaComplemntosPago) {
        this.listaComplemntosPago = listaComplemntosPago;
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

    public RnGcCfdisLineasTblFacade getLineasCfdisFacade() {
        return lineasCfdisFacade;
    }

    public List<RnGcFolioserieTbl> getItemsFolio() {
        if (itemsFolio == null) {
            this.itemsFolio = new ArrayList<>();
        }
        return itemsFolio;
    }

    public void setItemsFolio(List<RnGcFolioserieTbl> itemsFolio) {
        this.itemsFolio = itemsFolio;
    }

    public RnGcFolioserieTbl getFolio() {
        if (folio == null) {
            this.folio = new RnGcFolioserieTbl();
        }
        return folio;
    }

    public void setFolio(RnGcFolioserieTbl folio) {
        this.folio = folio;
    }

    public void setLineasCfdisFacade(RnGcCfdisLineasTblFacade lineasCfdisFacade) {
        this.lineasCfdisFacade = lineasCfdisFacade;
    }

    public void setCfdisId(RnGcCfdisTbl cfdisId) {
        this.cfdisId = cfdisId;
    }

    public RnGcCfdisLineasTbl getLineas() {
        if (lineas == null) {
            this.lineas = new RnGcCfdisLineasTbl();
        }
        return lineas;
    }

    public void setLineas(RnGcCfdisLineasTbl lineas) {
        this.lineas = lineas;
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

    public RnGcArchivosTbl getArchivo() {
        if (archivo == null) {
            this.archivo = new RnGcArchivosTbl();
        }
        return archivo;
    }

    public RnGcArchivosTblFacade getArchivosFacade() {
        return archivosFacade;
    }

    public void setArchivosFacade(RnGcArchivosTblFacade archivosFacade) {
        this.archivosFacade = archivosFacade;
    }

    public void setArchivo(RnGcArchivosTbl archivo) {
        this.archivo = archivo;
    }

    public RnGcCertificadosTbl getCertificado() {
        return certificado;
    }

    public void setCertificado(RnGcCertificadosTbl certificado) {
        this.certificado = certificado;
    }

    public RnGcPersonasTbl getPersonas() {
        if (personas == null) {
            this.personas = new RnGcPersonasTbl();
        }
        return personas;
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

    public void setPersonas(RnGcPersonasTbl personas) {
        this.personas = personas;
    }

    public RnGcPersonasTbl getPersonas2() {
        return personas2;
    }

    public void setPersonas2(RnGcPersonasTbl personas2) {
        this.personas2 = personas2;
    }

    public RnGcPersonasTbl getPersonas3() {
        return personas3;
    }

    public void setPersonas3(RnGcPersonasTbl personas3) {
        this.personas3 = personas3;
    }

    public List<RnGcCfdisLineasTbl> getCfdisLineas() {
        if (cfdisLineas == null) {
            this.cfdisLineas = new ArrayList<>();
        }
        return cfdisLineas;
    }

    public void setCfdisLineas(List<RnGcCfdisLineasTbl> cfdisLineas) {
        this.cfdisLineas = cfdisLineas;
    }

    public List<RnGcUsuariosTbl> getListaUsuarios() {
        if (listaUsuarios == null) {
            this.listaUsuarios = new ArrayList<>();
        }
        return listaUsuarios;
    }

    public void setListaUsuarios(List<RnGcUsuariosTbl> listaUsuarios) {
        this.listaUsuarios = listaUsuarios;
    }

    public void createFactura() throws Exception {
        System.out.println("createFactura");
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCfdisTblCreated"));
    }

    /**
     * CTR-12: botón Facturar del timbrado manual. No bloquea: si el RFC emisor o el del receptor
     * está como Presunto o Definitivo, muestra la confirmación y solo se timbra si el usuario
     * acepta; si no hay coincidencias, la página dispara el timbrado (callback "continuar").
     */
    public void revisarAntesDeTimbrar() {
        List<CoincidenciaListaNegra> vigentes = new ArrayList<>();
        String rfcEmisor = cfdisId != null && cfdisId.getRfcEmisor() != null && !cfdisId.getRfcEmisor().trim().isEmpty()
                ? cfdisId.getRfcEmisor()
                : usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()).getRfc();
        vigentes.addAll(vigentesSinFallar(rfcEmisor));
        if (personas != null) {
            vigentes.addAll(vigentesSinFallar(personas.getRfc()));
        }
        if (vigentes.isEmpty()) {
            org.primefaces.PrimeFaces.current().ajax().addCallbackParam("continuar", true);
            return;
        }
        alertaListaNegra = vigentes;
        org.primefaces.PrimeFaces.current().ajax().update("ConfirmarTimbradoListaNegraForm");
        org.primefaces.PrimeFaces.current().executeScript("PF('ConfirmarTimbradoListaNegraDialog').show()");
    }

    /** Si no se pudo revisar el RFC, no se detiene el timbrado; solo se registra en el log. */
    private List<CoincidenciaListaNegra> vigentesSinFallar(String rfc) {
        if (rfc == null || rfc.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return FacturarController.vigentes(listaNegraService.coincidencias(rfc));
        } catch (Exception ex) {
            Logger.getLogger(FacturarNominaController.class.getName()).log(Level.WARNING, "CTR-12: no se pudo revisar un RFC de la nómina en listas negras", ex);
            return new ArrayList<>();
        }
    }

    /** Texto de la confirmación: "Este RFC está en la lista X como Y. ¿Timbrar de todas formas?". */
    static String mensajeConfirmacion(List<CoincidenciaListaNegra> vigentes) {
        StringBuilder m = new StringBuilder();
        for (CoincidenciaListaNegra c : vigentes) {
            m.append("El RFC ").append(c.getRfc()).append(" está en la lista ").append(c.getLista())
                    .append(" como ").append(c.getSituacion()).append(". ");
        }
        return m.append("¿Timbrar de todas formas?").toString();
    }

    public List<CoincidenciaListaNegra> getAlertaListaNegra() {
        return alertaListaNegra;
    }

    public String getMensajeConfirmacionListaNegra() {
        return mensajeConfirmacion(alertaListaNegra);
    }

    private void persist(PersistAction persistAction, String successMessage) throws Exception {
        if (persistAction != PersistAction.DELETE && personas == null) {
            JsfUtil.addErrorMessage(SIN_RECEPTOR);
            return;
        }
        if (cfdisId != null && personas != null) {
            setEmbeddableKeysExist();
            try {
                if (persistAction != PersistAction.DELETE) {
                    usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
                    System.out.println("Usuario: " + usuario + " | " + usuarioFirmado.obtenerIdUsuario()
                            + " | " + cfdisId.getProveedorTimbres());
                    timbres = timbresFacade.obtenerTimbre("Proveedor", usuario);
                    System.out.println("Timbres: " + timbres);
                    if (timbres != null && !timbres.isEmpty()) {
                        if (timbres.get(0).getTimbresRestantes() > 0) {
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            if (crearXML()) {
                                try {
                                    System.out.println("Timbrado Correctamente");
                                    cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                    persistComplemento(persistAction.UPDATE, "PPD Actualizado");
                                    archivo.setCfdiId(cfdisId);
                                    archivo = archivosFacade.refreshFromDB(archivo);
                                    if (listaCfdisRelacionados != null && listaCfdisRelacionados.size() > 0) {
                                        for (int i = 0; i < listaCfdisRelacionados.size(); i++) {
                                            docsRelacionados.setIdDocumento(listaCfdisRelacionados.get(i).getUuid());
                                            docsRelacionados.setSerie(listaCfdisRelacionados.get(i).getSerie());
                                            docsRelacionados.setFolio(String.valueOf(listaCfdisRelacionados.get(i).getFolio()));
                                            docsRelacionados.setMoneda(listaCfdisRelacionados.get(i).getMoneda());
                                            docsRelacionados.setTipoCambio(listaCfdisRelacionados.get(i).getTipoCambio());
                                            docsRelacionados.setMetodoPago(listaCfdisRelacionados.get(i).getMetodoPago());
                                            docsRelacionados.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                                            docsRelacionados.setFechaCreacion(new Date());
                                            docsRelacionados.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                                            docsRelacionados.setUltimaFechaActualizacion(new Date());
                                            docsRelacionados.setCfdisId(cfdisId);
                                            docsRelacionadosFacade.edit(docsRelacionados);
                                            docsRelacionados = new RnGcDocumentosRelacionadosTbl();
                                        }
                                    }
                                    if (crearFirmas()) {
                                        firmas.setCfdiId(cfdisId);
                                        firmasFacade.edit(firmas);
                                    }
                                    saldoPagar = 0.0;
                                    parcialidad = 0;
                                    saldoIinsoluto = 0.0;
                                    if (cfdisId.getSerie() != null && cfdisId.getFolio() != null) {
                                        // R12: ya timbrado, una serie sin folio registrado no debe cortar el guardado.
                                        RnGcFolioserieTbl registrado = mx.com.rocketnegocios.util.TimbradoUtil.primerFolio(
                                                obtenerFolioPorUsuarioSerie(cfdisId.getSerie()));
                                        if (registrado != null) {
                                            folio = registrado;
                                            folio.setFolio(folio.getFolio() + 1);
                                            folio.setUltimaFechaActualizacion(new Date());
                                            folioSerieFacade.edit(folio);
                                            itemsFolio.clear();
                                        }
                                    }
                                    if (cfdisId.getTipoComprobante().equals("I") || cfdisId.getTipoComprobante().equals("E")
                                            || cfdisId.getTipoComprobante().equals("T")) {
                                        for (int z = 0; z < cfdisLineas.size(); z++) {
                                            if (!obtenerProductos(cfdisLineas.get(z))) {
                                                producServicioFacade.edit(producServicio);
                                            }
                                        }
                                    }
                                    for (int i = 0; i < cfdisLineas.size(); i++) {
                                        cfdisLineas.get(i).setCfdisId(cfdisId);
                                        lineasCfdisFacade.edit(cfdisLineas.get(i));
                                    }
                                    timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                                    timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                                    timbresFacade.edit(timbres.get(0));
                                    enviarCorreo(archivo);
                                    producServicio = new RnGcProductserviciosTbl();
                                    lineas = new RnGcCfdisLineasTbl();
                                    personas = new RnGcPersonasTbl();
                                    firmas = new RnGcFirmasTbl();
                                    cfdisLineas = new ArrayList<>();
                                    itemsFactura = new ArrayList<>();
                                    cfdisId = new RnGcCfdisTbl();
                                    listaCfdisRelacionados = new ArrayList<>();;
                                    listaCfdis = new ArrayList<>();
                                    listaImpuestosCfdis = new ArrayList<>();
                                    listaImpuestosCfdisXLinea = new ArrayList<>();
                                    timbres = new ArrayList<>();
                                    JsfUtil.addErrorMessage("Timbrado correctamente");
                                } catch (Exception ex) {
                                    producServicio = new RnGcProductserviciosTbl();
                                    lineas = new RnGcCfdisLineasTbl();
                                    personas = new RnGcPersonasTbl();
                                    firmas = new RnGcFirmasTbl();
                                    cfdisLineas = new ArrayList<>();
                                    itemsFactura = new ArrayList<>();
                                    if (mx.com.rocketnegocios.util.TimbradoUtil.esUuid(cfdisId.getUuid())) {
                                        // R6: el PAC ya timbró. No se borra el folio ni se dice que falló; se reintenta lo esencial.
                                        try {
                                            cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                            archivo.setCfdiId(cfdisId);
                                            archivo = archivosFacade.refreshFromDB(archivo);
                                        } catch (Exception eGuardar) {
                                            Logger.getLogger(FacturarNominaController.class.getName()).log(Level.SEVERE,
                                                    "No se pudo guardar el CFDI timbrado", eGuardar);
                                        }
                                        Logger.getLogger(FacturarNominaController.class.getName()).log(Level.SEVERE,
                                                "CFDI timbrado con UUID " + cfdisId.getUuid() + " con datos sin guardar. XML timbrado: "
                                                + cfdisId.getXmlTrama(), ex);
                                        JsfUtil.addErrorMessage("El CFDI se timbró con UUID " + cfdisId.getUuid()
                                                + ", pero faltó guardar parte de sus datos. No lo vuelva a timbrar; avise a soporte.");
                                    } else {
                                        cfdisId.setFolio(null);
                                        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                        JsfUtil.addErrorMessage("Error al intentar el timbrado");
                                    }
                                    cfdisId = new RnGcCfdisTbl();
                                    listaCfdisRelacionados = new ArrayList<>();
                                    listaCfdis = new ArrayList<>();
                                    listaImpuestosCfdis = new ArrayList<>();
                                    listaImpuestosCfdisXLinea = new ArrayList<>();
                                }
                            } else {
                                try {
                                    // R5: sin respuesta del PAC conserva el folio, que ya va en el XML enviado.
                                    boolean sinRespuesta = mx.com.rocketnegocios.util.TimbradoUtil.sinRespuesta(cfdisId);
                                    JsfUtil.addErrorMessage(sinRespuesta ? FacturarController.SIN_RESPUESTA_GUARDADO
                                            : "Error al intentar el timbrado");
                                    System.out.println(cfdisId.getRespuestaTimbrado());
                                    if (!sinRespuesta) {
                                        cfdisId.setFolio(null);
                                    }
                                    cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                    if (cfdisId.getSerie() != null && cfdisId.getFolio() != null) {
                                        folio = obtenerFolioPorUsuarioSerie(cfdisId.getSerie()).get(0);
                                        folio.setFolio(folio.getFolio());
                                        folio.setUltimaFechaActualizacion(new Date());
                                        folioSerieFacade.edit(folio);
                                        itemsFolio.clear();
                                    }
                                    for (int i = 0; i < cfdisLineas.size(); i++) {
                                        cfdisLineas.get(i).setCfdisId(cfdisId);
                                        lineasCfdisFacade.edit(cfdisLineas.get(i));
                                    }
                                    if (cfdisId.getTipoComprobante().equals("I") || cfdisId.getTipoComprobante().equals("E")
                                            || cfdisId.getTipoComprobante().equals("T")) {
                                        for (int z = 0; z < cfdisLineas.size(); z++) {
                                            if (!obtenerProductos(cfdisLineas.get(z))) {
                                                producServicioFacade.edit(producServicio);
                                            }
                                        }
                                    }
                                    if (listaCfdisRelacionados != null && listaCfdisRelacionados.size() > 0) {
                                        for (int i = 0; i < listaCfdisRelacionados.size(); i++) {
                                            docsRelacionados.setIdDocumento(listaCfdisRelacionados.get(i).getUuid());
                                            docsRelacionados.setSerie(listaCfdisRelacionados.get(i).getSerie());
                                            docsRelacionados.setFolio(String.valueOf(listaCfdisRelacionados.get(i).getFolio()));
                                            docsRelacionados.setMoneda(listaCfdisRelacionados.get(i).getMoneda());
                                            docsRelacionados.setTipoCambio(listaCfdisRelacionados.get(i).getTipoCambio());
                                            docsRelacionados.setMetodoPago(listaCfdisRelacionados.get(i).getMetodoPago());
                                            docsRelacionados.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                                            docsRelacionados.setFechaCreacion(new Date());
                                            docsRelacionados.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                                            docsRelacionados.setUltimaFechaActualizacion(new Date());
                                            docsRelacionados.setCfdisId(cfdisId);
                                            docsRelacionadosFacade.edit(docsRelacionados);
                                            docsRelacionados = new RnGcDocumentosRelacionadosTbl();
                                        }
                                    }
                                    if (crearFirmas()) {
                                        firmas.setCfdiId(cfdisId);
                                        firmasFacade.edit(firmas);
                                    }
                                    timbres.get(0).setTimbresUsados(timbres.get(0).getTimbresUsados() + 1);
                                    timbres.get(0).setTimbresRestantes(timbres.get(0).getTimbresRestantes() - 1);
                                    timbresFacade.edit(timbres.get(0));
                                    producServicio = new RnGcProductserviciosTbl();
                                    lineas = new RnGcCfdisLineasTbl();
                                    personas = new RnGcPersonasTbl();
                                    firmas = new RnGcFirmasTbl();
                                    cfdisLineas = new ArrayList<>();
                                    itemsFactura = new ArrayList<>();
                                    cfdisId = new RnGcCfdisTbl();
                                    listaCfdisRelacionados = new ArrayList<>();;
                                    listaCfdis = new ArrayList<>();
                                    listaImpuestosCfdis = new ArrayList<>();
                                    listaImpuestosCfdisXLinea = new ArrayList<>();
                                    timbres = new ArrayList<>();
                                } catch (Exception ex) {
                                    JsfUtil.addErrorMessage("Error al intentar el timbrado de la factura");
                                    producServicio = new RnGcProductserviciosTbl();
                                    lineas = new RnGcCfdisLineasTbl();
                                    personas = new RnGcPersonasTbl();
                                    firmas = new RnGcFirmasTbl();
                                    cfdisLineas = new ArrayList<>();
                                    itemsFactura = new ArrayList<>();
                                    cfdisId = new RnGcCfdisTbl();
                                    listaCfdisRelacionados = new ArrayList<>();;
                                    listaCfdis = new ArrayList<>();
                                    listaImpuestosCfdis = new ArrayList<>();
                                    listaImpuestosCfdisXLinea = new ArrayList<>();
                                }
                            }
                        } else {
                            JsfUtil.addErrorMessage("Los timbres que tenia asignados se han terminado");
                            producServicio = new RnGcProductserviciosTbl();
                            lineas = new RnGcCfdisLineasTbl();
                            personas = new RnGcPersonasTbl();
                            firmas = new RnGcFirmasTbl();
                            cfdisLineas = new ArrayList<>();
                            itemsFactura = new ArrayList<>();
                            cfdisId = new RnGcCfdisTbl();
                            listaCfdisRelacionados = new ArrayList<>();;
                            listaCfdis = new ArrayList<>();
                        }
                    } else {
                        JsfUtil.addErrorMessage("Los timbres que tenia asignados se han terminado");
                    }
                } else {
                    cfdisFacade.remove(cfdisId);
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
                    JsfUtil.addErrorMessage(ex, ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured") + "adasdasdasd");
                }
            } catch (Exception ex) {
                Logger.getLogger(this.getClass().getName()).log(Level.SEVERE, null, ex);
                JsfUtil.addErrorMessage(ex, ResourceBundle.getBundle("/Bundle").getString("PersistenceErrorOccured"));
            }
        }
    }

    protected void setEmbeddableKeysExist() {
        System.out.println("setEmbeddableKeysExist()");
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId.setRfcReceptor(personas.getRfc());
        cfdisId.setNombreReceptor(personas.getNombre());
        cfdisId.setCantidadPagada(0.0);
        archivo.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setFechaCreacion(new Date());
        archivo.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        archivo.setUltimaFechaActualizacion(new Date());
    }

    public List<RnGcCfdisLineasTbl> getItemsFactura() {
        if (itemsFactura == null) {
            this.itemsFactura = new ArrayList<>();
        }
        if (itemsFactura != null) {
            if (cfdisId.getTipoComprobante() != null) {
                if (!cfdisId.getTipoComprobante().equals("N")) {
                    itemsFactura = cfdisLineas;
                }
            }
        }
        if (cfdisId.getTipoComprobante() != null) {
            if (cfdisId.getTipoComprobante().equals("N")) {
                this.itemsFactura = new ArrayList<>(1);
                this.cfdisLineas = new ArrayList<>(1);
                lineas.setId((int) (Math.random() * 999999999));
                lineas.setClaveProdServ("84111505");
                lineas.setCantidad(1.0);
                lineas.setClaveUnidad("ACT");
                lineas.setDescripcion("Pago de nómina");
                lineas.setValorUnit(0.0);
                lineas.setImporte(0.0);
                lineas.setBase(0.0);
                lineas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                lineas.setFechaCreacion(new Date());
                lineas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                lineas.setUltimaFechaActualizacion(new Date());
                cfdisLineas.add(lineas);
                itemsFactura = cfdisLineas;
            }
        }
        //lineas = new RnGcCfdisLineasTbl();
        return itemsFactura;
    }

    public List<RnGcCfdisLineasTbl> agregarLinea() {
        System.out.println("agregarLinea: ");
        lineas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        lineas.setFechaCreacion(new Date());
        lineas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        lineas.setUltimaFechaActualizacion(new Date());
        lineas.setId((int) (Math.random() * 999999999));
        if (!obtenerProductos(lineas)) {
            producServicioFacade.edit(producServicio);
        }
        System.out.println("lineas: " + lineas.getId() + " | " + lineas);
        cfdisLineas.add(lineas);
        lineas = new RnGcCfdisLineasTbl();
        selectedLinea = null;
        producServicio = new RnGcProductserviciosTbl();
        System.out.println("lineas: " + lineas);
        return cfdisLineas;
    }

    public RnGcCfdisLineasTbl prepareCreateItems() {
        System.out.println("prepareCreateItems: " + lineas);
        lineas = new RnGcCfdisLineasTbl();
        System.out.println("prepareCreateItems2: " + lineas);
        return lineas;
    }

    public void iniciarLineas() {
        lineas = new RnGcCfdisLineasTbl();
    }

    @SuppressWarnings("empty-statement")
    public boolean obtenerClientes(String rfc) {
        List<RnGcPersonasTbl> listaPersonas = personasFacade.obtenerCreadoPor(usuarioFirmado.obtenerIdUsuario());;
        boolean valor = false;
        for (int i = 0; i < listaPersonas.size(); i++) {
            if (listaPersonas.get(i).getRfc().equals(rfc)) {
                System.out.println("La persona ya existe");
                valor = true;
                break;
            } else {
                System.out.println("La persona no esta registrada");
                valor = false;
            }
        }
        return valor;
    }

    public boolean obtenerProductos(RnGcCfdisLineasTbl cfdisLinea) {
        List<RnGcProductserviciosTbl> listaProductos = producServicioFacade.obtenerPorUsuario(usuarioFirmado.obtenerIdUsuario());
        producServicio = new RnGcProductserviciosTbl();
        boolean valor = false;
        if (listaProductos.size() > 0) {
            for (int j = 0; j < listaProductos.size(); j++) {
                if (listaProductos.get(j).getDescripcion().equals(cfdisLinea.getDescripcion())) {
                    valor = true;
                    break;
                } else {
                    producServicio.setTipoProdServ("Producto/Servicio");
                    producServicio.setClaveProductServ(cfdisLinea.getClaveProdServ());
                    producServicio.setNoIdentificacion(cfdisLinea.getNoIdentificacion());
                    producServicio.setClaveUnidad(cfdisLinea.getClaveUnidad());
                    producServicio.setUnidad(cfdisLinea.getUnidad());
                    producServicio.setDescripcion(cfdisLinea.getDescripcion());
                    producServicio.setValorunitario(cfdisLinea.getValorUnit());
                    producServicio.setTipoImpuesto(cfdisLinea.getTipoImpuesto());
                    producServicio.setImpuesto(String.valueOf(cfdisLinea.getImpuesto()));
                    producServicio.setTipofactor(cfdisLinea.getTipoFactor());
                    producServicio.setTipoTasa(cfdisLinea.getTipoTasa());
                    producServicio.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                    producServicio.setFechaCreacion(new Date());
                    producServicio.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                    producServicio.setUltimaFechaActualizacion(new Date());
                    producServicio.setTipoImpuesto2(cfdisLinea.getTipoImpuesto2());//--------2
                    producServicio.setImpuesto2(cfdisLinea.getImpuesto2());
                    producServicio.setTipoFactor2(cfdisLinea.getTipoFactor2());
                    producServicio.setTipoTasa2(cfdisLinea.getTipoTasa2());
                    producServicio.setTipoImpuesto3(cfdisLinea.getTipoImpuesto3());//--------3
                    producServicio.setImpuesto3(cfdisLinea.getImpuesto3());
                    producServicio.setTipoFactor3(cfdisLinea.getTipoFactor3());
                    producServicio.setTipoTasa3(cfdisLinea.getTipoTasa3());
                    producServicio.setTipoImpuesto4(cfdisLinea.getTipoImpuesto4());//--------4
                    producServicio.setImpuesto4(cfdisLinea.getImpuesto4());
                    producServicio.setTipoFactor4(cfdisLinea.getTipoFactor4());
                    producServicio.setTipoTasa4(cfdisLinea.getTipoTasa4());
                }
            }
        } else {
            producServicio.setTipoProdServ("Producto/Servicio");
            producServicio.setClaveProductServ(cfdisLinea.getClaveProdServ());
            producServicio.setNoIdentificacion(cfdisLinea.getNoIdentificacion());
            producServicio.setClaveUnidad(cfdisLinea.getClaveUnidad());
            producServicio.setUnidad(cfdisLinea.getUnidad());
            producServicio.setDescripcion(cfdisLinea.getDescripcion());
            producServicio.setValorunitario(cfdisLinea.getValorUnit());
            producServicio.setTipoImpuesto(cfdisLinea.getTipoImpuesto());
            producServicio.setImpuesto(String.valueOf(cfdisLinea.getImpuesto()));
            producServicio.setTipofactor(cfdisLinea.getTipoFactor());
            producServicio.setTipoTasa(cfdisLinea.getTipoTasa());
            producServicio.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            producServicio.setFechaCreacion(new Date());
            producServicio.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            producServicio.setUltimaFechaActualizacion(new Date());
            producServicio.setTipoImpuesto2(cfdisLinea.getTipoImpuesto2());//--------2
            producServicio.setImpuesto2(cfdisLinea.getImpuesto2());
            producServicio.setTipoFactor2(cfdisLinea.getTipoFactor2());
            producServicio.setTipoTasa3(cfdisLinea.getTipoTasa2());
            producServicio.setTipoImpuesto3(cfdisLinea.getTipoImpuesto3());//--------3
            producServicio.setImpuesto3(cfdisLinea.getImpuesto3());
            producServicio.setTipoFactor3(cfdisLinea.getTipoFactor3());
            producServicio.setTipoTasa3(cfdisLinea.getTipoTasa3());
            producServicio.setTipoImpuesto4(cfdisLinea.getTipoImpuesto4());//--------4
            producServicio.setImpuesto4(cfdisLinea.getImpuesto4());
            producServicio.setTipoFactor4(cfdisLinea.getTipoFactor4());
            producServicio.setTipoTasa4(cfdisLinea.getTipoTasa4());
        }
        return valor;
    }

    public List<RnGcUsuariosTbl> obtenerUsuario() {
        listaUsuarios = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return listaUsuarios;
    }

    public int obtenerIdUsuario() {
        listaUsuarios = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return listaUsuarios.get(0).getId();
    }

    public String obtenerRFCUsuario() {
        System.out.println("id:" + usuarioFirmado.obtenerIdUsuario());
        listaUsuarios = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return listaUsuarios.get(0).getRfc();
    }

    public String obtenerNombreCompletoUsuario() {
        listaUsuarios = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return listaUsuarios.get(0).getNombreCompleto();
    }

    public List<String> codigosPostalesUsuario() {
        List<String> listaCodigos = new ArrayList<>();
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        listaDirUsuario = dirUsuarioFacade.obtenerDireccionesporUsuario(usuario);
        listaCodigos.add(mx.com.rocketnegocios.util.CodigoPostal.opcionDomicilioFiscal(usuario.getCodigoPostal(), usuario.getProveedorId()));
        for (int i = 0; i < listaDirUsuario.size(); i++) {
            if (listaDirUsuario.get(i).getCodigoPostal() != null) {
                listaCodigos.add(mx.com.rocketnegocios.util.CodigoPostal.opcion(listaDirUsuario.get(i).getCodigoPostal(), listaDirUsuario.get(i).getTipo()));
            }
        }
        return listaCodigos;
    }

    public String calcularImporte(Double cantidad, Double valorUnit) {
        Double importe = 0.0;
        if (cantidad != null && valorUnit != null) {
            importe = cantidad * valorUnit;
            if (lineas != null) {
                System.out.println("linea importe");
                lineas.setImporte(importe);
            }
            if (selectedLinea != null) {
                System.out.println("selectedLinea importe");
                selectedLinea.setImporte(importe);
            }
        }
        return new DecimalFormat("0.00").format(importe);
    }

    public String calcularBase(Double cantidad, Double valorUnit, Double descuento) {
        Double base = 0.0;
        if (cantidad != null && valorUnit != null && descuento != null) {
            base = (cantidad * valorUnit) - descuento;
            if (lineas != null) {
                System.out.println("linea base");
                lineas.setBase(base);
            }
            if (selectedLinea != null) {
                System.out.println("selectedLinea base");
                selectedLinea.setBase(base);
            }
        }
        return new DecimalFormat("0.00").format(base);
    }

    public String calcularImporteImpuesto(String porcent, Double cantidad, String valorUnit, Double descuento) {
        System.out.println("Datos: " + porcent + " | " + cantidad + " | " + valorUnit + " | " + descuento);
        Double importeImpuesto = 0.0;
        Double importe = 0.0;
        Double base = 0.0;
        if (!porcent.isEmpty()) {
            if (Double.parseDouble(porcent) > 1.0) {
                importe = Double.parseDouble(calcularImporte(cantidad, Double.parseDouble(valorUnit)));
                base = Double.parseDouble(calcularBase(cantidad, Double.parseDouble(valorUnit), descuento));
                importeImpuesto = base * (Double.parseDouble(porcent) / 100);
            } else {
                importe = Double.parseDouble(calcularImporte(cantidad, Double.parseDouble(valorUnit)));
                base = Double.parseDouble(calcularBase(cantidad, Double.parseDouble(valorUnit), descuento));
                importeImpuesto = base * Double.parseDouble(porcent);
            }
        }
        System.out.println("importeImpuesto: " + importeImpuesto);
        return new DecimalFormat("0.00").format(importeImpuesto);
    }

    public String calcularSubtotal() {
        Double subTotal = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                subTotal += cfdisLineas.get(i).getImporte();
            }
        }
        return new DecimalFormat("0.00").format(subTotal);
    }

    public String trasladadoIva() {
        Double trasladosIva = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002") && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladosIva += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002") && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladosIva += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002") && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladosIva += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002") && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladosIva += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIva);
    }

    public String trasladadoISR() {
        Double trasladosIsr = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("001") && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladosIsr += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("001") && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladosIsr += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("001") && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladosIsr += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("001") && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladosIsr += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIsr);
    }

    public String trasladadoIEPS() {
        Double trasladadosIEPS = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("003") && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                    trasladadosIEPS += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("003") && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                    trasladadosIEPS += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("003") && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                    trasladadosIEPS += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("003") && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                    trasladadosIEPS += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladadosIEPS);
    }

    public String retenidosIva() {
        Double retenidosIva = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002") && cfdisLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIva += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002") && cfdisLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIva += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002") && cfdisLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIva += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002") && cfdisLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIva += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIva);
    }

    public String retenidosISR() {
        Double retenidosIsr = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("001") && cfdisLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIsr += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("001") && cfdisLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIsr += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("001") && cfdisLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIsr += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("001") && cfdisLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIsr += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIsr);
    }

    public String retenidosIEPS() {
        Double retenidosIEPS = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("003") && cfdisLineas.get(i).getTipoImpuesto().equals("Retención")) {
                    retenidosIEPS += cfdisLineas.get(i).getImporteimpuesto();
                }
                if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("003") && cfdisLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                    retenidosIEPS += cfdisLineas.get(i).getImporteImpuesto2();
                }
                if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("003") && cfdisLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                    retenidosIEPS += cfdisLineas.get(i).getImporteImpuesto3();
                }
                if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("003") && cfdisLineas.get(i).getTipoImpuesto4().equals("Retención")) {
                    retenidosIEPS += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidosIEPS);
    }

    public String retenidosLocales() {
        Double retenidoLocal = 0.0;
        if (listaImpuestosCfdis != null) {
            for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                if (listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTipoimpuestoId().getTipoImpuesto().equals("Retención")) {
                    retenidoLocal += listaImpuestosCfdis.get(i).getImporte();
                }
            }
        }
        return new DecimalFormat("0.00").format(retenidoLocal);
    }

    public String trasladosLocales() {
        Double trasladoLocal = 0.0;
        if (listaImpuestosCfdis != null) {
            for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                if (listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTipoimpuestoId().getTipoImpuesto().equals("Traslado")) {
                    trasladoLocal += listaImpuestosCfdis.get(i).getImporte();
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladoLocal);
    }

    public String calcularDescuento() {
        Double descuento = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                if (cfdisLineas.get(i).getDescuento() != null) {
                    descuento += cfdisLineas.get(i).getDescuento();
                }
            }
        }
        return new DecimalFormat("0.00").format(descuento);
    }

    public Double calcularTotal() {
        Double total = 0.0;
        total = Double.parseDouble(calcularSubtotal()) + Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()) + Double.parseDouble(trasladadoIEPS()) + Double.parseDouble(trasladosLocales()) - Double.parseDouble(retenidosISR()) - Double.parseDouble(retenidosIva()) - Double.parseDouble(retenidosIEPS()) - Double.parseDouble(calcularDescuento()) - Double.parseDouble(retenidosLocales());
        cfdisId.setImporte(total);
        cfdisId.setSaldoInsoluto(total);
        cfdisId.setSaldoPagado(total);
        cfdisId.setSaldoPagar(0.0);
        System.out.println("Total: " + total);
        return total;
    }

    public String importeLetra() {
        NumeroALetra numLetra = new NumeroALetra();
        String importeLetra = String.valueOf(new DecimalFormat("0.00").format(calcularTotal()));
        cfdisId.setImporteLetra(numLetra.Convertir(importeLetra, false));
        return numLetra.Convertir(importeLetra, false);
    }

    /**
     * Arma, sella y timbra el CFDI en versión 4.0 con los constructores de FacturarController (el 3.3
     * dejó de ser válido el 01/04/2023), por el PAC o por el simulado si está activo.
     */
    public boolean crearXML() throws Exception {
        // getRfc() regresa "-" cuando la persona no tiene RFC.
        if (personas == null || personas.getRfc().trim().isEmpty() || "-".equals(personas.getRfc().trim())) {
            cfdisId.setRespuestaTimbrado(SIN_RECEPTOR);
            if (FacesContext.getCurrentInstance() != null) {
                JsfUtil.addErrorMessage(SIN_RECEPTOR);
            }
            return false;
        }
        FacturarController.DatosCfdi datos = new FacturarController.DatosCfdi();
        datos.cfdi = cfdisId;
        datos.lineas = cfdisLineas;
        datos.receptor = personas;
        datos.impuestosLocales = listaImpuestosCfdis;
        datos.pagados = listaCfdis;
        datos.relacionados = listaCfdisRelacionados;
        datos.firmas = firmas;
        datos.archivo = archivo;
        datos.complementoPago = complementoPago;
        datos.monto = monto;
        return facturarController.timbrarDesdeOtraPantalla(datos);
    }

    public void crearArchivo(File xmlTimbrado) {
        try {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = docFactory.newDocumentBuilder();
            Document doc = builder.parse(xmlTimbrado);
            NodeList items = doc.getElementsByTagName("tfd:TimbreFiscalDigital");
            for (int i = 0; i < items.getLength(); i++) {
                Element element = (Element) items.item(i);
                String selloSAT = element.getAttribute("SelloSAT");
                String noCertSAT = element.getAttribute("NoCertificadoSAT");
                String fechaTimbrado = element.getAttribute("FechaTimbrado");
                String Uuid = element.getAttribute("UUID");
                String selloCFDI = element.getAttribute("SelloCFD");
                cfdisId.setUuid(element.getAttribute("UUID"));
            }
        } catch (Exception ex) {
            System.out.println("Error al esribir");
        }
    }

    public void vistaPreviaPDF(ActionEvent actionEvent) throws Exception {
        verPDF(actionEvent);
    }

    public void verPDF(ActionEvent actionEvent) throws Exception {
        try (ImagenesImpreso imagenes = new ImagenesImpreso(obtenerImagen(), null)) { // sin timbre no hay QR
            verPDF(imagenes);
        }
    }

    private void verPDF(ImagenesImpreso imagenes) throws Exception {
        System.out.println("ENTRO A VISUALIZAR LA FACURA PREVIA IngreEgre");
        System.out.println("RFCEmisor: " + cfdisId.getRfcEmisor());
        System.out.println("UsoCFDI: " + cfdisId.getUsoCfdi());
        System.out.println("RegimenFiscal: " + cfdisId.getClaveRegimenFiscal());
        RnGcUsuariosTbl emisor = new RnGcUsuariosTbl();
        emisor = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setRfcEmisor(emisor.getRfc());
        cfdisId.setNombreEmisor(emisor.getNombreCompleto());
        //Crea el Map para setear los valores de la factura
        //HttpServletResponse response = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
        //response.addHeader("Content-disposition", "attachment; fileName=Factura_" + cfdisId.getRfcEmisor() + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".pdf");
        //response.setHeader("Content-Disposition", "attachment;filename=Factura_Nómina_" + cfdisId.getRfcEmisor() + "_" + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".zip");
        //response.setContentType("application/zip");

        byte[] pdf = null;
        List<byte[]> pdfs = new ArrayList<>();
        for (RnGcTrabajadoresTbl trabajador : listaTrabajadores) {
            Map<String, Object> parametros = new HashMap<String, Object>();
            parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
            parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
            parametros.put("RFC_Receptor", trabajador.getRfc());
            parametros.put("Nombre_Receptor", trabajador.getNombreCompleto());
            parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
            //parametros.put("Folio_Fiscal", cfdisId.getFolio());
            parametros.put("NoSerie_CSD", cfdisId.getSerie());
            parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
            parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            parametros.put("Logo", imagenes.getLogo());

            parametros.put("EfectoComprobante", "N - Nómina");
            parametros.put("Uso_CFDI", "P01 - Por definir");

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
                        parametros.put("RegimenFiscal", "609 - onsolidación");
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
            parametros.put("Moneda", cfdisId.getMoneda());
            if (cfdisId.getMoneda() != null) {
                if (cfdisId.getMoneda().equals("MXN") || cfdisId.getMoneda().equals("XXX")) {
                    parametros.put("tipoCambio", 1);
                } else {
                    parametros.put("tipoCambio", cfdisId.getTipoCambio());
                }
            }
            System.out.println("ListaConceptossss: " + cfdisLineas);
            parametros.put("conceptos", cfdisLineas);
            parametros.put("CFDIsRelacionados", listaCfdisRelacionados);
            parametros.put("Subtotal", Double.parseDouble(calcularSubtotal()));
            parametros.put("Total", calcularTotal());
            parametros.put("ImpuestosRetenidos", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(retenidosIEPS()) + Double.parseDouble(retenidosISR()) + Double.parseDouble(retenidosIva()))));
            parametros.put("ImpuestosTrasladados", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(trasladadoIEPS()) + Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()))));
            parametros.put("totalDescuento", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(calcularDescuento()))));

            parametros.put("FormaPago", "99 - Por definir");
            parametros.put("MetodoPago", "PUE - Pago en una sola exhibición");

            if (firmas.getNombre1() != null && firmas.getCargo1() != null) {
                parametros.put("nombre1", firmas.getNombre1());
                parametros.put("cargo1", firmas.getCargo1());
            }
            if (firmas.getNombre2() != null && firmas.getCargo2() != null) {
                parametros.put("nombre2", firmas.getNombre2());
                parametros.put("cargo2", firmas.getCargo2());
            }
            if (firmas.getNombre3() != null && firmas.getCargo3() != null) {
                parametros.put("nombre3", firmas.getNombre3());
                parametros.put("cargo3", firmas.getCargo3());
            }
            if (firmas.getNombre4() != null && firmas.getCargo4() != null) {
                parametros.put("nombre4", firmas.getNombre4());
                parametros.put("cargo4", firmas.getCargo4());
            }
            if (firmas.getNombre5() != null && firmas.getCargo5() != null) {
                parametros.put("nombre5", firmas.getNombre5());
                parametros.put("cargo5", firmas.getCargo5());
            }
            parametros.put("importeLetra", cfdisId.getImporteLetra());
            File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/previo1.3.jasper"));
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());

            pdfs.add(JasperExportManager.exportReportToPdf(jasperPrint));

        }

        HttpServletResponse response = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
        //response.addHeader("Content-disposition", "attachment; fileName=Factura_" + cfdisId.getRfcEmisor() + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".pdf");
        response.setHeader("Content-Disposition", "attachment;filename=Factura_Nómina_" + cfdisId.getRfcEmisor() + "_" + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".zip");
        response.setContentType("application/zip");

        ServletOutputStream baos = response.getOutputStream();
        ZipOutputStream zout = new ZipOutputStream(baos);
        System.out.println("pdfs1: " + pdfs.size() + " | " + pdfs.toString());
        for (int j = 0; j < pdfs.size(); j++) {
            System.out.println("pdfs2: " + pdfs.get(j) + " | " + " | " + j);
            ZipEntry entry = new ZipEntry("VistaPreviaNomina_" + "_" + (j + 1) + "_" + new SimpleDateFormat("dd-MM-yyyy_HH:mm:ss").format(new Date()) + ".pdf");
            zout.putNextEntry(entry);
            zout.write(pdfs.get(j));
            zout.closeEntry();
        }
        zout.close();
        response.getOutputStream().flush();
        response.getOutputStream().close();
        return;
        //*/
        //FacesContext.getCurrentInstance().responseComplete();
        //FacesContext.getCurrentInstance().responseComplete();
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    public void updateLinea() {
        System.out.println("update()");
        System.out.println(selectedLinea.getClaveProdServ() + " | " + selectedLinea.getNoIdentificacion()
                + " | " + selectedLinea.getCantidad() + " | " + selectedLinea.getClaveUnidad()
                + " | " + selectedLinea.getUnidad() + " | " + selectedLinea.getDescripcion()
                + " | " + selectedLinea.getValorUnit() + " | " + selectedLinea.getImporte()
                + " | " + selectedLinea.getBase() + " | " + selectedLinea.getImpuesto()
                + " | " + selectedLinea.getImpuesto2() + " | " + selectedLinea.getImpuesto3()
                + " | " + selectedLinea.getImpuesto4() + " | " + selectedLinea.getTipoFactor()
                + " | " + selectedLinea.getTipoFactor2() + " | " + selectedLinea.getTipoFactor3()
                + " | " + selectedLinea.getTipoFactor4() + " | " + selectedLinea.getTipoTasa()
                + " | " + selectedLinea.getTipoTasa2() + " | " + selectedLinea.getTipoTasa3()
                + " | " + selectedLinea.getTipoTasa4() + " | " + selectedLinea.getImporteimpuesto()
                + " | " + selectedLinea.getImporteImpuesto2() + " | " + selectedLinea.getImporteImpuesto3()
                + " | " + selectedLinea.getImporteImpuesto4() + " | " + selectedLinea.getCreadoPor()
                + " | " + selectedLinea.getFechaCreacion() + " | " + selectedLinea.getUltimaActualizacionPor()
                + " | " + selectedLinea.getUltimaFechaActualizacion());
        persistLinea(PersistAction.UPDATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCfdisLineasTblUpdated"));
    }

    public void eliminarConcepto() {
        System.out.println("destroy()");
        System.out.println(selectedLinea.getClaveProdServ() + " | " + selectedLinea.getNoIdentificacion()
                + " | " + selectedLinea.getCantidad() + " | " + selectedLinea.getClaveUnidad()
                + " | " + selectedLinea.getUnidad() + " | " + selectedLinea.getDescripcion()
                + " | " + selectedLinea.getValorUnit() + " | " + selectedLinea.getImporte()
                + " | " + selectedLinea.getBase() + " | " + selectedLinea.getImpuesto()
                + " | " + selectedLinea.getImpuesto2() + " | " + selectedLinea.getImpuesto3()
                + " | " + selectedLinea.getImpuesto4() + " | " + selectedLinea.getTipoFactor()
                + " | " + selectedLinea.getTipoFactor2() + " | " + selectedLinea.getTipoFactor3()
                + " | " + selectedLinea.getTipoFactor4() + " | " + selectedLinea.getTipoTasa()
                + " | " + selectedLinea.getTipoTasa2() + " | " + selectedLinea.getTipoTasa3()
                + " | " + selectedLinea.getTipoTasa4() + " | " + selectedLinea.getImporteimpuesto()
                + " | " + selectedLinea.getImporteImpuesto2() + " | " + selectedLinea.getImporteImpuesto3()
                + " | " + selectedLinea.getImporteImpuesto4() + " | " + selectedLinea.getCreadoPor()
                + " | " + selectedLinea.getFechaCreacion() + " | " + selectedLinea.getUltimaActualizacionPor()
                + " | " + selectedLinea.getUltimaFechaActualizacion());
        persistLinea(PersistAction.DELETE, "Concepto Eliminado");
    }

    public void persistLinea(PersistAction persistAction, String mensage) {
        System.out.println("persist: " + persistAction + " | " + selectedLinea.getDescripcion());
        if (selectedLinea != null) {
            try {
                if (persistAction != PersistAction.DELETE) {
                    getLineasCfdisFacade().edit(selectedLinea);
                    selectedLinea = new RnGcCfdisLineasTbl();
                    JsfUtil.addSuccessMessage(mensage);
                    System.out.println("getFacade().edit(lineas) | " + cfdisLineas.size());
                } else {
                    if (impLocalLinea(selectedLinea)) {
                        JsfUtil.addSuccessMessage("Debes borrar el impuesto local que tiene relacionado el concepto");
                    } else {
                        cfdisLineas.remove(selectedLinea);
                        selectedLinea = new RnGcCfdisLineasTbl();
                        JsfUtil.addSuccessMessage(mensage);
                        System.out.println("getFacade().remove(lineas) | " + cfdisLineas.size());
                    }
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
    }

    public void imprimirSaldos() {
        System.out.println("tipoComprobante: " + cfdisId.getTipoComprobante().equals("I") + " | " + cfdisId.getTipoComprobante().equals("E")
                + " | " + cfdisId.getTipoComprobante().equals("T"));
    }

    public void persistComplemento(PersistAction persistAction, String mensage) {
        System.out.println("persist: " + persistAction + " | " + listaCfdis);
        if (listaCfdis != null) {
            try {
                if (persistAction != PersistAction.DELETE) {
                    RnGcCfdisTbl cfdiPPD = new RnGcCfdisTbl();
                    for (int i = 0; i < listaCfdis.size(); i++) {
                        cfdiPPD = listaCfdis.get(i);
                        cfdiPPD.setSaldoPagar(0.0);
                        cfdiPPD.setMontoPago(0.0);
                        cfdiPPD.setSaldoPagado(cfdiPPD.getSaldoInsoluto());
                        cfdisFacade.edit(cfdiPPD);
                        cfdiPPD = new RnGcCfdisTbl();
                    }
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
    }

    public boolean impLocalLinea(RnGcCfdisLineasTbl linea) {
        boolean valor = false;
        if (listaImpuestosCfdis != null) {
            for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                if (listaImpuestosCfdis.get(i).getCfdisLineasId().equals(linea)) {
                    valor = true;
                    break;
                }
            }
        }
        return valor;
    }

    public List<RnGcFolioserieTbl> obtenerFolioPorUsuarioSerie(String serie) {
        System.out.println("Serie: " + serie);
        if (!serie.isEmpty()) {
            usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            itemsFolio = folioSerieFacade.folioPorUsuarioSerie(usuario, serie);
        } else {
            itemsFolio = null;
        }
        return itemsFolio;
    }

    public void buscarCfdi() {
        if (cfdiUuid != null) {
            cfdi2 = cfdiUuid;
        }
        cfdiUuid = null;
    }

    public void buscarCliente() {
        if (personas2 != null) {
            trabajador = trabajador2; //RFC
        } else {
            if (personas3 != null) { //Nombre
                trabajador = trabajador3;
            }
        }
        if (!personas.getNombre().equals("-") && !personas.getRfc().equals("-")) {
            if (usuarioFirmado.esAdministrador()) {
                JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha aactualizado");
            } else {
                if (!obtenerClientes(personas.getRfc().toUpperCase())) {
                    personas.setRfc(personas.getRfc().toUpperCase());
                    personas.setNombre(iniMayusculas(personas.getNombre()));
                    personas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                    personas.setTipoPersona("Cliente");
                    personas.setFechaCreacion(new Date());
                    personas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                    personas.setUltimaFechaActualizacion(new Date());
                    personas.setTipoPersonaId(tiposPersonasFacade.obtenerTipoPersona("Cliente"));
                    personas.setUsuarioId(usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()));
                    personas.setNoInt(personas.getNoInt());
                    personasFacade.edit(personas);
                    JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha guardado");
                } else {
                    JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha actualizado");
                }
            }
        } else {
            JsfUtil.addSuccessMessage("No se ha ingresado datos del receptor");
        }
        System.out.println("listaUsuarios: " + listaUsuarios);
        List<RnGcUsuariosTbl> usuario = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setRfcEmisor(usuario.get(0).getRfc());
        cfdisId.setNombreEmisor(usuario.get(0).getNombreCompleto());
        JsfUtil.addSuccessMessage("El emisor es: " + usuario.get(0).getRfc());
        personas2 = null;
        personas3 = null;
    }

    public void buscarTrabajadores() {
        if (trabajador2 != null) {
            trabajador = trabajador2; //RFC
        } else {
            if (trabajador3 != null) { //Nombre
                trabajador = trabajador3;
            }
        }
        System.out.println("trabajador: " + trabajador + " | " + trabajador2 + " | " + trabajador3);
        trabajador2 = null;
        trabajador3 = null;
    }

    public void guardarCliente(RnGcPersonasTbl personaId) {
        listaPersonas = personasFacade.obtenerCreadoPor(usuarioFirmado.obtenerIdUsuario());
        for (int i = 0; i < listaPersonas.size(); i++) {
            if (listaPersonas.get(i).getRfc().equals(personaId.getRfc())) {
                System.out.println("El cliente ya existe");
                break;
            } else {

                personasFacade.edit(personaId);
                System.out.println("Cliente " + personaId + " guardado");
            }
        }
    }

    public void buscarProdServ() {
        if (producServicio2 != null) {
            producServicio = producServicio2;
            lineas.setClaveProdServ(producServicio.getClaveProductServ());
            lineas.setNoIdentificacion(producServicio.getNoIdentificacion());
            lineas.setClaveUnidad(producServicio.getClaveUnidad());
            lineas.setUnidad(producServicio.getUnidad());
            lineas.setDescripcion(producServicio.getDescripcion());
            lineas.setValorUnit(producServicio.getValorunitario());
            lineas.setTipoImpuesto(producServicio.getTipoImpuesto());
            lineas.setImpuesto(producServicio.getImpuesto());
            lineas.setTipoFactor(producServicio.getTipofactor());
            lineas.setTipoTasa(producServicio.getTipoTasa());
            System.out.println(lineas.getClaveProdServ() + " | " + lineas.getNoIdentificacion() + " | " + lineas.getClaveUnidad()
                    + " | " + lineas.getUnidad() + " | " + lineas.getDescripcion() + " | " + lineas.getValorUnit()
                    + " | " + lineas.getTipoImpuesto() + " | " + lineas.getImpuesto() + " | " + lineas.getTipoFactor()
                    + " | " + lineas.getTipoTasa());
            if (producServicio2.getTipoImpuesto2() != null) {
                lineas.setTipoImpuesto2(producServicio2.getTipoImpuesto2());
                lineas.setImpuesto2(producServicio2.getImpuesto2());
                lineas.setTipoFactor2(producServicio2.getTipoFactor2());
                lineas.setTipoTasa2(producServicio2.getTipoTasa2());
                System.out.println(lineas.getTipoImpuesto2() + " | " + lineas.getImpuesto2()
                        + " | " + lineas.getTipoFactor2() + " | " + lineas.getTipoTasa2());
            }
            if (producServicio2.getTipoImpuesto3() != null) {
                lineas.setTipoImpuesto3(producServicio2.getTipoImpuesto3());
                lineas.setImpuesto3(producServicio2.getImpuesto3());
                lineas.setTipoFactor3(producServicio2.getTipoFactor3());
                lineas.setTipoTasa3(producServicio2.getTipoTasa3());
                System.out.println(lineas.getTipoImpuesto3() + " | " + lineas.getImpuesto3()
                        + " | " + lineas.getTipoFactor3() + " | " + lineas.getTipoTasa3());
            }
            if (producServicio2.getTipoImpuesto4() != null) {
                lineas.setTipoImpuesto4(producServicio2.getTipoImpuesto4());
                lineas.setImpuesto4(producServicio2.getImpuesto4());
                lineas.setTipoFactor4(producServicio2.getTipoFactor4());
                lineas.setTipoTasa4(producServicio2.getTipoTasa4());
                System.out.println(lineas.getTipoImpuesto4() + " | " + lineas.getImpuesto4()
                        + " | " + lineas.getTipoFactor4() + " | " + lineas.getTipoTasa4());
            }
        }
        producServicio2 = null;
    }

    /**
     * E7: manda el PDF y el XML timbrados al receptor con el servicio único de correo
     * ({@code mail/RNGC}); ya no hay cuenta ni contraseña en el código.
     */
    public void enviarCorreo(RnGcArchivosTbl archivoId) {
        System.out.println("Persona E-mails: " + personas.getEmail() + " | " + personas.getEmail2());
        if (personas.getEmail() != null && personas.getEmail().contains("@")) {
            List<String> correos = new ArrayList<>();
            correos.add(personas.getEmail());
            if (personas.getEmail2() != null && personas.getEmail2().contains("@") && !"-".equals(personas.getEmail2())) {
                correos.add(personas.getEmail2());
            }
            String texto = "Factura timbrada correctamente.\n\n" + ServicioCorreo.leyendaCfdi(cfdisId.getNombreEmisor());
            List<ServicioCorreo.Adjunto> adjuntos = new ArrayList<>();
            adjuntos.add(new ServicioCorreo.Adjunto("archivoPdf.pdf", "application/pdf", archivoId.getArchivoPdf()));
            adjuntos.add(new ServicioCorreo.Adjunto("xmlTimbrado.xml", "text/xml", archivoId.getArchivoXml()));
            try {
                servicioCorreo.enviarConAdjuntos(correos, cfdisId.getNombreEmisor(), cfdisId.getNombreEmisor(), texto, adjuntos);
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Archivos enviados al correo " + personas.getEmail()));
            } catch (MessagingException | RuntimeException ex) {
                Logger.getLogger(FacturarNominaController.class.getName()).log(Level.WARNING, "No se pudo enviar el correo de la nómina", ex);
                FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Error al enviar correo"));
            }
        } else {
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("El correo " + personas.getEmail() + " no es válido"));
        }
    }

    public List<RnGcTimbresTbl> obtenerTimbres() {
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        listaTimbres = timbresFacade.listaTimbresUsuario(usuario);
        System.out.println("listaTimbres: " + listaTimbres);
        return listaTimbres;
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

    public List<RnGcCfdisTbl> getListaCfdis() {
        if (listaCfdis == null) {
            this.listaCfdis = new ArrayList<>();
        }
        return listaCfdis;
    }

    public void setListaCfdis(List<RnGcCfdisTbl> listaCfdis) {
        this.listaCfdis = listaCfdis;
    }

    public void agregarFactura() {
        System.out.println("agregarFactura");
        if (cfdi2 != null) {
            System.out.println("calculo: " + montoTotal + " | " + monto);
            if (montoTotal <= monto) {
                System.out.println("calculo2: " + montoTotal + " | " + monto);
                System.out.println(cfdi2.getSaldoPagar() + " | " + cfdi2.getSaldoPagado() + " | " + cfdi2.getSaldoInsoluto() + " | " + cfdi2.getCantidadPagada());
                cfdi2.setSaldoInsoluto(cfdi2.getSaldoPagado() - cfdi2.getCantidadPagada());
                cfdi2.setId((int) (Math.random() * 999999999));

                listaCfdis.add(cfdi2);
            } else {
                montoTotal -= saldoPagar;
                System.out.println("montoTotal: " + montoTotal);
                JsfUtil.addErrorMessage("No se agrego la factura se ha excedido el monto de pago");
            }
        } else {
            JsfUtil.addErrorMessage("no se pudo agregar la factura");
        }
        saldoPagar = 0.0;
        parcialidad = 0;
        saldoIinsoluto = 0.0;
        cfdi2 = new RnGcCfdisTbl();
        System.out.println("Fina agregarFactura");
    }

    public List<RnGcCfdisTbl> prepareCfdi2() {
        System.out.println("prepareCfdis2: " + cfdi2 + " | " + cfdisId);
        cfdi2 = new RnGcCfdisTbl();
        listaCfdisSeleccion = cfdisFacade.obtenerCfdisParaComplementos(cfdisId.getRfcReceptor());
        System.out.println("prepareCfdis22: " + cfdi2 + " | " + cfdisId + " | " + listaCfdisSeleccion);
        return listaCfdisSeleccion;
    }

    public List<RnGcCfdisTbl> prepararListaCfdi2() {
        cfdi2 = new RnGcCfdisTbl();
        listaCfdisSeleccion = cfdisFacade.obtenerCfdisParaComplementos(cfdisId.getRfcReceptor());
        System.out.println("prepararListaCfdi2 Fin");
        return listaCfdisSeleccion;
    }

    public void eliminarDocsRelacionados() {
        System.out.println("listaCfdis: " + listaCfdis.size() + " | " + cfdiUuid);
        listaCfdis.remove(cfdiUuid);
        cfdiUuid = new RnGcCfdisTbl();
        System.out.println("listaCfdis2: " + listaCfdis.size() + " | " + cfdiUuid);
    }

    public void eliminarRelacionados() {
        System.out.println("listaCfdisRelacionados: " + listaCfdisRelacionados.size() + " | " + cfdiRelacionado);
        listaCfdisRelacionados.remove(cfdiRelacionado);
        cfdiRelacionado = new RnGcCfdisTbl();
        System.out.println("listaCfdisRelacionados2: " + listaCfdisRelacionados.size() + " | " + cfdiRelacionado);
    }

    public void eliminarComplemento() {
        System.out.println("listaComplemntosPago: " + listaCfdis.size() + " | " + cfdiRelacionado);
        listaCfdis.remove(cfdiRelacionado);
        cfdiRelacionado = new RnGcCfdisTbl();
        System.out.println("listaCfdisRelacionados2: " + listaCfdis.size() + " | " + cfdiRelacionado);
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

    public void agregarComplementoPago() {
        System.out.println("agregarComplementoPago1: " + cfdiRelacionado.getUuid());
        if (cfdiRelacionado != null) {
            listaCfdis.add(cfdiRelacionado);
            cfdiRelacionado = new RnGcCfdisTbl();
            System.out.println("agregarComplementoPago2: " + cfdiRelacionado);
        } else {
            JsfUtil.addErrorMessage("No se pudo agregar el CFDI");
        }
    }

    public void prepareRelacionado() {
        cfdiRelacionado = new RnGcCfdisTbl();
    }

    public void onCellEdit(CellEditEvent event) {
        Object oldValue = event.getOldValue();
        Object newValue = event.getNewValue();

        if (newValue != null && !newValue.equals(oldValue)) {
            FacesMessage msg = new FacesMessage(FacesMessage.SEVERITY_INFO, "Valor Cambiado", "Old: " + oldValue + ", New:" + newValue);
            FacesContext.getCurrentInstance().addMessage(null, msg);
        }
    }

    public Double saldosInsolutos(Double salgoPagado1) {
        Double saldoInsoluto = 0.0;
        if (salgoPagado1 != null) {
            for (int i = 0; i < listaCfdis.size(); i++) {
                System.out.println("listaCfdis: " + listaCfdis.get(i).getSaldoPagar());
            }
        }
        return saldoInsoluto;
    }

    public Double calcularSaldoInsoluto(Double saldoPagado) {
        Double saldoInsoluto = 0.0;
        if (saldoPagado != null) {
            saldoInsoluto = cfdiRelacionado.getSaldoInsoluto() - cfdiRelacionado.getSaldoPagar();
        } else {
            saldoInsoluto = cfdiRelacionado.getSaldoInsoluto();
        }
        System.out.println("saldoInsoluto: " + saldoInsoluto);
        return saldoInsoluto;
    }

    public void verConcepto() {
        System.out.println(lineas.getCantidad() + " | " + lineas.getClaveProdServ()
                + " | " + lineas.getNoIdentificacion() + " | " + lineas.getClaveUnidad()
                + " | " + lineas.getUnidad() + " | " + lineas.getDescripcion()
                + " | " + lineas.getValorUnit() + " | " + lineas.getTipoImpuesto()
                + " | " + lineas.getImpuesto() + " | " + lineas.getTipoFactor()
                + " | " + lineas.getTipoTasa() + " | " + lineas.getImporteimpuesto()
                + " | " + lineas.getDescuento());
    }

    public void verDatos() {
        if (iva16() > 0.0) {
            System.out.println("Total IVA16: " + iva16());
        }
        if (iva8() > 0.0) {
            System.out.println("Total IVA8: " + iva8());
        }
        if (iva0()) {
            System.out.println("IVA0: " + iva0());
        }
    }

    public Double iva16() {
        Double iva16 = 0.0;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(16.0)) {
                    iva16 += cfdisLineas.get(i).getImporteimpuesto();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(0.16)) {
                    iva16 += cfdisLineas.get(i).getImporteimpuesto();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(16.0)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto2();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(0.16)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto2();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(16.0)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto3();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(0.16)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto3();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(16.0)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto4();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(0.16)) {
                    iva16 += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return iva16;
    }

    public boolean iva0() {
        Double iva0 = 0.0;
        boolean valor = false;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteimpuesto();
                    valor = true;
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteimpuesto();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto2();
                    valor = true;
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto2();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto3();
                    valor = true;
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto3();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto4();
                    valor = true;
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto4();
                    valor = true;
                }
            }
        }
        return valor;
    }

    public Double iva8() {
        Double iva8 = 0.0;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(8.0)) {
                    iva8 += cfdisLineas.get(i).getImporteimpuesto();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(0.08)) {
                    iva8 += cfdisLineas.get(i).getImporteimpuesto();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(8.0)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto2();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(0.08)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto2();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(8.0)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto3();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(0.08)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto3();
                }
            }
            if (cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4() > 1.0) {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(8.0)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto4();
                }
            } else {
                if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002")
                        && cfdisLineas.get(i).getTipoFactor4() != null && cfdisLineas.get(i).getTipoFactor4().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4().equals(0.08)) {
                    iva8 += cfdisLineas.get(i).getImporteImpuesto4();
                }
            }
        }
        return iva8;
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

    public Double calcularsaldoInsoluto(Double saldoPagado, Double saldoAnterior) {
        monto = cfdisId.getMontoPago();
        Double cantidadPagada = 0.0;
        if (saldoPagado > 0.0) {
            System.out.println(saldoAnterior + " | " + saldoPagado);
            montoTotal += saldoPagado;
            if (monto != null) {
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
        }
        System.out.println("Insoluto: " + cfdi2.getSaldoInsoluto());
        System.out.println("listaCfdisSeleccion: " + (listaCfdisSeleccion != null) + " | " + listaCfdisSeleccion + " | " + personas.getRfc());
        listaCfdisSeleccion = cfdisFacade.obtenerCfdisParaComplementos(personas.getRfc());
        System.out.println("listaCfdisSeleccion2: " + (listaCfdisSeleccion != null) + " | " + listaCfdisSeleccion + " | " + personas.getRfc());
        return saldoIinsoluto;
    }

    public void listaCfdis1() {
        if (listaCfdis != null) {
            for (int i = 0; i < listaCfdis.size(); i++) {
                System.out.println("PRUEBA: " + listaCfdis.get(i).getSaldoPagar() + " | " + listaCfdis.get(i).getSaldoPagado() + " | " + listaCfdis.get(i).getSaldoInsoluto() + " | " + listaCfdis.get(i).getCantidadPagada());
            }
        }
        if (cfdisLineas != null) {
            for (int a = 0; a < cfdisLineas.size(); a++) {
                System.out.println("cfdisLineas: " + cfdisLineas.get(a).getClaveProdServ());
            }
        }
        crearFirmas();
        System.out.println("Firmas: " + firmas.getCargo1() + " | " + firmas.getNombre1() + " | " + firmas.getCargo2() + " | " + firmas.getNombre2()
                + " | " + firmas.getCargo3() + " | " + firmas.getNombre3() + " | " + firmas.getCargo4() + " | " + firmas.getNombre4()
                + " | " + firmas.getCargo5() + " | " + firmas.getNombre5() + " | " + firmas.getCreadoPor() + " | " + firmas.getFechaCreacion()
                + " | " + firmas.getUltimaActualizacionPor() + " | " + firmas.getUltimaFechaActualizacion());
    }

    public Double getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(Double montoTotal) {
        this.montoTotal = montoTotal;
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

    public void prepareImpLocal() {
        this.listaImpuestosCfdisXLinea = new ArrayList<>();
        impLocales = new RnGcImpuestosLocalesTbl();
        impLocales2 = new RnGcImpuestosLocalesTbl();
        impuestosCfdis = new RnGcImpuestosCfdisTbl();
        if (listaImpuestosCfdis != null) {
            System.out.println("if");
            for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                if (listaImpuestosCfdis.get(i).getCfdisLineasId().equals(selectedLinea));
                this.listaImpuestosCfdisXLinea.add(listaImpuestosCfdis.get(i));
            }
        }
    }

    public void buscarImpLocal() {
        if (impLocales != null) {
            impLocales2 = impLocales;
        }
        impLocales = new RnGcImpuestosLocalesTbl();
    }

    public Double importeImpuestoCfdis(Double tasaCuota) {
        Double importeImpuestoCfdis = 0.0;
        if (tasaCuota != null) {
            if (tasaCuota < 1.0) {
                importeImpuestoCfdis = (Double.parseDouble(calcularSubtotal()) * tasaCuota);
            } else {
                importeImpuestoCfdis = (Double.parseDouble(calcularSubtotal()) * (tasaCuota / 100));
            }
        }
        return importeImpuestoCfdis;
    }

    public Double importeImpuestoCfdis2(RnGcCfdisLineasTbl linea, Double tasaCuota) {
        Double importeImpuestoCfdis = 0.0;
        Double importe = 0.0;
        if (impuestosCfdis == null) {
            this.impuestosCfdis = new RnGcImpuestosCfdisTbl();
        }
        importe = linea.getImporte();
        System.out.println("importe: " + importe);
        if (tasaCuota != null) {
            if (tasaCuota > 1.0) {
                importeImpuestoCfdis = importe * (tasaCuota / 100);
                impuestosCfdis.setImporte(importeImpuestoCfdis);
                impuestosCfdis.setCfdisLineasId(linea);
            } else {
                importeImpuestoCfdis = importe * tasaCuota;
                impuestosCfdis.setImporte(importeImpuestoCfdis);
                impuestosCfdis.setCfdisLineasId(linea);
            }
        }
        System.out.println("importeImpuestoCfdis: " + importeImpuestoCfdis);
        return importeImpuestoCfdis;
    }

    public void agregarImpuestosCfdis() {
        if (!obtenerImpuestosLocales()) {
            impLocales2.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            impLocales2.setFechaCreacion(new Date());
            impLocales2.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            impLocales2.setUltimaFechaActualizacion(new Date());
            impLocales2.setId((int) (Math.random() * 999999999));
            impLocalesFacade.edit(impLocales2);
        }
        if (listaImpuestosCfdis == null) {
            this.listaImpuestosCfdis = new ArrayList<>();
        }
        impuestosCfdis.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        impuestosCfdis.setFechaCreacion(new Date());
        impuestosCfdis.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        impuestosCfdis.setUltimaFechaActualizacion(new Date());
        impuestosCfdis.setImpuestosLocalesId(impLocales2);
        impuestosCfdis.setId((int) (Math.random() * 999999999));
        listaImpuestosCfdis.add(impuestosCfdis);
        listaImpuestosCfdisXLinea.add(impuestosCfdis);
        System.out.println("impuestosCfdis: " + impuestosCfdis.getImporte() + " | " + impuestosCfdis.getImpuestosLocalesId()
                + " | " + impuestosCfdis.getCreadoPor() + " | " + impuestosCfdis.getFechaCreacion()
                + " | " + impuestosCfdis.getUltimaActualizacionPor() + " | " + impuestosCfdis.getUltimaFechaActualizacion()
                + " | " + impuestosCfdis.getCfdisLineasId().getBase());
        impuestosCfdis = new RnGcImpuestosCfdisTbl();
        impLocales2 = new RnGcImpuestosLocalesTbl();
        calcularTotal();
    }

    public boolean obtenerImpuestosLocales() {
        boolean valor = false;
        listaImpLocales = impLocalesFacade.obtenerImpLocalesXUsuario(usuarioFirmado.obtenerIdUsuario());
        if (listaImpLocales.size() > 0) {
            for (int i = 0; i < listaImpLocales.size(); i++) {
                if (impLocales2.getNombreImpuesto().equals(listaImpLocales.get(i).getNombreImpuesto())) {
                    valor = true;
                    break;
                }
            }
        }
        return valor;
    }

    public void editarImpCfdis() {
        System.out.println("impuestosCfdis: " + impuestosCfdis.getImpuestosLocalesId() + " | " + impuestosCfdis.getImporte() + " | " + impuestosCfdis.getCfdisLineasId()
                + " | " + impuestosCfdis.getCfdisLineasId().getBase());
        impuestosCfdis.setImporte(impuestosCfdis.getImporte());
        listaImpuestosCfdisXLinea.remove(impuestosCfdis);
        listaImpuestosCfdis.remove(impuestosCfdis);
        listaImpuestosCfdisXLinea.add(impuestosCfdis);
        listaImpuestosCfdis.add(impuestosCfdis);
        System.out.println("impuestosCfdis2: " + impuestosCfdis.getImpuestosLocalesId() + " | " + impuestosCfdis.getImporte() + " | " + impuestosCfdis.getCfdisLineasId()
                + " | " + impuestosCfdis.getCfdisLineasId().getBase());
        calcularTotal();
    }

    public void eliminarImpCfdis() {
        System.out.println("listaImpuestosCfdis: " + listaImpuestosCfdis.size() + " | " + listaImpuestosCfdisXLinea.size());
        listaImpuestosCfdis.remove(impuestosCfdis);
        listaImpuestosCfdisXLinea.remove(impuestosCfdis);
        System.out.println("listaImpuestosCfdis2: " + listaImpuestosCfdis.size() + " | " + listaImpuestosCfdisXLinea.size());
    }

    public void guardarRegistros() {
        System.out.println("guardarRegistros");
        cfdisId.setRfcReceptor(personas.getRfc());
        cfdisId.setNombreReceptor(personas.getNombre());
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
        System.out.println("cfdisId: " + cfdisId);
        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
        for (int i = 0; i < cfdisLineas.size(); i++) {
            cfdisLineas.get(i).setCfdisId(cfdisId);
            lineasCfdisFacade.edit(cfdisLineas.get(i));
            System.out.println("cfdisLineas: " + cfdisLineas.get(i).getId());
        }
        /*cfdisId.setRfcReceptor(personas.getRfc());
        cfdisId.setNombreReceptor(personas.getNombre());
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
        System.out.println("cfdisId: " + cfdisId);
        for (int i = 0; i < cfdisLineas.size(); i++) {
            cfdisLineas.get(i).setCfdisId(cfdisId);
            lineas = lineasCfdisFacade.refreshFromDB(cfdisLineas.get(i));
            for (int j = 0; j < listaImpuestosCfdis.size(); j++) {
                if (listaImpuestosCfdis.get(j).getCfdisLineasId().getDescripcion().equals(lineas.getDescripcion())) {
                    RnGcImpuestosCfdisTbl get = listaImpuestosCfdis.get(j);
                    get.setCfdisLineasId(lineas);
                    get = impCfdisFacade.refreshFromDB(get);
                    System.out.println("impuestosCfdis: " + impuestosCfdis.getCfdisLineasId() + " | " + impuestosCfdis + " | " + listaImpuestosCfdis.size());
                    get = new RnGcImpuestosCfdisTbl();
                }
            }
            System.out.println("lineas: " + lineas);
            lineas = new RnGcCfdisLineasTbl();
        }
        cfdisId = new RnGcCfdisTbl();
        /*for(int i = 0; i < listaImpuestosCfdis.size(); i++) {
            RnGcImpuestosCfdisTbl get = listaImpuestosCfdis.get(i);
            impuestosCfdis = impCfdisFacade.refreshFromDB(get);
            System.out.println("impuestosCfdis: " + impuestosCfdis.getCfdisLineasId() + " | " + impuestosCfdis + " | " + listaImpuestosCfdis.size());
        }
        impuestosCfdis = new RnGcImpuestosCfdisTbl();*/
    }

    public List<RnGcImpuestosCfdisTbl> listaImpCfdis() {
        System.out.println("selectedLinea: " + selectedLinea.getId());
        for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
            if (listaImpuestosCfdis.get(i).getCfdisLineasId().getId().equals(selectedLinea.getId())) {
                listaImpuestosCfdisXLinea.add(listaImpuestosCfdis.get(i));
            }
        }
        return listaImpuestosCfdisXLinea;
    }

    public void selectedLineaImpCfdiLinea(RnGcCfdisLineasTbl selected) {
        System.out.println("selected: " + selected);
    }

    public List<RnGcImpuestosCfdisTbl> prepareImpuestoCfdis(RnGcCfdisLineasTbl lineaId) {
        System.out.println("selectedLineas: " + lineaId + " | " + listaImpuestosCfdisXLinea.size());
        this.listaImpuestosCfdisXLinea = new ArrayList<>();
        System.out.println("listaImpuestosCfdisXLinea: " + listaImpuestosCfdisXLinea.size());
        for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
            if (listaImpuestosCfdis.get(i).getCfdisLineasId().equals(selectedLinea)) {
                System.out.println("listaImpuestosCfdis: " + listaImpuestosCfdis.get(i) + " | " + listaImpuestosCfdis.get(i).getCfdisLineasId());
                listaImpuestosCfdisXLinea.add(listaImpuestosCfdis.get(i));
            }
        }
        return listaImpuestosCfdisXLinea;
    }

    public void iniciarListaImpLocal() {
        System.out.println("iniciarListaImpLocal");
        listaImpuestosCfdisXLinea = new ArrayList<>();
    }

    public List<RnGcCfdisTbl> listaCfdisAgregados() {
        listaCfdis = listaCfdisSeleccion;
        System.out.println("listaCfdis: " + listaCfdis + " | " + listaCfdisSeleccion);
        return listaCfdis;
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
        System.out.println("Str: " + new String(array));
        return new String(array);
    }

    public String iniMayusculas(String nombre) {
        char[] caracteres = null;
        if (nombre != null) {
            nombre = nombre.toLowerCase();
            caracteres = nombre.toCharArray();
            caracteres[0] = Character.toUpperCase(caracteres[0]);
            for (int i = 0; i < nombre.length() - 2; i++) {
                if (caracteres[i] == ' ' || caracteres[i] == '.' || caracteres[i] == ',') {
                    caracteres[i + 1] = Character.toUpperCase(caracteres[i + 1]);
                }
            }
        }
        return new String(caracteres);
    }

    public byte[] obtenerImagen() {
        RnGcUsuariosTbl usuarioId = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        RnGcImagenesTbl imagenId = imagenesFacade.obtenerImagenPorRFC(usuarioId.getRfc());
        if (imagenId == null) {
            imagenId = imagenesFacade.obtenerImagenPorRFC("ADMINISTRADOR");
        }
        return imagenId == null ? null : imagenId.getFoto(); // sin logo, el impreso deja el espacio en blanco
    }

    public RnGcTrabajadoresTbl getTrabajador() {
        return trabajador;
    }

    public void setTrabajador(RnGcTrabajadoresTbl trabajador) {
        this.trabajador = trabajador;
    }

    public RnGcTrabajadoresTbl getTrabajador2() {
        return trabajador2;
    }

    public void setTrabajador2(RnGcTrabajadoresTbl trabajador2) {
        this.trabajador2 = trabajador2;
    }

    public RnGcTrabajadoresTbl getTrabajador3() {
        return trabajador3;
    }

    public void setTrabajador3(RnGcTrabajadoresTbl trabajador3) {
        this.trabajador3 = trabajador3;
    }

    public List<RnGcTrabajadoresTbl> getListaTrabajadores() {
        if (listaTrabajadores == null) {
            this.listaTrabajadores = new ArrayList<>();
        }
        return listaTrabajadores;
    }

    public void setListaTrabajadores(List<RnGcTrabajadoresTbl> listaTrabajadores) {
        this.listaTrabajadores = listaTrabajadores;
    }

    public List<RnGcTrabajadoresTbl> getListaTrabajadoresAux() {
        if (listaTrabajadoresAux == null) {
            this.listaTrabajadoresAux = new ArrayList<>();
        }
        return listaTrabajadoresAux;
    }

    public void setListaTrabajadoresAux(List<RnGcTrabajadoresTbl> listaTrabajadoresAux) {
        this.listaTrabajadoresAux = listaTrabajadoresAux;
    }

    public void agregarTrabajadores() {
        System.out.println("listasTrabajadores1: " + listaTrabajadoresAux + " | " + listaTrabajadores);
        listaTrabajadores = listaTrabajadoresAux;
        listaTrabajadoresAux = new ArrayList<>();
        System.out.println("listasTrabajadores2: " + listaTrabajadoresAux + " | " + listaTrabajadores);
    }

}
