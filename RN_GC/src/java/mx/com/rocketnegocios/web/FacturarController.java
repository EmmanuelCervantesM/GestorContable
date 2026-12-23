package mx.com.rocketnegocios.web;

import com.sefactura.pac.client.RespuestaTimbrado;
import com.sefactura.pac.client.Sefactura;
//import com.sun.javafx.binding.StringFormatter;
import mx.com.rocketnegocios.util.FacturaGlobal;
import mx.com.rocketnegocios.util.Pedimento;
import mx.com.rocketnegocios.util.PlazoPago;
import mx.com.rocketnegocios.util.RfcGenerico;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.Normalizer;
import java.text.NumberFormat;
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
import mx.com.rocketnegocios.util.MercanciaCartaPorte;
import mx.com.rocketnegocios.util.UsuarioFirmado;
import mx.com.rocketnegocios.web.util.JsfUtil;
import org.w3c.dom.Attr;
import org.w3c.dom.Element;
import org.w3c.dom.Document;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.math.BigDecimal;
import mx.com.rocketnegocios.util.ImpuestosPago20;
import java.util.Random;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.faces.application.FacesMessage;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.event.ActionEvent;
import javax.mail.MessagingException;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import mx.com.rocketnegocios.beans.RnGcArchivosTblFacade;
import mx.com.rocketnegocios.beans.ServicioCorreo;
import mx.com.rocketnegocios.util.ImagenesImpreso;
import mx.com.rocketnegocios.util.PacSimulado;
import mx.com.rocketnegocios.util.PagoPdf;
import mx.com.rocketnegocios.util.RespuestaPac;
import mx.com.rocketnegocios.util.TimbradoUtil;
import mx.com.rocketnegocios.util.CartaPortePdf;
import mx.com.rocketnegocios.util.CartaPorteXml;
import mx.com.rocketnegocios.util.ValidadorXsd;
import mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade;
import mx.com.rocketnegocios.entities.RnGcArchivosTbl;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import org.apache.commons.ssl.PKCS8Key;
import org.w3c.dom.NodeList;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sound.midi.Soundbank;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import mx.com.rocketnegocios.beans.RnGcCatalogosusosTblFacade;
import mx.com.rocketnegocios.beans.RnGcComplementosFacade;
import mx.com.rocketnegocios.beans.RnGcCpCartaPorteTblFacade;
import mx.com.rocketnegocios.beans.RnGcCpOrigendestinoTblFacade;
import mx.com.rocketnegocios.beans.RnGcCodigospostalesTblFacade;
import mx.com.rocketnegocios.beans.RnGcCpProductosDestinosTblFacade;
import mx.com.rocketnegocios.beans.RnGcCpUnidadesParteTransporteTblFacade;
import mx.com.rocketnegocios.beans.RnGcDireccionesTblFacade;
import mx.com.rocketnegocios.beans.RnGcDocumentosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcExportacionTblFacade;
import mx.com.rocketnegocios.beans.RnGcFirmasTblFacade;
import mx.com.rocketnegocios.beans.RnGcFolioserieTblFacade;
import mx.com.rocketnegocios.beans.RnGcFormaspagosTblFacade;
import mx.com.rocketnegocios.beans.RnGcImagenesTblFacade;
import mx.com.rocketnegocios.beans.RnGcImpuestosCfdisTblFacade;
import mx.com.rocketnegocios.beans.RnGcImpuestosLocalesTblFacade;
import mx.com.rocketnegocios.beans.RnGcMonedasTblFacade;
import mx.com.rocketnegocios.beans.RnGcObjetoimpuestoTblFacade;
import mx.com.rocketnegocios.beans.RnGcPagosRelacionadosTblFacade;
import mx.com.rocketnegocios.beans.RnGcProductserviciosTblFacade;
import mx.com.rocketnegocios.beans.RnGcRegimenUsoTblFacade;
import mx.com.rocketnegocios.beans.RnGcRegimenfiscalTblFacade;
import mx.com.rocketnegocios.beans.RnGcTimbresTblFacade;
import mx.com.rocketnegocios.beans.RnGcTiporelacionTblFacade;
import mx.com.rocketnegocios.entities.RnGcCatalogosusosTbl;
import mx.com.rocketnegocios.entities.RnGcCpCartaPorteTbl;
import mx.com.rocketnegocios.entities.RnGcCpOrigendestinoTbl;
import mx.com.rocketnegocios.entities.RnGcCpUnidadesParteTransporteTbl;
import mx.com.rocketnegocios.entities.RnGcDireccionesTbl;
import mx.com.rocketnegocios.entities.RnGcDocumentosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcFirmasTbl;
import mx.com.rocketnegocios.entities.RnGcFolioserieTbl;
import mx.com.rocketnegocios.entities.RnGcFormaspagosTbl;
import mx.com.rocketnegocios.entities.RnGcImagenesTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcImpuestosLocalesTbl;
import mx.com.rocketnegocios.entities.RnGcMonedasTbl;
import mx.com.rocketnegocios.entities.RnGcObjetoimpuestoTbl;
import mx.com.rocketnegocios.entities.RnGcPagosRelacionadosTbl;
import mx.com.rocketnegocios.entities.RnGcProductserviciosTbl;
import mx.com.rocketnegocios.entities.RnGcRegimenUsoTbl;
import mx.com.rocketnegocios.entities.RnGcRegimenfiscalTbl;
import mx.com.rocketnegocios.entities.RnGcTimbresTbl;
import mx.com.rocketnegocios.entities.RnGcTiporelacionTbl;
import mx.com.rocketnegocios.web.util.JsfUtil.PersistAction;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import org.primefaces.event.CellEditEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import mx.com.rocketnegocios.entities.RnGcComplementos;
import mx.com.rocketnegocios.entities.RnGcCpProductosDestinosTbl;
import mx.com.rocketnegocios.entities.RnGcDatosalumnoTbl;
//import sun.misc.BASE64Decoder;
import java.io.InputStreamReader;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.annotation.PostConstruct;
import javax.xml.transform.OutputKeys;
import mx.com.rocketnegocios.beans.RnGcPeriodosTblFacade;
import mx.com.rocketnegocios.entities.RnGcPeriodosTbl;
import org.primefaces.PrimeFaces;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.util.TipoCambioBanxico;

@SessionScoped
@Named("facturarContoller")
public class FacturarController implements Serializable {

    /**
     * CTR-03 (v2.27): umbral unico para el repintado en rojo del footer y
     * para el banner de aviso (timbres restantes y dias antes de vencer un
     * certificado).
     */
    private static final int UMBRAL_ALERTA_TIMBRES_CERT = 10;

    private static final String ORIGINAL
            = "ÁáÉéÍíÓóÚúÑñÜü";
    private static final String REPLACEMENT
            = "AaEeIiOoUuNnUu";

    public FacturarController() {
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

    /** R4: correo de las facturas con la cuenta global ({@code mail/RNGC}). */
    @EJB
    private ServicioCorreo servicioCorreo;

    @EJB
    private RnGcCfdisTblFacade cfdisFacade;
    /** E5: consulta del catálogo de claves de producto/servicio del SAT al agregar un concepto. */
    @javax.persistence.PersistenceContext(unitName = "RN_GCPU")
    private javax.persistence.EntityManager em;
    @EJB
    private mx.com.rocketnegocios.beans.ListaNegraService listaNegraService;
    /** CTR-12: coincidencias del RFC receptor que se muestran en el aviso o en la confirmación. */
    private List<CoincidenciaListaNegra> alertaListaNegra = new ArrayList<>();
    /** CTR-12.2: cuenta o receptor con episodios abiertos sin resolución; los muestra la confirmación del timbrado. */
    private List<CoincidenciaListaNegra> sinResolucionListaNegra = new ArrayList<>();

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
    private RnGcFormaspagosTblFacade formaPagoFacade;

    @EJB
    private RnGcDireccionesTblFacade direccionFacade;

    @EJB
    private RnGcCpCartaPorteTblFacade porteFacade;

    @EJB
    private RnGcCpOrigendestinoTblFacade origenFacade;

    @EJB
    private RnGcCpUnidadesParteTransporteTblFacade parteTransporte;

    @EJB
    private RnGcRegimenUsoTblFacade regimenUsoFacade;

    @EJB
    private RnGcRegimenfiscalTblFacade regimenFacade;

    @EJB
    private RnGcCatalogosusosTblFacade usosFacade;

    @EJB
    private RnGcExportacionTblFacade exportacionFacade;

    @EJB
    private RnGcMonedasTblFacade monedaFacade;

    @EJB
    private RnGcTiporelacionTblFacade tipoRelFacade;

    @EJB
    private RnGcObjetoimpuestoTblFacade objetoImpFacade;

    @EJB
    private RnGcComplementosFacade ComplementosFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcMesesTblFacade mesesFacade;

    @EJB
    private mx.com.rocketnegocios.beans.RnGcPeriodicidadTblFacade periodicidadFacade;

    @EJB
    private RnGcCpProductosDestinosTblFacade productoDestinoFacade;

    @EJB
    private RnGcCodigospostalesTblFacade codigosPostalesFacade;
    
    @EJB 
    private RnGcPeriodosTblFacade periodosFacade;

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
    /** R1: el último timbrado salió bien, pero no se pudo generar su PDF. */
    private boolean pdfPendiente = false;
    /** El XML salió al PAC y no hubo respuesta que se pudiera leer: no se sabe si quedó timbrado. */
    private boolean respuestaPacIncierta;
    private List<FacesMessage> avisosTimbrado = new ArrayList<>();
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
    private List<TipoCambioBanxico.Opcion> opcionesTipoCambio = new ArrayList<>();
    private String tipoCambioPropuesto; // el que propuso Banxico para el pago, para no pisar uno escrito a mano
    private static final String USO_DEVOLUCIONES = "G02";
    private static final String FORMA_PAGO_NOVACION = "23";
    private static final String RELACION_NOTA_CREDITO = "1"; // en el catálogo local las claves van sin cero
    private String rfcDelUso; // receptor para el que se puso el uso de CFDI
    private RnGcCfdisTbl cfdiUuid = null;
    private List<RnGcCfdisTbl> listaCfdisRelacionados;
    /** Resultado de «Buscar Factura Guardada» y «Plantilla»; aparte, para no mezclarlo con los relacionados. */
    private List<RnGcCfdisTbl> facturasEncontradas;
    private List<RnGcCfdisTbl> facturasFiltradas; // lo que dejan los filtros de la tabla; se vacía con cada búsqueda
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
    private List<RnGcCfdisTbl> listaPPDsSeleccionado;
    private StreamedContent downLoadFile;
    private StreamedContent downLoadFile2;
    private StreamedContent downLoadFile3;
    private StreamedContent downLoadFile4;
    private List<RnGcCfdisTbl> filteredPPD;
    private RnGcFormaspagosTbl formaPago;
    private List<RnGcCfdisTbl> deleteSeleccionado;
    private String tipoComplemento = "CartaPorte";
    private double variable, variable2, variable3, cantidadProd;
    private Date variableFecha, variableFecha2, variableFecha3;
    private RnGcCpCartaPorteTbl cartaPorte;
    private List<RnGcCfdisLineasTbl> listaprod, productosSelec, listaprod1, listaprod2, listaprod3;
    private int nDestinos;
    private String tipoCartaPorte;
    private RnGcProductserviciosTbl productoSelecto;
    private RnGcPersonasTbl direccion0, direccion00, direccion000;
    private RnGcDireccionesTbl direccion1, direccion2, direccion3;
    private boolean dFactura = false, confirmacion = false;
    private RnGcCfdisLineasTbl productoSelec, productoSelec2, productoSelec3;
    private RnGcCpOrigendestinoTbl origenDestino;
    private List<RnGcCpOrigendestinoTbl> destinos;
    private RnGcDireccionesUsuariosTbl direccRemitente;
    private double baseT16 = 0.0, baseT8 = 0.0, baseT0 = 0.0;
    private List<RnGcFormaspagosTbl> formasPago;
    private String prodServicio = "-";
    private boolean complementoEscuela = false;
    private RnGcComplementos complementoE = new RnGcComplementos();
    private static final Locale ES_MX = new Locale("es", "MX");

    public void setComplementoEscuela(boolean complementoEscuela) {
        this.complementoEscuela = complementoEscuela;
    }

    public RnGcUsuariosTbl getUsuario() {
        return usuario;
    }

    public void setUsuario(RnGcUsuariosTbl usuario) {
        this.usuario = usuario;
    }

    public String getTipoCartaPorte() {
        return tipoCartaPorte;
    }

    public void setTipoCartaPorte(String tipoCartaPorte) {
        this.tipoCartaPorte = tipoCartaPorte;
    }

    public double getCantidadProd() {
        return cantidadProd;
    }

    public void setCantidadProd(double cantidadProd) {
        this.cantidadProd = cantidadProd;
    }

    public boolean isComplementoEscuela() {
        return complementoEscuela;
    }

    public String getProdServicio() {
        return prodServicio;
    }

    public void setProdServicio(String prodServicio) {
        this.prodServicio = prodServicio;
    }

    public List<RnGcFormaspagosTbl> getFormasPago() {
        if (formasPago == null || formasPago.isEmpty()) { // factura plantilla: el método ya viene elegido
            formasPago = cfdisId != null && "PPD".equals(cfdisId.getMetodoPago())
                    ? new ArrayList<>(java.util.Collections.singletonList(formaPagoFacade.obtenerFormaPagoXClave("99")))
                    : formaPagoFacade.findAll();
        }
        return formasPago;
    }

    public void setFormasPago(List<RnGcFormaspagosTbl> formasPago) {
        this.formasPago = formasPago;
    }

    public void configCartaPorte() {
        cartaPorte = new RnGcCpCartaPorteTbl();
        listaprod1 = new ArrayList<>();
        listaprod2 = new ArrayList<>();
        listaprod3 = new ArrayList<>();
        direccion1 = new RnGcDireccionesTbl();
        direccion2 = new RnGcDireccionesTbl();
        direccion3 = new RnGcDireccionesTbl();
        direccion0 = new RnGcPersonasTbl();
        direccion00 = new RnGcPersonasTbl();
        direccion000 = new RnGcPersonasTbl();
        cartaPorte.setClienteProveedorId(personas);
        cartaPorte.setNombreRemitente(cfdisId.getNombreEmisor());
        cartaPorte.setNombreDestinatario(personas.getNombre());
        cartaPorte.setRfcRemitente(cfdisId.getRfcEmisor());
        cartaPorte.setRfcDestinatario(personas.getRfc());
        direccion0.setNombre(personas.getNombre());
        direccion0.setRfc(personas.getRfc());
        direccion00.setNombre(personas.getNombre());
        direccion00.setRfc(personas.getRfc());
        direccion000.setNombre(personas.getNombre());
        direccion000.setRfc(personas.getRfc());
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        cantidadProd = 0;
        productoSelecto = new RnGcProductserviciosTbl();
        tipoCartaPorte = "Ingreso";
        listaprod = new ArrayList<>();
        for (RnGcCfdisLineasTbl list : cfdisLineas) {
            listaprod.add(list);
        }
        nDestinos = 1;
    }

    public void desconfirmarCartaPorte() {
        confirmacion = false;
        cartaPorte = null;
        listaprod = null;
        listaprod1 = null;
        listaprod2 = null;
        listaprod3 = null;
        direccion1 = null;
        direccion2 = null;
        direccion3 = null;
        direccion0 = null;
        direccion00 = null;
        direccion000 = null;
        nDestinos = 0;
        origenDestino = null;
        destinos = null;
    }

    public void confirmarCartaPorte() {
        cartaPorte.setTransporteInter("No");
        double distancia = 0;
        List<RnGcCfdisLineasTbl> mercancias = new ArrayList<>(listaprod1);
        mercancias.addAll(listaprod2);
        mercancias.addAll(listaprod3);
        cartaPorte.setTotalMercancia((double) mercancias.size());
        cartaPorte.setPesoBrutoTotal(MercanciaCartaPorte.pesoTotal(mercancias));
        cartaPorte.setUnidadPeso("KGM");
        Random r = new Random();
        String n = "";
        for (int j = 0; j < 6; j++) {
            int valorDado = r.nextInt(9) + 1;
            n = n + valorDado;
        }
        String origen = "OR" + n;
        if (nDestinos > 1) {
            if (nDestinos > 2) {
                distancia = 0;
                destinos = new ArrayList<>();
                origenDestino = new RnGcCpOrigendestinoTbl();
                origenDestin(origen, direccion1, variableFecha, variable, direccion0);
                destinos.add(origenDestino);
                origenDestino = new RnGcCpOrigendestinoTbl();
                origenDestin(origen, direccion2, variableFecha2, variable2, direccion00);
                destinos.add(origenDestino);
                origenDestino = new RnGcCpOrigendestinoTbl();
                origenDestin(origen, direccion3, variableFecha3, variable3, direccion000);
                destinos.add(origenDestino);
                distancia = variable + variable2 + variable3;
            } else {
                distancia = 0;
                destinos = new ArrayList<>();
                origenDestino = new RnGcCpOrigendestinoTbl();
                origenDestin(origen, direccion1, variableFecha, variable, direccion0);
                destinos.add(origenDestino);
                origenDestino = new RnGcCpOrigendestinoTbl();
                origenDestin(origen, direccion2, variableFecha2, variable2, direccion00);
                destinos.add(origenDestino);
                distancia = variable + variable2;
            }
        } else {
            distancia = 0;
            destinos = new ArrayList<>();
            origenDestino = new RnGcCpOrigendestinoTbl();
            origenDestin(origen, direccion1, variableFecha, variable, direccion0);
            destinos.add(origenDestino);
            distancia = variable;
        }
        cartaPorte.setTotalDistancia(String.valueOf(redondear(distancia))); // TotalDistRec admite 2 decimales
        confirmacion = true;
    }

    public void origenDestin(String origen, RnGcDireccionesTbl direccion, Date fecha, Double distancia, RnGcPersonasTbl destinatario) {
        Random r = new Random();
        String n = "";
        for (int j = 0; j < 6; j++) {
            int valorDado = r.nextInt(9) + 1;
            n = n + valorDado;
        }
        String destino = "DE" + n;
        origenDestino.setDestino(destino);
        origenDestino.setOrigen(origen);
        origenDestino.setFechaLlegada(fecha);
        origenDestino.setDistancia(distancia);
        origenDestino.setRfcDestinatario(destinatario.getRfc());
        origenDestino.setNombreDestinatario(destinatario.getNombre());
        origenDestino.setClavePais(direccion.getClavePais());
        origenDestino.setClaveEstado(direccion.getClaveEstado());
        origenDestino.setClaveMunicipio(direccion.getClaveMunicipio());
        origenDestino.setClaveColonia(direccion.getClaveColonia());
        origenDestino.setCodPostal(direccion.getCodigoPostal());
        origenDestino.setCalle(direccion.getNombreCalle());
        origenDestino.setNoExt(direccion.getNumeroExterior());
        origenDestino.setNoInt(direccion.getNumeroInterior());
        origenDestino.setFechaSalida(cartaPorte.getFechaSalida());

    }

    public void direccionConductor() {
        RnGcDireccionesTbl direc = direccionFacade.obtenerDireccionesPorConductor(cartaPorte.getConductorId());
        cartaPorte.setDirConductorId(direc);
    }

    public void quitarProducto() {
        System.out.print("quitar producto");
        if (productoSelec != null) {
            if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
                listaprod.add(productoSelec);
            }
            listaprod1.remove(productoSelec);
            productoSelec = null;
        }
    }

    public void quitarProducto2() {
        System.out.print("quitar producto 2");
        if (productoSelec2 != null) {
            if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
                listaprod.add(productoSelec2);
            }
            listaprod2.remove(productoSelec2);
            productoSelec2 = null;
        }
    }

    public void quitarProducto3() {
        System.out.print("quitar producto 3");
        if (productoSelec3 != null) {
            if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
                listaprod.add(productoSelec3);
            }
            listaprod3.remove(productoSelec3);
            productoSelec3 = null;
        }
    }

    public void configDestino1() {
        System.out.print("productosSelec: " + productosSelec);
        System.out.print("productoSelecto: " + productoSelecto);
        if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
            if (productosSelec != null && !productosSelec.isEmpty()) {
                for (int i = 0; i < productosSelec.size(); i++) {
                    productosSelec.get(i).setImpuesto4("1");
                    listaprod1.add(productosSelec.get(i));
                    listaprod.remove(productosSelec.get(i));
                }
            }
        } else {
            if (productoSelecto != null) {
                RnGcCfdisLineasTbl prodLinea = new RnGcCfdisLineasTbl();
                prodLinea.setId((int) (Math.random() * 100) + 1);
                prodLinea.setClaveProdServ(productoSelecto.getClaveProductServ());
                prodLinea.setNoIdentificacion(productoSelecto.getNoIdentificacion());
                prodLinea.setClaveUnidad(productoSelecto.getClaveUnidad());
                prodLinea.setUnidad(productoSelecto.getUnidad());
                prodLinea.setDescripcion(productoSelecto.getDescripcion());
                prodLinea.setPesoUnitario(productoSelecto.getPeso());
                prodLinea.setProductoId(productoSelecto);
                prodLinea.setPeligroso(productoSelecto.getPeligroso());
                prodLinea.setCantidad(cantidadProd);
                prodLinea.setImpuesto4("1");
                listaprod1.add(prodLinea);
            }
            productoSelecto = null;
        }
    }

    public void configDestino2() {
        System.out.print("productosSelec: " + productosSelec);
        System.out.print("productoSelecto: " + productoSelecto);
        if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
            if (productosSelec != null && !productosSelec.isEmpty()) {
                for (int i = 0; i < productosSelec.size(); i++) {
                    productosSelec.get(i).setImpuesto4("2");
                    listaprod2.add(productosSelec.get(i));
                    listaprod.remove(productosSelec.get(i));
                }
            }
        } else {
            if (productoSelecto != null) {
                RnGcCfdisLineasTbl prodLinea = new RnGcCfdisLineasTbl();
                prodLinea.setId((int) (Math.random() * 100) + 1);
                prodLinea.setClaveProdServ(productoSelecto.getClaveProductServ());
                prodLinea.setNoIdentificacion(productoSelecto.getNoIdentificacion());
                prodLinea.setClaveUnidad(productoSelecto.getClaveUnidad());
                prodLinea.setUnidad(productoSelecto.getUnidad());
                prodLinea.setDescripcion(productoSelecto.getDescripcion());
                prodLinea.setPesoUnitario(productoSelecto.getPeso());
                prodLinea.setProductoId(productoSelecto);
                prodLinea.setPeligroso(productoSelecto.getPeligroso());
                prodLinea.setCantidad(cantidadProd);
                prodLinea.setImpuesto4("2");
                listaprod2.add(prodLinea);
            }
            productoSelecto = null;
        }
    }

    public void configDestino3() {
        System.out.print("productosSelec: " + productosSelec);
        System.out.print("productoSelecto: " + productoSelecto);
        if (tipoCartaPorte != null && !"Ingreso".equals(tipoCartaPorte)) {
            if (productosSelec != null && !productosSelec.isEmpty()) {
                for (int i = 0; i < productosSelec.size(); i++) {
                    productosSelec.get(i).setImpuesto4("3");
                    listaprod3.add(productosSelec.get(i));
                    listaprod.remove(productosSelec.get(i));
                }
            }
        } else {
            if (productoSelecto != null) {
                RnGcCfdisLineasTbl prodLinea = new RnGcCfdisLineasTbl();
                prodLinea.setId((int) (Math.random() * 100) + 1);
                prodLinea.setClaveProdServ(productoSelecto.getClaveProductServ());
                prodLinea.setNoIdentificacion(productoSelecto.getNoIdentificacion());
                prodLinea.setClaveUnidad(productoSelecto.getClaveUnidad());
                prodLinea.setUnidad(productoSelecto.getUnidad());
                prodLinea.setDescripcion(productoSelecto.getDescripcion());
                prodLinea.setPesoUnitario(productoSelecto.getPeso());
                prodLinea.setProductoId(productoSelecto);
                prodLinea.setPeligroso(productoSelecto.getPeligroso());
                prodLinea.setCantidad(cantidadProd);
                prodLinea.setImpuesto4("3");
                listaprod3.add(prodLinea);
            }
            productoSelecto = null;
        }
    }

    public void direccionFiscal() {
        if (dFactura) {
            System.out.print("sin direccion fiscal ");
            dFactura = false;
            direccion1 = new RnGcDireccionesTbl();
        } else {
            System.out.print("con direccion fiscal ");
            dFactura = true;
            direccion1 = new RnGcDireccionesTbl();
            direccion1.setPersonasId(personas);
            direccion1.setNombreCalle(personas.getDomicilio());
            direccion1.setNumeroExterior(personas.getNoExt());
            direccion1.setNumeroInterior(personas.getNoInt());
            direccion1.setCodigoPostal(personas.getCodigoPostal());
            direccion1.setColonia(personas.getLocalidad());
            direccion1.setMunicipio(personas.getCiudad());
            direccion1.setEstado(personas.getEstado());
            direccion1.setPais(personas.getPais());
        }
    }

    public void elegirTipoCP() {

    }
    
    private String periodoActivoLabel;

    @PostConstruct
    public void init() {
        actualizar(); // carga inicial segura
    }

    public void actualizar() {
        try {
            Integer uid = (usuarioFirmado != null) ? usuarioFirmado.obtenerIdUsuario() : null;
            RnGcUsuariosTbl user = (uid != null) ? usuariosFacade.obtenerUsuarioPorId(uid) : null;
            RnGcPeriodosTbl p = (user != null) ? periodosFacade.findActivo(user) : null;

            if (p != null && p.getFechaInicioPeriodo() != null) {
                SimpleDateFormat df = new SimpleDateFormat("MMMM yyyy", ES_MX);
                periodoActivoLabel = df.format(p.getFechaInicioPeriodo()).toUpperCase(ES_MX);
            } else {
                periodoActivoLabel = "Se debe activar un periodo";
            }
        } catch (Exception e) {
            periodoActivoLabel = "Se debe activar un periodo";
        }

        // Agrega callback param SOLO si hay Ajax activo
        try {
            PrimeFaces pf = PrimeFaces.current();
            if (pf != null && pf.isAjaxRequest()) {
                pf.ajax().addCallbackParam("periodo", periodoActivoLabel);
            }
        } catch (Exception ignore) { }
    }

    /** Llama esto después de crear/activar un periodo. Seguro aunque no haya UI/Ajax. */
    public void notificarCambio() {
        // recalcula en servidor; no depende de Ajax
        actualizar();

        // si hay contexto JSF/PrimeFaces, pide al cliente que ejecute el remoteCommand
        PrimeFaces pf = null;
        try { pf = PrimeFaces.current(); } catch (Exception ignore) { }
        if (pf != null) {
            pf.executeScript("try{ if(typeof rcPeriodoActivo==='function'){rcPeriodoActivo();} }catch(e){}");
        }
        // si pf==null (job/hilo/otra vista), simplemente no intentes UI aquí
    }

    public String getPeriodoActivoLabel() {
        return periodoActivoLabel;
    }

    public void produtoDestino(RnGcCpOrigendestinoTbl destino, RnGcProductserviciosTbl producto) {
        RnGcCpProductosDestinosTbl relacion = new RnGcCpProductosDestinosTbl();
        relacion.setProductoId(producto);
        relacion.setDestinoId(destino);
        relacion.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        relacion.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        relacion.setFechaCreacion(new Date());
        relacion.setUltimaFechaActualizacion(new Date());
        //relacion = productoDestinoFacade.refreshFromDB(relacion);
        productoDestinoFacade.edit(relacion);
    }

    public boolean isdFactura() {
        return dFactura;
    }

    public void setdFactura(boolean dFactura) {
        this.dFactura = dFactura;
    }

    public RnGcProductserviciosTbl getProductoSelecto() {
        return productoSelecto;
    }

    public void setProductoSelecto(RnGcProductserviciosTbl productoSelecto) {
        this.productoSelecto = productoSelecto;
    }

    public RnGcPersonasTbl getDireccion0() {
        return direccion0;
    }

    public void setDireccion0(RnGcPersonasTbl direccion0) {
        this.direccion0 = direccion0;
    }

    public RnGcPersonasTbl getDireccion00() {
        return direccion00;
    }

    public void setDireccion00(RnGcPersonasTbl direccion00) {
        this.direccion00 = direccion00;
    }

    public RnGcPersonasTbl getDireccion000() {
        return direccion0;
    }

    public void setDireccion000(RnGcPersonasTbl direccion000) {
        this.direccion0 = direccion000;
    }

    public RnGcCfdisLineasTbl getProductoSelec() {
        return productoSelec;
    }

    public void setProductoSelec(RnGcCfdisLineasTbl productoSelec) {
        this.productoSelec = productoSelec;
    }

    public RnGcCfdisLineasTbl getProductoSelec2() {
        return productoSelec2;
    }

    public void setProductoSelec2(RnGcCfdisLineasTbl productoSelec2) {
        this.productoSelec2 = productoSelec2;
    }

    public RnGcCfdisLineasTbl getProductoSelec3() {
        return productoSelec3;
    }

    public void setProductoSelec3(RnGcCfdisLineasTbl productoSelec3) {
        this.productoSelec3 = productoSelec3;
    }

    public RnGcDireccionesTbl getDireccion1() {
        return direccion1;
    }

    public void setDireccion1(RnGcDireccionesTbl direccion1) {
        this.direccion1 = direccion1;
    }

    public RnGcDireccionesTbl getDireccion2() {
        return direccion2;
    }

    public void setDireccion2(RnGcDireccionesTbl direccion2) {
        this.direccion2 = direccion2;
    }

    public RnGcDireccionesTbl getDireccion3() {
        return direccion3;
    }

    public void setDireccion3(RnGcDireccionesTbl direccion3) {
        this.direccion3 = direccion3;
    }

    public int getnDestinos() {
        return nDestinos;
    }

    public void setnDestinos(int nDestinos) {
        this.nDestinos = nDestinos;
    }

    public List<RnGcCfdisLineasTbl> getProductosSelec() {
        return productosSelec;
    }

    public void setProductosSelec(List<RnGcCfdisLineasTbl> productosSelec) {
        this.productosSelec = productosSelec;
    }

    public List<RnGcCfdisLineasTbl> getListaprod() {
        return listaprod;
    }

    public void setListaprod(List<RnGcCfdisLineasTbl> listaprod) {
        this.listaprod = listaprod;
    }

    public List<RnGcCfdisLineasTbl> getListaprod1() {
        return listaprod1;
    }

    public void setListaprod1(List<RnGcCfdisLineasTbl> listaprod1) {
        this.listaprod1 = listaprod1;
    }

    public List<RnGcCfdisLineasTbl> getListaprod2() {
        return listaprod2;
    }

    public void setListaprod2(List<RnGcCfdisLineasTbl> listaprod2) {
        this.listaprod2 = listaprod2;
    }

    public List<RnGcCfdisLineasTbl> getListaprod3() {
        return listaprod3;
    }

    public void setListaprod3(List<RnGcCfdisLineasTbl> listaprod3) {
        this.listaprod3 = listaprod3;
    }

    public RnGcCpCartaPorteTbl getCartaPorte() {
        if (cartaPorte == null) {
            cartaPorte = new RnGcCpCartaPorteTbl();
        }
        return cartaPorte;
    }

    public void setCartaPorte(RnGcCpCartaPorteTbl cartaPorte) {
        this.cartaPorte = cartaPorte;
    }

    public String getTipoComplemento() {
        return tipoComplemento;
    }

    public void setTipoComplemento(String tipoComplemento) {
        this.tipoComplemento = tipoComplemento;
    }

    public double getVariable() {
        return variable;
    }

    public void setVariable(double variable) {
        this.variable = variable;
    }

    public double getVariable2() {
        return variable2;
    }

    public void setVariable2(double variable2) {
        this.variable2 = variable2;
    }

    public double getVariable3() {
        return variable3;
    }

    public void setVariable3(double variable3) {
        this.variable3 = variable3;
    }

    public Date getVariableFecha() {
        return variableFecha;
    }

    public void setVariableFecha(Date variableFecha) {
        this.variableFecha = variableFecha;
    }

    public Date getVariableFecha2() {
        return variableFecha2;
    }

    public void setVariableFecha2(Date variableFecha2) {
        this.variableFecha2 = variableFecha2;
    }

    public Date getVariableFecha3() {
        return variableFecha3;
    }

    public void setVariableFecha3(Date variableFecha3) {
        this.variableFecha3 = variableFecha3;
    }

    public List<RnGcCfdisTbl> getDeleteSeleccionado() {
        return deleteSeleccionado;
    }

    public void setDeleteSeleccionado(List<RnGcCfdisTbl> deleteSeleccionado) {
        this.deleteSeleccionado = deleteSeleccionado;
    }

    public RnGcFormaspagosTbl getFormaPago() {
        if (formaPago == null) {
            this.formaPago = new RnGcFormaspagosTbl();
        }
        return formaPago;
    }

    public void setFormaPago(RnGcFormaspagosTbl formaPago) {
        this.formaPago = formaPago;
    }

    public StreamedContent getDownLoadFile4() {
        return downLoadFile4;
    }

    public void setDownLoadFile4(StreamedContent downLoadFile4) {
        this.downLoadFile4 = downLoadFile4;
    }

    public StreamedContent getDownLoadFile3() {
        return downLoadFile3;
    }

    public void setDownLoadFile3(StreamedContent downLoadFile3) {
        this.downLoadFile3 = downLoadFile3;
    }

    public List<RnGcCfdisTbl> getFilteredPPD() {
        return filteredPPD;
    }

    public void setFilteredPPD(List<RnGcCfdisTbl> filteredPPD) {
        this.filteredPPD = filteredPPD;
    }

    public StreamedContent getDownLoadFile2() {
        return downLoadFile2;
    }

    public void setDownLoadFile2(StreamedContent downLoadFile2) {
        this.downLoadFile2 = downLoadFile2;
    }

    public StreamedContent getDownLoadFile() {
        return downLoadFile;
    }

    public void setDownLoadFile(StreamedContent downLoadFile) {
        this.downLoadFile = downLoadFile;
    }

    public List<RnGcCfdisTbl> getListaPPDsSeleccionado() {
        return listaPPDsSeleccionado;
    }

    public void setListaPPDsSeleccionado(List<RnGcCfdisTbl> listaPPDsSeleccionado) {
        this.listaPPDsSeleccionado = listaPPDsSeleccionado;
    }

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

    public List<RnGcCfdisTbl> getFacturasEncontradas() {
        return facturasEncontradas;
    }

    public List<RnGcCfdisTbl> getFacturasFiltradas() {
        return facturasFiltradas;
    }

    public void setFacturasFiltradas(List<RnGcCfdisTbl> facturasFiltradas) {
        this.facturasFiltradas = facturasFiltradas;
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

    /**
     * Clave del país del receptor. Los clientes lo guardan como «USA» o como «USA - Estados Unidos»; la lista de
     * los diálogos usa la clave, y sin igualarlos mostraba México y lo guardaba al actualizar el cliente.
     */
    public String getPaisReceptor() {
        String clave = RfcGenerico.clavePais(getPersonas().getPais());
        return clave.isEmpty() ? null : clave;
    }

    public void setPaisReceptor(String clave) {
        if (clave != null && !clave.equals(getPaisReceptor())) {
            getPersonas().setPais(clave);
        }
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
        if (personas2 == null) {
            personas2 = new RnGcPersonasTbl();
        }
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

    public List<RnGcRegimenUsoTbl> usosRegimen() {
        List<RnGcRegimenUsoTbl> lista = new ArrayList<>(), lista1 = new ArrayList<>();
        if (personas != null && personas.getRegimenFiscalId() != null && personas.getTipoPersonaSat() != null) {
            lista1 = regimenUsoFacade.obtenerUsoXRegimen(personas.getRegimenFiscalId(), personas.getTipoPersonaSat());
            for (RnGcRegimenUsoTbl valor : lista1) {
                if (!valor.getUsocfdiId().getCUsoCFDI().equals("CN01") && !valor.getUsocfdiId().getCUsoCFDI().equals("CP01")) {
                    lista.add(valor);
                }
            }
        }
        return lista;
    }

    public void iniciarPago() {
        System.out.print("----------------- inicializar pago -------------------------");
        if (cfdisId != null) {
            cfdisId.setClaveRegimenFiscal(String.valueOf(listaUsuarios.get(0).getRegimenId().getClaveRegimenFiscal()));
            cfdisId.setLugarExpedicion(listaUsuarios.get(0).getCodigoPostal());
        }
    }

    /** Parcialidad del pago capturado; se asigna al agregar la factura, no al mostrarla. */
    public int calcularParcialidad() {
        return cfdiRelacionado == null || cfdiRelacionado.getNumeroParcialidad() == null ? 0 : cfdiRelacionado.getNumeroParcialidad();
    }

    /** Valores iniciales de «Datos de la Factura»; al volver a abrirlo se conserva lo que ya se eligió. */
    public void iniciarFactura() {
        System.out.print("----------------- inicializar factura -------------------------");
        if (cfdisId != null) {
            formasPago = null; // se vuelve a llenar según el método de pago
            cfdisId.setTipoComprobante(valorOInicial(cfdisId.getTipoComprobante(), "I"));
            if (cfdisId.getExportacionId() == null) {
                cfdisId.setExportacionId(exportacionFacade.obtenerUnValor());
            }

            cfdisId.setClaveRegimenFiscal(String.valueOf(listaUsuarios.get(0).getRegimenId().getClaveRegimenFiscal()));
            // El uso inicial es el del cliente; el elegido se conserva mientras no cambie el receptor
            if (!java.util.Objects.equals(rfcDelUso, personas.getRfc())) {
                cfdisId.setUsoCfdi(null);
                rfcDelUso = personas.getRfc();
            }
            if (RfcGenerico.es(personas.getRfc())) {
                cfdisId.setUsoCfdi(valorOInicial(cfdisId.getUsoCfdi(), RfcGenerico.USO));
            }
            cfdisId.setUsoCfdi(valorOInicial(cfdisId.getUsoCfdi(), String.valueOf(personas.getUsocfdiId().getCUsoCFDI())));
            RnGcMonedasTbl moneda = monedaFacade.obtenerMoneda();
            cfdisId.setMoneda("XXX".equals(cfdisId.getMoneda()) ? moneda.getCMoneda() // la dejó un traslado
                    : valorOInicial(cfdisId.getMoneda(), moneda.getCMoneda()));
            opcionesTipoCambio = opcionesDe(cfdisId.getMoneda(), fechaDeFactura()); // el tipo de cambio ya puesto no se toca
            cfdisId.setLugarExpedicion(lugarInicial(cfdisId.getLugarExpedicion(), codigosPostalesUsuario(),
                    listaUsuarios.get(0).getCodigoPostal()));
            // CTR-13 punto 7: al timbrar solo se ofrecen CSD vigentes/Activos; un FIEL nunca se usa aquí.
            RnGcCertificadosTbl csd = certificadoInicial(cfdisId.getCertificados_Id(), RnGcCertificadosTblController.delRfc(
                    certificadosTbl.obtenerCertificadosCsdActivosDeUsuario(listaUsuarios.get(0)), listaUsuarios.get(0).getRfc()));
            if (csd != null) {
                cfdisId.setCertificados_Id(csd);
            } else {
                JsfUtil.addErrorMessage("El usuario no tiene un certificado CSD vigente y Activo para timbrar");
            }
            proponerDatosGlobales();
        }
    }

    /** Ingreso a público en general: lleva InformacionGlobal. */
    public boolean isFacturaGlobal() {
        return cfdisId != null && personas != null && FacturaGlobal.es(cfdisId.getTipoComprobante(), personas.getRfc());
    }

    /** Propone los datos de InformacionGlobal, y los quita si la factura dejó de ser global. */
    private void proponerDatosGlobales() {
        if (isFacturaGlobal()) {
            FacturaGlobal.proponer(cfdisId, fechaLocal(fechaDeFactura()));
            cfdisId.setCondicionPago(null); // CondicionesDePago no debe existir en la global
        } else {
            cfdisId.setPeriodicidadGlobal(null);
            cfdisId.setMesesGlobal(null);
            cfdisId.setAnioGlobal(null);
        }
    }

    /** Al cambiar la periodicidad, el mes pasa a su bimestre o al revés. */
    public void elegirPeriodicidadGlobal() {
        FacturaGlobal.proponer(cfdisId, fechaLocal(fechaDeFactura()));
    }

    /** Meses de c_Meses que admite la periodicidad elegida. */
    public List<mx.com.rocketnegocios.entities.RnGcMesesTbl> mesesGlobales() {
        List<mx.com.rocketnegocios.entities.RnGcMesesTbl> meses = new ArrayList<>();
        for (mx.com.rocketnegocios.entities.RnGcMesesTbl mes : mesesFacade.findAll()) {
            if (FacturaGlobal.mesesCorresponden(cfdisId.getPeriodicidadGlobal(), mes.getCMeses())) {
                meses.add(mes);
            }
        }
        return meses;
    }

    public List<Integer> aniosGlobales() {
        return FacturaGlobal.anios(fechaLocal(fechaDeFactura()).getYear());
    }

    private static java.time.LocalDate fechaLocal(Date fecha) {
        return java.time.Instant.ofEpochMilli(fecha.getTime()).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }

    private String nombreReceptorSat() {
        return RfcGenerico.nombre(personas.getRfc(), personas.getNombre());
    }

    private String codigoPostalReceptorSat() {
        return RfcGenerico.codigoPostal(personas.getRfc(), personas.getcodigoPostal(), cfdisId.getLugarExpedicion());
    }

    private String regimenReceptorSat() {
        return RfcGenerico.regimen(personas.getRfc(), personas.getRegimenFiscalId() == null ? null
                : String.valueOf(personas.getRegimenFiscalId().getClaveRegimenFiscal()));
    }

    /** Régimen del receptor con su descripción, el mismo que lleva el XML. */
    private String regimenReceptorImpreso() {
        String clave = regimenReceptorSat();
        for (RnGcRegimenfiscalTbl regimen : regimenFacade.findAll()) {
            if (String.valueOf(regimen.getClaveRegimenFiscal()).equals(clave)) {
                return clave + " - " + regimen.getDescripcion();
            }
        }
        return clave;
    }

    /** Atributos del nodo Receptor; con RFC genérico los fija el SAT y no el registro del cliente. */
    void ponerReceptor(Element receptor) {
        String rfc = personas.getRfc();
        receptor.setAttribute("Rfc", rfc);
        receptor.setAttribute("Nombre", nombreReceptorSat());
        receptor.setAttribute("UsoCFDI", cfdisId.getUsoCfdi());
        receptor.setAttribute("RegimenFiscalReceptor", regimenReceptorSat());
        receptor.setAttribute("DomicilioFiscalReceptor", codigoPostalReceptorSat());
        String residencia = RfcGenerico.residenciaFiscal(rfc, personas.getPais());
        String registro = RfcGenerico.registroTributario(rfc, personas.getNumRegIdTrib());
        if (residencia != null) {
            receptor.setAttribute("ResidenciaFiscal", residencia);
        }
        if (registro != null) {
            receptor.setAttribute("NumRegIdTrib", registro);
        }
    }

    /** Nodo InformacionGlobal, antes de CfdiRelacionados (cfdv40.xsd); solo en la factura global. */
    void ponerInformacionGlobal(Element comprobante) {
        if (!isFacturaGlobal()) {
            return;
        }
        Element global = comprobante.getOwnerDocument().createElement("cfdi:InformacionGlobal");
        global.setAttribute("Periodicidad", cfdisId.getPeriodicidadGlobal());
        global.setAttribute("Meses", cfdisId.getMesesGlobal());
        global.setAttribute("Año", String.valueOf(cfdisId.getAnioGlobal()));
        comprobante.appendChild(global);
    }

    /** Nodo InformacionAduanera del concepto, antes de CuentaPredial y ComplementoConcepto (cfdv40.xsd). */
    static void ponerPedimento(Element concepto, RnGcCfdisLineasTbl linea) {
        String pedimento = Pedimento.normalizar(linea.getNoPedimento());
        if (pedimento != null) {
            Element aduana = concepto.getOwnerDocument().createElement("cfdi:InformacionAduanera");
            aduana.setAttribute("NumeroPedimento", pedimento);
            concepto.appendChild(aduana);
        }
    }

    /** Texto del impreso, con los datos de la global o del residente en el extranjero que lleva el XML. */
    private void ponerTextoImpreso(Map<String, Object> parametros) {
        List<String> textos = new ArrayList<>();
        if (isFacturaGlobal() && cfdisId.getPeriodicidadGlobal() != null) {
            textos.add("Información global: periodicidad " + cfdisId.getPeriodicidadGlobal() + " - " + descripcionPeriodicidad()
                    + ", meses " + cfdisId.getMesesGlobal() + " - " + descripcionMeses() + ", año " + cfdisId.getAnioGlobal() + ".");
        }
        String residencia = RfcGenerico.residenciaFiscal(personas.getRfc(), personas.getPais());
        if (residencia != null) {
            String registro = RfcGenerico.registroTributario(personas.getRfc(), personas.getNumRegIdTrib());
            textos.add("Residencia fiscal: " + residencia + (registro == null ? "." : ", registro fiscal: " + registro + "."));
        }
        if (cfdisId.getTexto() != null && !cfdisId.getTexto().isEmpty()) {
            textos.add(cfdisId.getTexto());
        }
        if (!textos.isEmpty()) {
            parametros.put("texto", String.join(" ", textos));
        }
    }

    private String descripcionPeriodicidad() {
        for (mx.com.rocketnegocios.entities.RnGcPeriodicidadTbl periodicidad : periodicidadFacade.findAll()) {
            if (cfdisId.getPeriodicidadGlobal().equals(periodicidad.getCPeriodicidad())) {
                return periodicidad.getDescripcion();
            }
        }
        return "";
    }

    private String descripcionMeses() {
        for (mx.com.rocketnegocios.entities.RnGcMesesTbl mes : mesesFacade.findAll()) {
            if (mes.getCMeses().equals(cfdisId.getMesesGlobal())) {
                return mes.getDescripcion();
            }
        }
        return "";
    }

    /**
     * Al elegir la moneda de la factura propone su tipo de cambio. El usuario puede elegir la otra opción o
     * escribirlo. Si no se conoce queda vacío: con el 1 de los pesos se timbraría un importe equivocado.
     */
    public void elegirMoneda() {
        String moneda = cfdisId.getMoneda();
        opcionesTipoCambio = opcionesDe(moneda, fechaDeFactura());
        cfdisId.setTipoCambio(esExtranjera(moneda) ? primeraOpcion(moneda, opcionesTipoCambio) : Double.valueOf(1));
    }

    public void usarTipoCambio(TipoCambioBanxico.Opcion opcion) {
        cfdisId.setTipoCambio(opcion.getValor());
    }

    /** Al elegir la moneda del pago propone el tipo de cambio de la fecha de pago. */
    public void elegirMonedaPago() {
        String moneda = cfdisId.getMonedaP();
        opcionesTipoCambio = opcionesDe(moneda, cfdisId.getFechaPago());
        Double tipoCambio = esExtranjera(moneda) ? primeraOpcion(moneda, opcionesTipoCambio) : null;
        tipoCambioPropuesto = tipoCambio == null ? null : String.valueOf(tipoCambio);
        cfdisId.setTipoCambioP(tipoCambioPropuesto);
    }

    public void usarTipoCambioPago(TipoCambioBanxico.Opcion opcion) {
        tipoCambioPropuesto = String.valueOf(opcion.getValor());
        cfdisId.setTipoCambioP(tipoCambioPropuesto);
    }

    /** Con otra fecha de pago cambian las opciones, pero no lo que el usuario escribió. */
    public void elegirFechaPago() {
        if (propuestaSinEditar(cfdisId.getTipoCambioP(), tipoCambioPropuesto)) {
            elegirMonedaPago();
        } else {
            opcionesTipoCambio = opcionesDe(cfdisId.getMonedaP(), cfdisId.getFechaPago());
        }
        String aviso = cfdisId.getFechaPago() == null ? null
                : PlazoPago.aviso(fechaLocal(cfdisId.getFechaPago()), java.time.LocalDate.now());
        if (aviso != null) {
            JsfUtil.addWarningMessage(aviso);
        }
    }

    /** Tipos de cambio de Banxico que se ofrecen debajo del campo; vacía si la moneda no es dólar. */
    public List<TipoCambioBanxico.Opcion> getOpcionesTipoCambio() {
        return opcionesTipoCambio;
    }

    static boolean propuestaSinEditar(String actual, String propuesto) {
        return actual == null || actual.trim().isEmpty() || actual.trim().equals(propuesto);
    }

    private static boolean esExtranjera(String moneda) {
        return moneda != null && !moneda.trim().isEmpty() && !"MXN".equals(moneda) && !"XXX".equals(moneda);
    }

    private static List<TipoCambioBanxico.Opcion> opcionesDe(String moneda, Date fecha) {
        return "USD".equals(moneda) ? TipoCambioBanxico.dolar(fecha) : new ArrayList<TipoCambioBanxico.Opcion>();
    }

    private static Double primeraOpcion(String moneda, List<TipoCambioBanxico.Opcion> opciones) {
        if (opciones.isEmpty()) {
            JsfUtil.addErrorMessage("Escriba el tipo de cambio de " + moneda + ": no se pudo obtener del Banco de México");
            return null;
        }
        return opciones.get(0).getValor();
    }

    private Date fechaDeFactura() {
        try {
            return cfdisId.getFechaExpedicion();
        } catch (ParseException ex) {
            return new Date();
        }
    }

    /** El certificado elegido si sigue entre los disponibles; si no, el primero de ellos o {@code null}. */
    static RnGcCertificadosTbl certificadoInicial(RnGcCertificadosTbl elegido, List<RnGcCertificadosTbl> disponibles) {
        if (elegido != null && disponibles.contains(elegido)) {
            return elegido;
        }
        return disponibles.isEmpty() ? null : disponibles.get(0);
    }

    /** El lugar de expedición elegido si es un domicilio de la cuenta («CP - nombre»); si no, el domicilio fiscal. */
    static int lugarInicial(int elegido, List<String> domicilios, int domicilioFiscal) {
        String codigoPostal = String.format("%05d", elegido);
        for (String domicilio : domicilios) {
            if (elegido > 0 && domicilio.startsWith(codigoPostal)) {
                return elegido;
            }
        }
        return domicilioFiscal;
    }

    static String valorOInicial(String elegido, String inicial) {
        return elegido == null || elegido.trim().isEmpty() ? inicial : elegido;
    }

    /**
     * Guarda el traslado con lo mismo que lleva su XML: receptor = emisor, moneda XXX y uso S01. La cancelación
     * manda al SAT el receptor y el total guardados (manual de SeFactura v4, cancelacion_40).
     */
    void datosDeTraslado() {
        cfdisId.setRfcReceptor(cfdisId.getRfcEmisor());
        cfdisId.setNombreReceptor(cfdisId.getNombreEmisor());
        cfdisId.setMoneda("XXX");
        cfdisId.setUsoCfdi("S01");
    }

    /** Con tipo T (traslado) no deben existir FormaPago ni MetodoPago (instructivo de Carta Porte 3.1, CFDI de traslado, 1). */
    public void elegirTipoComprobante() {
        if ("T".equals(cfdisId.getTipoComprobante())) {
            cfdisId.setFormaPago(null);
            cfdisId.setMetodoPago(null);
            cfdisId.setCondicionPago(null);
        }
        proponerDatosDeEgreso("E".equals(cfdisId.getTipoComprobante()));
        proponerDatosGlobales();
    }

    /**
     * El egreso ampara devoluciones, descuentos o bonificaciones: se propone el uso G02 (Anexo 20, guía de llenado,
     * apéndice 5) y la relación 01, nota de crédito. Las dos se pueden cambiar; al dejar el egreso se quitan si
     * siguen como se propusieron.
     */
    private void proponerDatosDeEgreso(boolean egreso) {
        boolean sinRelacion = cfdisId.getTipoRelacion() == null || cfdisId.getTipoRelacion().isEmpty();
        if (egreso) {
            for (RnGcRegimenUsoTbl uso : usosRegimen()) {
                if (USO_DEVOLUCIONES.equals(uso.getUsocfdiId().getCUsoCFDI())) {
                    cfdisId.setUsoCfdi(USO_DEVOLUCIONES);
                }
            }
            if (sinRelacion) {
                cfdisId.setTipoRelacion(RELACION_NOTA_CREDITO);
            }
            return;
        }
        if (USO_DEVOLUCIONES.equals(cfdisId.getUsoCfdi()) && personas != null && personas.getUsocfdiId() != null) {
            cfdisId.setUsoCfdi(personas.getUsocfdiId().getCUsoCFDI());
        }
        if (RELACION_NOTA_CREDITO.equals(cfdisId.getTipoRelacion()) && getListaCfdisRelacionados().isEmpty()) {
            cfdisId.setTipoRelacion(null);
        }
    }

    public void elegirFormaPago() {
        if (cfdisId.getMetodoPago().equals("PPD")) {
            formasPago = new ArrayList<>();
            cfdisId.setFormaPago("99");
            RnGcFormaspagosTbl forma = formaPagoFacade.obtenerFormaPagoXClave("99");
            formasPago.add(forma);
        } else {
            formasPago = new ArrayList<>();
            cfdisId.setFormaPago("");
            formasPago = formaPagoFacade.findAll();
        }

    }

    public void crearCartaPorte() throws Exception {
        System.out.println("crearCartaPorte");
        cartaPorte.setCfdisId(cfdisId);
        cartaPorte.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cartaPorte.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cartaPorte.setFechaCreacion(new Date());
        cartaPorte.setUltimaFechaActualizacion(new Date());
        List<RnGcCpCartaPorteTbl> listaPorte = porteFacade.obtenerXDesc();
        if (listaPorte != null && !listaPorte.isEmpty()) {
            String nCP = listaPorte.get(0).getClave();
            String[] parts = nCP.split("_");
            Integer sig = Integer.parseInt(parts[parts.length - 1]) + 1;
            cartaPorte.setClave("CCP_" + sig);
        } else {
            cartaPorte.setClave("CCP_1");
        }

        cartaPorte = porteFacade.refreshFromDB(cartaPorte);
        //for(RnGcCpOrigendestinoTbl od : destinos){
        for (int i = 0; i < destinos.size(); i++) {
            RnGcCpOrigendestinoTbl od = new RnGcCpOrigendestinoTbl();
            od = destinos.get(i);
            od.setCartaPorteId(cartaPorte);
            od.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            od.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            od.setFechaCreacion(new Date());
            od.setUltimaFechaActualizacion(new Date());
            // con su id: si no, al ligar los productos se guardaría otra vez el mismo destino
            destinos.set(i, origenFacade.refreshFromDB(od));
            if (i == 0) {
                for (RnGcCfdisLineasTbl prod : listaprod1) {
                    produtoDestino(destinos.get(i), prod.getProductoId());
                }
            }
            if (i == 1 && (!listaprod2.isEmpty() && listaprod2 != null)) {
                for (RnGcCfdisLineasTbl prod : listaprod2) {
                    produtoDestino(destinos.get(i), prod.getProductoId());
                }
            }
            if (i == 2 && (!listaprod3.isEmpty() && listaprod3 != null)) {
                for (RnGcCfdisLineasTbl prod : listaprod3) {
                    produtoDestino(destinos.get(i), prod.getProductoId());
                }
            }
        }
    }

    /**
     * El bean es de sesión y al terminar limpia la captura. Es {@code synchronized}, igual que
     * {@link #buscarCliente()}: si en otra página se elige receptor antes de que termine, espera su
     * turno; si no, esta limpieza lo borraría y el PDF saldría con el receptor equivocado.
     */
    public synchronized void createFactura() throws Exception {
        System.out.println("createFactura");
        persist(PersistAction.CREATE, ResourceBundle.getBundle("/Bundle").getString("RnGcCfdisTblCreated"));
    }

    /** Deja la pantalla lista para otra factura. */
    private void limpiarTrasTimbrar() {
        recuperarComplemento(null);
        producServicio = new RnGcProductserviciosTbl();
        lineas = new RnGcCfdisLineasTbl();
        personas = new RnGcPersonasTbl();
        firmas = new RnGcFirmasTbl();
        cfdisLineas = new ArrayList<>();
        itemsFactura = new ArrayList<>();
        cfdisId = new RnGcCfdisTbl();
        listaCfdisRelacionados = new ArrayList<>();
        listaCfdis = new ArrayList<>();
        listaImpuestosCfdis = new ArrayList<>();
        listaImpuestosCfdisXLinea = new ArrayList<>();
        timbres = new ArrayList<>();
        desconfirmarCartaPorte();
    }

    /**
     * El timbrado responde con el ZIP, no con la página, y los avisos se perderían. La página los pide
     * al terminar la descarga, junto con los timbres restantes.
     */
    public void mostrarAvisosTimbrado() {
        for (FacesMessage aviso : avisosTimbrado) {
            FacesContext.getCurrentInstance().addMessage(null, aviso);
        }
        avisosTimbrado = new ArrayList<>();
    }

    private void persist(PersistAction persistAction, String successMessage) throws Exception {
        avisosTimbrado = new ArrayList<>();
        respuestaPacIncierta = false;
        if (cfdisId != null && personas != null) {
            setEmbeddableKeysExist();
            try {
                if (persistAction != PersistAction.DELETE) {
                    // CTR-08.6: antes de consultar timbres y sin pasar por la rama de error, que limpia toda la captura.
                    List<String> erroresCfdi = erroresReglasCfdi();
                    erroresCfdi.addAll(erroresCartaPorte());
                    if (!erroresCfdi.isEmpty()) {
                        JsfUtil.addErrorMessages(erroresCfdi);
                        // El bean es de sesión: un zip de la factura anterior taparía estos mensajes con una descarga vacía.
                        downLoadFile3 = null;
                        return;
                    }
                    usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
                    System.out.println("Usuario: " + usuario + " | " + usuarioFirmado.obtenerIdUsuario()
                            + " | " + cfdisId.getProveedorTimbres());
                    timbres = timbresFacade.obtenerTimbre("Proveedor", usuario);
                    System.out.println("Timbres: " + timbres);
                    if (timbres != null && !timbres.isEmpty()) {
                        if (timbres.get(0).getTimbresRestantes() > 0) {
                            timbres.get(0).setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                            timbres.get(0).setUltimaFechaActualizacion(new Date());
                            // CTR-13 punto 8: el tipo de certificado se valida ANTES de intentar timbrar,
                            // para que un certificado equivocado (p.ej. FIEL) nunca consuma un timbre.
                            String bloqueoLn = bloqueoListaNegra();
                            if (bloqueoLn != null) {
                                // CTR-12: también aquí, por si el timbrado llega sin pasar por revisarAntesDeTimbrar
                                JsfUtil.addErrorMessage(bloqueoLn);
                                downLoadFile3 = null;
                                return;
                            }
                            boolean timbro = validarCertificadoParaTimbrado() && crearXML();
                            // R5: sin respuesta del PAC se guarda todo igual, menos el timbre, el archivo y el
                            // correo: el folio y los saldos ya van en el XML enviado, que se reenvía después.
                            boolean sinRespuesta = !timbro && respuestaPacIncierta;
                            if (timbro || sinRespuesta) {
                                try {
                                    System.out.println("Timbrado Correctamente");
                                    if (cfdisId.getEstatus().equals("Guardado")) {
                                        System.out.println("Entro a Guardado");
                                        cfdisFacade.edit(cfdisId);
                                        System.out.println("El cfdi id en Guardado es: " + cfdisId.getId());
                                    } else {
                                        System.out.println("Entro a refresh");
                                        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                        System.out.println("El cfdi id en refresh es: " + cfdisId.getId());
                                    }
                                    // El PAC ya cobró: el timbre se descuenta antes de los guardados secundarios,
                                    // para que un fallo en ellos no lo deje sin descontar.
                                    if (TimbradoUtil.descontarSiTimbro(timbres.get(0), timbro)) {
                                        timbresFacade.edit(timbres.get(0));
                                    }
                                    if ((cfdisId.getTipoComprobante().equals("T") || cfdisId.getTipoComprobante().equals("I")) && confirmacion) {
                                        System.out.println("Entro a carta porte");
                                        crearCartaPorte();
                                    }
                                    if (timbro) {
                                        archivo.setCfdiId(cfdisId);
                                        archivo = archivosFacade.refreshFromDB(archivo);
                                    }

                                    guardarComplemento();

                                    guardarRelacionados();

                                    if (crearFirmas()) {
                                        firmas.setCfdiId(cfdisId);
                                        firmasFacade.edit(firmas);
                                        System.out.println("Firmas");
                                    }
                                    System.out.println("Pagos Relacionados1");
                                    if (listaCfdis != null && !listaCfdis.isEmpty()) {
                                        for (RnGcCfdisTbl cfdi : listaCfdis) {
                                            RnGcPagosRelacionadosTbl pagoRelacionadoLocal = new RnGcPagosRelacionadosTbl();
                                            System.out.println("Pagos Relacionados for cfdi");
                                            pagoRelacionadoLocal.setImporteSaldoAnterior(cfdi.getSaldoInsoluto() + cfdi.getCantidadPagada());
                                            cfdi.setSaldoPagado(cfdi.getImporte() - cfdi.getSaldoInsoluto());
                                            cfdi.setSaldoPagar(0.0);
                                            cfdi.setCantidadPagada(0.0);
                                            cfdisFacade.edit(cfdi);
                                            System.out.println("Pagos Relacionados for");
                                            pagoRelacionadoLocal.setIdDocumento(cfdi.getUuid());
                                            if (cfdi.getSerie() != null && !cfdi.getSerie().isEmpty()) {
                                                pagoRelacionadoLocal.setSerie(cfdi.getSerie());
                                            }
                                            if (cfdi.getFolio() != null) {
                                                pagoRelacionadoLocal.setFolio(cfdi.getFolio().toString());
                                            }
                                            pagoRelacionadoLocal.setMoneda(cfdi.getMoneda());
                                            if (cfdi.getTipoCambioP() != null && !cfdi.getTipoCambioP().isEmpty()) {
                                                pagoRelacionadoLocal.setTipoCambio(Double.parseDouble(cfdi.getTipoCambioP()));
                                            }
                                            pagoRelacionadoLocal.setMetodoPago(cfdi.getMetodoPago());
                                            pagoRelacionadoLocal.setNumeroParcialidad(cfdi.getNumeroParcialidad());
                                            pagoRelacionadoLocal.setImportePagado(pagoRelacionadoLocal.getImporteSaldoAnterior() - cfdi.getSaldoInsoluto()); // lo de esta parcialidad, no lo acumulado
                                            pagoRelacionadoLocal.setImporteInsoluto(cfdi.getSaldoInsoluto());
                                            pagoRelacionadoLocal.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                                            pagoRelacionadoLocal.setFechaCreacion(new Date());
                                            pagoRelacionadoLocal.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                                            pagoRelacionadoLocal.setUltimaFechaActualizacion(new Date());
                                            pagoRelacionadoLocal.setCfdisId(cfdisId);
                                            pagorelacionadoFacade.edit(pagoRelacionadoLocal);
                                            System.out.println("Pagos Relacionados for2");
                                        }
                                    }
                                    System.out.println("Pagos Relacionados2");
                                    saldoPagar = 0.0;
                                    parcialidad = 0;
                                    saldoIinsoluto = 0.0;
                                    System.out.println("Folio");
                                    if (cfdisId.getSerie() != null && cfdisId.getFolio() != null) {
                                        // R12: ya timbrado, una serie sin folio registrado no debe cortar el guardado.
                                        RnGcFolioserieTbl registrado = TimbradoUtil.primerFolio(
                                                obtenerFolioPorUsuarioSerieCert(cfdisId.getSerie(), cfdisId.getCertificados_Id()));
                                        if (registrado != null) {
                                            folio = registrado;
                                            folio.setFolio(folio.getFolio() + 1);
                                            folio.setUltimaFechaActualizacion(new Date());
                                            folioSerieFacade.edit(folio);
                                            itemsFolio.clear();
                                        }
                                    }
                                    System.out.println("Lineas");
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
                                        System.out.println("-------------- // Entro a editar linea // ------------ID: " + cfdisLineas.get(i).getId() + " || fechaCreacion: " + cfdisLineas.get(i).getFechaCreacion() + " || UltimafechaActualizacion:" + cfdisLineas.get(i).getUltimaFechaActualizacion());
                                        cfdisLineas.get(i).setFechaCreacion(new Date());
                                        cfdisLineas.get(i).setUltimaFechaActualizacion(new Date());
                                        guardarConcepto(i);
                                    }
                                    lineasCfdisFacade.quitarEliminados(cfdisId, cfdisLineas);
                                    guardarImpuestosLocales();
                                    System.out.println("Lineas2");
                                    if (sinRespuesta) {
                                        downLoadFile3 = null;
                                        limpiarTrasTimbrar();
                                        JsfUtil.addErrorMessage(SIN_RESPUESTA_GUARDADO);
                                        return;
                                    }
                                    enviarCorreo(archivo);
                                    limpiarTrasTimbrar();
                                    System.out.println("Inicializar");
                                    JsfUtil.addSuccessMessage("Timbrado correctamente");
                                    if (pdfPendiente) {
                                        JsfUtil.addErrorMessage("La factura se timbró, pero no se pudo generar su PDF. No la vuelva a timbrar.");
                                    }
                                    avisosTimbrado = new ArrayList<>(FacesContext.getCurrentInstance().getMessageList(null));
                                } catch (Exception ex) {
                                    ex.printStackTrace();
                                    String uuidTimbrado = cfdisId.getUuid();
                                    if (TimbradoUtil.esUuid(uuidTimbrado)) {
                                        // R6: el PAC ya timbró. No se borra el folio (ya va en el XML timbrado);
                                        // se vuelve a guardar lo esencial y se avisa con un mensaje propio.
                                        guardarTimbradoTrasError(uuidTimbrado);
                                    } else if (sinRespuesta) {
                                        guardarSinRespuestaTrasError();
                                    } else {
                                        cfdisId.setFolio(null);
                                        cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                                    }
                                    limpiarTrasTimbrar();
                                    if (!TimbradoUtil.esUuid(uuidTimbrado) && !sinRespuesta) {
                                        JsfUtil.addErrorMessage("Error al intentar el timbrado1");
                                    }
                                }
                            } else {
                                // CTR-13 punto 8: intento fallido (certificado equivocado o error de timbrado)
                                // no debe consumir un timbre; antes se descontaba aquí incorrectamente.
                                System.out.println(cfdisId.getRespuestaTimbrado());
                                downLoadFile3 = null;
                                JsfUtil.addErrorMessage("No se timbró. La captura se conserva: corrija el dato y vuelva a facturar.");
                            }
                        } else {
                            JsfUtil.addErrorMessage("Los timbres que tenía asignados se han terminado. La captura se conserva.");
                            downLoadFile3 = null;
                        }
                    } else {
                        JsfUtil.addErrorMessage("Los timbres que tenía asignados se han terminado. La captura se conserva.");
                        downLoadFile3 = null;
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
        archivo = new RnGcArchivosTbl();
        cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setFechaCreacion(new Date());
        cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        cfdisId.setUltimaFechaActualizacion(new Date());
        cfdisId.setRfcReceptor(personas.getRfc());
        cfdisId.setNombreReceptor(nombreReceptorSat());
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
        // Los conceptos se muestran en cuanto se agregan, aunque todavía no se haya
        // elegido el tipo de comprobante en «Editar»; antes la tabla salía vacía
        // mientras los totales sí los contaban.
        if (!"P".equals(cfdisId.getTipoComprobante()) && cfdisLineas != null) {
            itemsFactura = cfdisLineas;
        }
        if (cfdisId.getTipoComprobante() != null) {
            if (cfdisId.getTipoComprobante().equals("P")) {
                this.itemsFactura = new ArrayList<>(1);
                this.cfdisLineas = new ArrayList<>(1);
                lineas.setId((int) (Math.random() * 999999999));
                lineas.setClaveProdServ("84111506");
                lineas.setCantidad(1.0);
                lineas.setClaveUnidad("ACT");
                lineas.setDescripcion("Pago");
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
        // E5: "required" acepta "-"; la línea no se agrega si las claves no son del catálogo del SAT.
        String errorClaves = validarClavesConcepto(lineas.getClaveProdServ(), lineas.getClaveUnidad(), this::existeClaveProdServ);
        if (errorClaves != null) {
            JsfUtil.addErrorMessage(errorClaves);
            FacesContext.getCurrentInstance().validationFailed();
            return cfdisLineas;
        }
        lineas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        lineas.setFechaCreacion(new Date());
        lineas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        lineas.setUltimaFechaActualizacion(new Date());
        lineas.setId((int) (Math.random() * 999999999));
        //setearLineas();
        /*if (!obtenerProductos(lineas)) {
            producServicioFacade.edit(producServicio);
        }*/
        System.out.println("lineas: " + lineas.getId() + " | " + lineas);
        getCfdisLineas().add(lineas);
        lineas = new RnGcCfdisLineasTbl();
        selectedLinea = null;
        producServicio2 = null;
        producServicio = new RnGcProductserviciosTbl();
        return cfdisLineas;
    }

    /**
     * E5: revisa las claves del concepto antes de agregarlo. La clave de producto/servicio debe
     * ser de 8 dígitos y existir en el catálogo del SAT ({@code rn_gc_claveprodserv_tbl}). La
     * clave de unidad solo se revisa por formato (2 o 3 letras mayúsculas o dígitos): el catálogo
     * {@code rn_gc_clavesunidades_tbl} está incompleto (no trae H87 ni E48) y rechazaría claves válidas.
     *
     * @return el mensaje de error, o null si las claves son válidas
     */
    static String validarClavesConcepto(String claveProdServ, String claveUnidad,
            java.util.function.Predicate<String> existeClaveProdServ) {
        String prodServ = claveProdServ == null ? "" : claveProdServ.trim();
        if (!prodServ.matches("\\d{8}")) {
            return "La clave de producto/servicio \"" + prodServ + "\" no es válida: debe ser la clave de 8 dígitos "
                    + "del catálogo del SAT. Corrija el producto antes de agregar el concepto.";
        }
        if (!existeClaveProdServ.test(prodServ)) {
            return "La clave de producto/servicio \"" + prodServ + "\" no existe en el catálogo del SAT. "
                    + "Corrija el producto antes de agregar el concepto.";
        }
        String unidad = claveUnidad == null ? "" : claveUnidad.trim();
        if (!unidad.matches("[A-Z0-9]{2,3}")) {
            return "La clave de unidad \"" + unidad + "\" no es válida: debe ser una clave del catálogo de unidades "
                    + "del SAT (por ejemplo H87 o E48). Corrija el producto antes de agregar el concepto.";
        }
        return null;
    }

    private boolean existeClaveProdServ(String clave) {
        return !em.createNamedQuery("RnGcClaveprodservTbl.findByCClaveProdServ")
                .setParameter("cClaveProdServ", clave)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public boolean validarCliente() {
        boolean var = true;
        if (personas != null && personas.getNombre() != null) {
            System.out.println("nombre : " + personas.getNombre());
            System.out.println("NOMBRE : " + personas.getNombre().toUpperCase());
            if (personas.getNombre().equals(personas.getNombre().toUpperCase())) {
                var = false;
            }
            System.out.println("El nombre es igual");
        }
        return var;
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
        listaUsuarios = new ArrayList<>();
        listaUsuarios = usuariosFacade.obtenerListaUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return listaUsuarios.get(0).getRfc();
    }

    public String obtenerNombreCompletoUsuario() {
        listaUsuarios = new ArrayList<>();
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

    public void ImporteImpuesto(String porcent, Double cantidad, String valorUnit, Double descuento) {
        selectedLinea.setImporteimpuesto(Double.parseDouble(calcularImporteImpuesto(porcent, cantidad, valorUnit, descuento)));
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

    public String trasladadoExento() {
        Double trasladosIva = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Traslado", "002")) {
                    if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002") && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado") && cfdisLineas.get(i).getTipoFactor().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getBase();
                    }
                    if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002") && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado") && cfdisLineas.get(i).getTipoFactor2().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getBase();
                    }
                    if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002") && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado") && cfdisLineas.get(i).getTipoFactor3().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getBase();
                    }
                    if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002") && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado") && cfdisLineas.get(i).getTipoFactor4().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getBase();
                    }
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIva);
    }

    public String trasladadoIva() {
        Double trasladosIva = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Traslado", "002")) {
                    if (cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002") && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado") && !cfdisLineas.get(i).getTipoFactor().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getImporteimpuesto();
                    }
                    if (cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002") && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado") && !cfdisLineas.get(i).getTipoFactor2().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getImporteImpuesto2();
                    }
                    if (cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002") && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado") && !cfdisLineas.get(i).getTipoFactor3().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getImporteImpuesto3();
                    }
                    if (cfdisLineas.get(i).getImpuesto4() != null && cfdisLineas.get(i).getImpuesto4().equals("002") && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado") && !cfdisLineas.get(i).getTipoFactor4().equals("Exento")) {
                        trasladosIva += cfdisLineas.get(i).getImporteImpuesto4();
                    }
                }
            }
        }
        return new DecimalFormat("0.00").format(trasladosIva);
    }

    public String trasladadoISR() {
        Double trasladosIsr = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Traslado", "001")) {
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
        }
        return new DecimalFormat("0.00").format(trasladosIsr);
    }

    public String trasladadoIEPS() {
        Double trasladadosIEPS = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Traslado", "003")) {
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
        }
        return new DecimalFormat("0.00").format(trasladadosIEPS);
    }

    public String retenidosIva() {
        Double retenidosIva = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Retención", "002")) {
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
        }
        return new DecimalFormat("0.00").format(retenidosIva);
    }

    public String retenidosISR() {
        Double retenidosIsr = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Retención", "001")) {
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
        }
        return new DecimalFormat("0.00").format(retenidosIsr);
    }

    public String retenidosIEPS() {
        Double retenidosIEPS = 0.0;
        if (cfdisLineas != null) {
            for (int i = 0; i < cfdisLineas.size(); i++) {
                String objClave = "02";
                if (cfdisLineas.get(i).getProductoId() != null && cfdisLineas.get(i).getProductoId().getObjetoImpId() != null) {
                    objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                }
                if (declaraImpuestoEnConcepto(objClave, "Retención", "003")) {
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
        }
        return new DecimalFormat("0.00").format(retenidosIEPS);
    }

    public String retenidosLocales() {
        return new DecimalFormat("0.00").format(sumaLocales(listaImpuestosCfdis, "Retención"));
    }

    public String trasladosLocales() {
        return new DecimalFormat("0.00").format(sumaLocales(listaImpuestosCfdis, "Traslado"));
    }

    /** Suma de los impuestos locales de ese tipo («Traslado» o «Retención»). */
    static double sumaLocales(List<RnGcImpuestosCfdisTbl> locales, String tipo) {
        double suma = 0;
        if (locales != null) {
            for (RnGcImpuestosCfdisTbl local : locales) {
                if (tipo.equals(local.getImpuestosLocalesId().getTipoimpuestoId().getTipoImpuesto())) {
                    suma += local.getImporte();
                }
            }
        }
        return suma;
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
        if ("T".equals(cfdisId.getTipoComprobante())) {
            total = 0.0; // en el traslado, SubTotal y Total son cero (estándar de Carta Porte 3.1, 8.A)
        }
        cfdisId.setImporte(total);
        cfdisId.setSaldoInsoluto(total);
        cfdisId.setSaldoPagado(0.0);
        cfdisId.setSaldoPagar(0.0);
        System.out.println("Total: " + total);
        return total;
    }

    /** Moneda y tipo de cambio para el PDF; {@code null} en pesos o sin moneda (XXX), donde no hacen falta. */
    static String monedaTexto(String moneda, Double tipoCambio) {
        if (moneda == null || "MXN".equals(moneda) || "XXX".equals(moneda)) {
            return null;
        }
        return "Moneda: " + moneda + (tipoCambio == null ? "" : "     Tipo de cambio: " + tipoCambio);
    }

    public String importeLetra() {
        NumeroALetra numLetra = new NumeroALetra();
        String importeLetra = String.valueOf(new DecimalFormat("0.00").format(calcularTotal()));
        String letra = numLetra.Convertir(importeLetra, true);
        String firstLtr = letra.substring(0, 1);
        String secondLtrs = letra.substring(1, letra.length() - 5);
        String restLtrs = letra.substring(letra.length() - 5, letra.length());
        firstLtr = firstLtr.toUpperCase();
        secondLtrs = secondLtrs.toLowerCase();
        String res = NumeroALetra.enMoneda(firstLtr + secondLtrs + restLtrs, cfdisId.getMoneda());
        cfdisId.setImporteLetra(res);
        return res;
    }

    /**
     * CTR-13 punto 7/8: solo un CSD vigente y Activo puede timbrar. Se valida
     * ANTES de intentar el timbrado para que un certificado equivocado (p.ej.
     * FIEL) nunca consuma un timbre.
     */
    // ------------------------------------------------------------------ CTR-12 listas negras

    /**
     * CTR-12 (decisión 19/11/2026): si el RFC de la cuenta que factura está en una lista como
     * Presunto o Definitivo, no se factura. Devuelve el mensaje de bloqueo, o null si puede
     * facturar. Si no se pudo revisar, no bloquea (solo se registra en el log).
     */
    String bloqueoListaNegra() {
        String rfc = rfcEmisorListaNegra();
        List<CoincidenciaListaNegra> coincidencias = coincidenciasSinFallar(rfc, "emisor");
        String bloqueo = mensajeBloqueo(rfc, coincidencias);
        if (bloqueo == null) {
            // artículo 69: no bloquea a mano, pero se avisa también en las pantallas que timbran
            // sin el diálogo previo (complemento de pago, Facturas 1.1)
            String aviso = mensajeAvisoCuenta(rfc, coincidencias);
            if (aviso != null) {
                JsfUtil.addWarningMessage(aviso);
            }
        }
        return bloqueo;
    }

    /** Aviso (no bloqueo) si el RFC de la cuenta está en una lista del artículo 69; null si no. */
    static String mensajeAvisoCuenta(String rfc, List<CoincidenciaListaNegra> coincidencias) {
        for (CoincidenciaListaNegra c : avisosCuenta(rfc, coincidencias)) {
            return "Aviso: el RFC de la cuenta (" + rfc + ") está en la lista " + c.getLista() + " del SAT como "
                    + c.getSituacion() + ". Se timbra de todas formas; revíselo en Listas negras > Comparación.";
        }
        return null;
    }

    private String rfcEmisorListaNegra() {
        return cfdisId != null && cfdisId.getRfcEmisor() != null && !cfdisId.getRfcEmisor().trim().isEmpty()
                ? cfdisId.getRfcEmisor()
                : usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()).getRfc();
    }

    /** Si no se pudo revisar un RFC, no se bloquea; solo se registra en el log. */
    private List<CoincidenciaListaNegra> coincidenciasSinFallar(String rfc, String quien) {
        if (rfc == null || rfc.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return listaNegraService.coincidencias(rfc);
        } catch (Exception ex) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.WARNING, "CTR-12: no se pudo revisar el RFC " + quien + " en listas negras", ex);
            return new ArrayList<>();
        }
    }

    /**
     * CTR-12.2: la cuenta que factura y el receptor cuyo estado ya no es vigente pero tienen
     * episodios abiertos; se muestran al timbrar con la leyenda de que todavía no tienen
     * resolución y el usuario decide. No bloquean.
     */
    static List<CoincidenciaListaNegra> sinResolucion(String rfcEmisor, List<CoincidenciaListaNegra> emisor,
            String nombreReceptor, List<CoincidenciaListaNegra> receptor) {
        List<CoincidenciaListaNegra> sin = new ArrayList<>();
        for (CoincidenciaListaNegra c : CoincidenciaListaNegra.sinResolucion(emisor)) {
            sin.add(c.conPersona(null, "Cuenta que factura", rfcEmisor));
        }
        for (CoincidenciaListaNegra c : CoincidenciaListaNegra.sinResolucion(receptor)) {
            sin.add(c.conPersona(null, "Receptor", nombreReceptor));
        }
        return sin;
    }

    /**
     * Mensaje de bloqueo al timbrar a mano si alguna coincidencia del RFC emisor es Presunto o
     * Definitivo. Las listas del artículo 69 no bloquean a mano: se avisan con {@link #avisosCuenta}.
     */
    static String mensajeBloqueo(String rfc, List<CoincidenciaListaNegra> coincidencias) {
        return mensajeBloqueo(rfc, coincidencias, false);
    }

    /** Igual que la otra; en un proceso automático ({@code automatico}) también bloquea el artículo 69. */
    static String mensajeBloqueo(String rfc, List<CoincidenciaListaNegra> coincidencias, boolean automatico) {
        for (CoincidenciaListaNegra c : coincidencias) {
            if (c.isVigente() && (automatico || c.isBloqueaCuentaEnManual())) {
                return "No se puede facturar: el RFC de la cuenta (" + rfc + ") está en la lista " + c.getLista()
                        + " del SAT como " + c.getSituacion() + ". Revíselo en Listas negras > Comparación.";
            }
        }
        return null;
    }

    /**
     * Coincidencias vigentes del RFC de la cuenta que a mano no bloquean (artículo 69): se avisan
     * y se pide confirmar, marcadas como «Cuenta que timbra».
     */
    static List<CoincidenciaListaNegra> avisosCuenta(String rfc, List<CoincidenciaListaNegra> coincidencias) {
        List<CoincidenciaListaNegra> avisos = new ArrayList<>();
        for (CoincidenciaListaNegra c : coincidencias) {
            if (c.isVigente() && !c.isBloqueaCuentaEnManual()) {
                avisos.add(c.conPersona(null, "Cuenta que timbra", rfc));
            }
        }
        return avisos;
    }

    /** Coincidencias del RFC receptor que están vigentes (Presunto o Definitivo). */
    static List<CoincidenciaListaNegra> vigentes(List<CoincidenciaListaNegra> coincidencias) {
        List<CoincidenciaListaNegra> v = new ArrayList<>();
        for (CoincidenciaListaNegra c : coincidencias) {
            if (c.isVigente()) {
                v.add(c);
            }
        }
        return v;
    }

    /** Al elegir el receptor: si su RFC está en alguna lista, muestra el aviso (no bloquea). */
    private void avisarListaNegraReceptor() {
        alertaListaNegra = new ArrayList<>();
        if (personas == null || personas.getRfc() == null || personas.getRfc().trim().isEmpty()) {
            return;
        }
        try {
            alertaListaNegra = listaNegraService.coincidencias(personas.getRfc());
        } catch (Exception ex) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.WARNING, "CTR-12: no se pudo revisar el RFC receptor en listas negras", ex);
            JsfUtil.addWarningMessage("No se pudo revisar si el RFC del receptor está en listas negras. Revíselo en Listas negras > Comparación.");
            return;
        }
        if (!alertaListaNegra.isEmpty()) {
            PrimeFaces.current().ajax().update("AlertaListaNegraForm");
            PrimeFaces.current().executeScript("PF('AlertaListaNegraDialog').show()");
        }
    }

    /** Texto de la confirmación que se muestra al pulsar «Facturar», antes de mandar al PAC. */
    public String getConfirmarAntesDeTimbrar() {
        return TimbradoUtil.CONFIRMAR_ANTES_DE_TIMBRAR;
    }

    /**
     * Botón Facturar: primero revisa el RFC de la cuenta (bloquea) y el del receptor (pide
     * confirmar si está como Presunto o Definitivo). También pide confirmar si alguno de los dos ya
     * no está vigente pero tiene episodios abiertos sin resolución (CTR-12.2). Si todo está bien, la página dispara el
     * timbrado (callback "continuar").
     */
    public void revisarAntesDeTimbrar() {
        String rfcEmisor = rfcEmisorListaNegra();
        List<CoincidenciaListaNegra> emisor = coincidenciasSinFallar(rfcEmisor, "emisor");
        String bloqueo = mensajeBloqueo(rfcEmisor, emisor);
        if (bloqueo != null) {
            JsfUtil.addErrorMessage(bloqueo);
            return;
        }
        List<CoincidenciaListaNegra> receptor = personas == null ? new ArrayList<>() : coincidenciasSinFallar(personas.getRfc(), "receptor");
        List<CoincidenciaListaNegra> vigentesReceptor = new ArrayList<>(avisosCuenta(rfcEmisor, emisor));
        vigentesReceptor.addAll(vigentes(receptor));
        sinResolucionListaNegra = sinResolucion(rfcEmisor, emisor, personas == null ? null : personas.getNombre(), receptor);
        if (vigentesReceptor.isEmpty() && sinResolucionListaNegra.isEmpty()) {
            PrimeFaces.current().ajax().addCallbackParam("continuar", true);
            return;
        }
        alertaListaNegra = vigentesReceptor;
        PrimeFaces.current().ajax().update("ConfirmarTimbradoListaNegraForm");
        PrimeFaces.current().executeScript("PF('ConfirmarTimbradoListaNegraDialog').show()");
    }

    public List<CoincidenciaListaNegra> getAlertaListaNegra() {
        return alertaListaNegra;
    }

    public List<CoincidenciaListaNegra> getSinResolucionListaNegra() {
        return sinResolucionListaNegra;
    }

    private static final String CERTIFICADO_NO_CSD = "El certificado seleccionado no es un CSD válido para timbrar";

    private static boolean esCsd(RnGcCfdisTbl cfdi) {
        RnGcCertificadosTbl cert = cfdi.getCertificados_Id();
        return cert != null && "CSD".equals(cert.getTipo());
    }

    private boolean validarCertificadoParaTimbrado() {
        if (!esCsd(cfdisId)) {
            JsfUtil.addErrorMessage(CERTIFICADO_NO_CSD);
            return false;
        }
        return true;
    }

    /**
     * Datos de un CFDI armado en otra pantalla (nómina individual o conceptos) para timbrarlo con los
     * constructores CFDI 4.0 de esta. Los que no se llenan van vacíos.
     */
    public static class DatosCfdi {
        public RnGcCfdisTbl cfdi;
        public List<RnGcCfdisLineasTbl> lineas;
        public RnGcPersonasTbl receptor;
        public List<RnGcImpuestosCfdisTbl> impuestosLocales;
        /** Documentos que paga un CFDI de pago (tipo P). */
        public List<RnGcCfdisTbl> pagados;
        public List<RnGcCfdisTbl> relacionados;
        public RnGcFirmasTbl firmas;
        /** Recibe el XML, el QR y el PDF timbrados. */
        public RnGcArchivosTbl archivo;
        public RnGcCfdisTbl complementoPago;
        public Double monto;
    }

    /**
     * Arma, sella y timbra en CFDI 4.0 un comprobante de otra pantalla con los mismos constructores que
     * esta (ingreso, egreso o pago), y por el mismo PAC (o el simulado). Lo que el usuario tenga
     * capturado aquí se guarda antes y se regresa después, aunque falle. El resultado queda en
     * {@code datos.cfdi} (UUID, XML, respuesta del PAC) y en {@code datos.archivo} (XML, QR y PDF).
     */
    public synchronized boolean timbrarDesdeOtraPantalla(DatosCfdi datos) throws Exception {
        if (!esCsd(datos.cfdi)) {
            datos.cfdi.setRespuestaTimbrado(CERTIFICADO_NO_CSD);
            return false;
        }
        return conDatosDe(datos, () -> {
            // Mismas revisiones que al facturar aquí; así un rechazo seguro no gasta timbre.
            String impedimento = impedimentoParaTimbrar();
            if (impedimento != null) {
                datos.cfdi.setRespuestaTimbrado(impedimento);
                return false;
            }
            if ("I".equals(cfdisId.getTipoComprobante()) || "E".equals(cfdisId.getTipoComprobante())) {
                importeLetra(); // si se corrigieron conceptos, el guardado es el del total anterior
            }
            return crearXML();
        });
    }

    /** Pone en el CFDI de otra pantalla su total, el saldo y el importe con letra, con el mismo cálculo que va al XML. */
    public synchronized void ponerTotal(DatosCfdi datos) {
        try {
            conDatosDe(datos, () -> {
                importeLetra();
                return true;
            });
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * R5: reenvía al PAC el XML sellado de un CFDI que quedó sin respuesta, sin volver a armarlo ni a
     * sellarlo: si ya estaba timbrado, el PAC regresa el mismo timbre. Para el PDF, los impuestos locales
     * se leen de ese XML y el complemento escolar o de arrendamiento, de lo que se guardó con el CFDI.
     */
    public synchronized ResultadoReenvio reenviarSinRespuesta(DatosCfdi datos) throws Exception {
        ResultadoReenvio resultado = new ResultadoReenvio();
        String xmlSellado = datos.cfdi.getXmlTrama();
        datos.impuestosLocales = impuestosLocalesDelXml(xmlSellado);
        RnGcComplementos complemento = complementoDe(datos.cfdi);
        String[] capturados = {nombreAlumno, curp, nivelEducativo, autRVOE, rfcPago, cuentaPredial};
        try {
            resultado.timbro = conDatosDe(datos, () -> {
                File enviado = ImagenesImpreso.temporal(".xml");
                try {
                    Files.write(enviado.toPath(), xmlSellado.getBytes(StandardCharsets.UTF_8));
                    ponerComplementoGuardado(complemento);
                    boolean timbro = timbra(enviado.getPath(), null);
                    resultado.sinRespuesta = respuestaPacIncierta;
                    resultado.sinPdf = pdfPendiente;
                    return timbro;
                } finally {
                    ImagenesImpreso.borrar(enviado);
                }
            });
        } finally {
            nombreAlumno = capturados[0];
            curp = capturados[1];
            nivelEducativo = capturados[2];
            autRVOE = capturados[3];
            rfcPago = capturados[4];
            cuentaPredial = capturados[5];
        }
        return resultado;
    }

    /**
     * Guarda el complemento elegido con su CFDI. El registro es de un solo CFDI: el de otro no se reutiliza, y si a
     * la factura guardada se le quitó el complemento, se borra el suyo.
     */
    private void guardarComplemento() {
        boolean esDeEsteCfdi = complementoE.getPkId() != null && cfdisId.equals(complementoE.getCfdiId());
        if (complementoSeleccionado == null || complementoSeleccionado.isEmpty()) {
            if (esDeEsteCfdi) {
                ComplementosFacade.remove(complementoE);
                complementoE = new RnGcComplementos();
            }
            return;
        }
        if (!esDeEsteCfdi) {
            complementoE = new RnGcComplementos();
        }
        boolean educativo = "educativo".equals(complementoSeleccionado);
        complementoE.setCfdiId(cfdisId);
        complementoE.setComplementoSeleccionado(complementoSeleccionado);
        complementoE.setComplementoEscuela(educativo);
        if (educativo) {
            complementoE.setNombreAlumno(nombreAlumno);
            complementoE.setAutRVOE(autRVOE);
            complementoE.setCurp(curp);
            complementoE.setNivelEducativo(nivelEducativo);
            complementoE.setRfcPago(rfcPago);
        } else {
            complementoE.setNombreAlumno("arrendamiento".equals(complementoSeleccionado) ? cuentaPredial : "");
            complementoE.setAutRVOE("");
            complementoE.setCurp("");
            complementoE.setNivelEducativo("");
            complementoE.setRfcPago("");
        }
        complementoE = ComplementosFacade.refreshFromDB(complementoE);
    }

    /** Guarda el concepto con su CFDI; sus impuestos locales quedan ligados al registro guardado. */
    private void guardarConcepto(int i) {
        RnGcCfdisLineasTbl capturado = cfdisLineas.get(i);
        RnGcCfdisLineasTbl guardado = lineasCfdisFacade.refreshFromDB(capturado);
        for (RnGcImpuestosCfdisTbl local : getListaImpuestosCfdis()) {
            if (capturado.equals(local.getCfdisLineasId())) {
                local.setCfdisLineasId(guardado);
            }
        }
        cfdisLineas.set(i, guardado);
    }

    private void guardarImpuestosLocales() {
        impCfdisFacade.reemplazar(cfdisId, getListaImpuestosCfdis(), usuarioFirmado.obtenerIdUsuario());
    }

    private void guardarRelacionados() {
        List<RnGcDocumentosRelacionadosTbl> documentos = new ArrayList<>();
        for (RnGcCfdisTbl relacionado : getListaCfdisRelacionados()) {
            RnGcDocumentosRelacionadosTbl documento = new RnGcDocumentosRelacionadosTbl(null, usuarioFirmado.obtenerIdUsuario(),
                    new Date(), usuarioFirmado.obtenerIdUsuario(), new Date());
            documento.setIdDocumento(relacionado.getUuid());
            documento.setSerie(relacionado.getSerie());
            documento.setFolio(relacionado.getFolio() == null ? null : relacionado.getFolio().toString());
            documento.setMoneda(relacionado.getMoneda());
            documento.setMetodoPago(relacionado.getMetodoPago());
            documentos.add(documento);
        }
        docsRelacionadosFacade.reemplazar(cfdisId, documentos);
    }

    /** CFDI relacionados que se guardaron con la factura. */
    private List<RnGcCfdisTbl> relacionadosDe(RnGcCfdisTbl cfdi) {
        List<RnGcCfdisTbl> relacionados = new ArrayList<>();
        for (RnGcDocumentosRelacionadosTbl documento : docsRelacionadosFacade.obtenerDocumentos(cfdi)) {
            RnGcCfdisTbl relacionado = cfdisFacade.obtenerPorUuid(documento.getIdDocumento());
            relacionados.add(relacionado == null ? soloConUuid(documento) : relacionado);
        }
        return relacionados;
    }

    /** El relacionado ya no está en el sistema: al XML solo va su UUID, así que no se pierde la relación. */
    static RnGcCfdisTbl soloConUuid(RnGcDocumentosRelacionadosTbl documento) {
        RnGcCfdisTbl relacionado = new RnGcCfdisTbl();
        relacionado.setId(-documento.getId()); // para elegirlo en la tabla sin confundirlo con otro CFDI
        relacionado.setUuid(documento.getIdDocumento());
        relacionado.setSerie(documento.getSerie());
        return relacionado;
    }

    /**
     * Impuestos locales de la factura que sirve de plantilla, ligados a los conceptos nuevos (en el mismo orden).
     * Las timbradas antes de que se guardaran con el concepto solo los tienen en su XML.
     */
    private List<RnGcImpuestosCfdisTbl> localesDePlantilla(RnGcCfdisTbl plantilla, List<RnGcCfdisLineasTbl> originales,
            List<RnGcCfdisLineasTbl> nuevas) {
        List<RnGcImpuestosCfdisTbl> guardados = impCfdisFacade.deCfdi(plantilla);
        if (!guardados.isEmpty()) {
            return copiarLocales(guardados, originales, nuevas);
        }
        if (nuevas.isEmpty() || plantilla.getXmlTrama() == null || !plantilla.getXmlTrama().contains("implocal")) {
            return new ArrayList<>();
        }
        try {
            List<RnGcImpuestosCfdisTbl> leidos = impuestosLocalesDelXml(plantilla.getXmlTrama());
            for (RnGcImpuestosCfdisTbl leido : leidos) {
                RnGcImpuestosLocalesTbl impuesto = leido.getImpuestosLocalesId();
                leido.setImpuestosLocalesId(impCfdisFacade.completar(impuesto,
                        tasaLocalEnPorcentaje(impuesto.getTasaCuota()), usuarioFirmado.obtenerIdUsuario()));
                leido.setId((int) (Math.random() * 999999999));
                leido.ligarA(conceptoDelLocal(leido, nuevas));
            }
            return leidos;
        } catch (Exception ex) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.WARNING, "Impuestos locales de la plantilla " + plantilla.getId(), ex);
            JsfUtil.addErrorMessage("No se pudieron recuperar los impuestos locales de la plantilla; agréguelos en el concepto.");
            return new ArrayList<>();
        }
    }

    static List<RnGcImpuestosCfdisTbl> copiarLocales(List<RnGcImpuestosCfdisTbl> guardados, List<RnGcCfdisLineasTbl> originales,
            List<RnGcCfdisLineasTbl> nuevas) {
        List<RnGcImpuestosCfdisTbl> copias = new ArrayList<>();
        for (RnGcImpuestosCfdisTbl guardado : guardados) {
            RnGcImpuestosCfdisTbl copia = new RnGcImpuestosCfdisTbl((int) (Math.random() * 999999999));
            copia.setImpuestosLocalesId(guardado.getImpuestosLocalesId());
            copia.setImporte(guardado.getImporte());
            copia.ligarA(nuevas.get(originales.indexOf(guardado.getCfdisLineasId())));
            copias.add(copia);
        }
        return copias;
    }

    /** El XML no dice de qué concepto es el impuesto local: es el que da ese importe con su tasa o, si ninguno, el primero. */
    static RnGcCfdisLineasTbl conceptoDelLocal(RnGcImpuestosCfdisTbl local, List<RnGcCfdisLineasTbl> conceptos) {
        double tasa = Double.parseDouble(tasaLocalEnPorcentaje(local.getImpuestosLocalesId().getTasaCuota())) / 100;
        for (RnGcCfdisLineasTbl concepto : conceptos) {
            if (Math.abs(concepto.getImporte() * tasa - local.getImporte()) < 0.01) {
                return concepto;
            }
        }
        return conceptos.get(0);
    }

    /** Deja elegido el complemento de la factura recuperada, o ninguno si no lleva: no queda el de la anterior. */
    void recuperarComplemento(RnGcComplementos guardado) {
        complementoE = new RnGcComplementos();
        complementoSeleccionado = "";
        nombreAlumno = null;
        curp = null;
        nivelEducativo = null;
        autRVOE = null;
        rfcPago = null;
        cuentaPredial = null;
        ponerComplementoGuardado(guardado);
        onComplementoChange();
    }

    private RnGcComplementos complementoDe(RnGcCfdisTbl cfdi) {
        List<RnGcComplementos> guardados = ComplementosFacade.obtenerXcfdiID(cfdi);
        return guardados == null || guardados.isEmpty() ? null : guardados.get(0);
    }

    /** Complemento escolar o de arrendamiento guardado con el CFDI; la cuenta predial se guarda en el nombre del alumno. */
    void ponerComplementoGuardado(RnGcComplementos complemento) {
        if (complemento == null) {
            return;
        }
        complementoSeleccionado = complemento.getComplementoSeleccionado();
        if ("arrendamiento".equals(complementoSeleccionado)) {
            cuentaPredial = complemento.getNombreAlumno();
            return;
        }
        nombreAlumno = complemento.getNombreAlumno();
        curp = complemento.getCurp();
        nivelEducativo = complemento.getNivelEducativo();
        autRVOE = complemento.getAutRVOE();
        rfcPago = complemento.getRfcPago();
    }

    /** Impuestos locales de un CFDI ya sellado (complemento implocal 1.0), para los totales de su impreso. */
    static List<RnGcImpuestosCfdisTbl> impuestosLocalesDelXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        List<RnGcImpuestosCfdisTbl> impuestos = new ArrayList<>();
        agregarLocales(impuestos, doc, "RetencionesLocales", "ImpLocRetenido", "TasadeRetencion", "Retención");
        agregarLocales(impuestos, doc, "TrasladosLocales", "ImpLocTrasladado", "TasadeTraslado", "Traslado");
        return impuestos;
    }

    private static void agregarLocales(List<RnGcImpuestosCfdisTbl> impuestos, Document doc, String nodo, String atributoNombre,
            String atributoTasa, String tipo) {
        org.w3c.dom.NodeList nodos = doc.getElementsByTagNameNS("http://www.sat.gob.mx/implocal", nodo);
        for (int i = 0; i < nodos.getLength(); i++) {
            Element local = (Element) nodos.item(i);
            mx.com.rocketnegocios.entities.RnGcTipoimpuestoTbl tipoImpuesto = new mx.com.rocketnegocios.entities.RnGcTipoimpuestoTbl();
            tipoImpuesto.setTipoImpuesto(tipo);
            RnGcImpuestosLocalesTbl impuesto = new RnGcImpuestosLocalesTbl();
            impuesto.setNombreImpuesto(local.getAttribute(atributoNombre));
            impuesto.setTipoimpuestoId(tipoImpuesto);
            if (!local.getAttribute(atributoTasa).isEmpty()) { // en el XML va en porcentaje y aquí se captura como fracción
                impuesto.setTasaCuota(new BigDecimal(local.getAttribute(atributoTasa)).movePointLeft(2).doubleValue());
            }
            RnGcImpuestosCfdisTbl importe = new RnGcImpuestosCfdisTbl();
            importe.setImpuestosLocalesId(impuesto);
            importe.setImporte(Double.valueOf(local.getAttribute("Importe")));
            impuestos.add(importe);
        }
    }

    /** Resultado de {@link #reenviarSinRespuesta}: si no timbró ni quedó sin respuesta, el PAC no lo aceptó. */
    public static class ResultadoReenvio {
        public boolean timbro;
        public boolean sinRespuesta;
        public boolean sinPdf;
    }

    /** Pone los datos en esta pantalla mientras corre la acción y al final regresa lo que había. */
    private boolean conDatosDe(DatosCfdi datos, java.util.concurrent.Callable<Boolean> accion) throws Exception {
        RnGcCfdisTbl cfdisIdAntes = cfdisId;
        List<RnGcCfdisLineasTbl> cfdisLineasAntes = cfdisLineas;
        List<RnGcCfdisLineasTbl> itemsFacturaAntes = itemsFactura;
        RnGcPersonasTbl personasAntes = personas;
        List<RnGcImpuestosCfdisTbl> listaImpuestosCfdisAntes = listaImpuestosCfdis;
        List<RnGcCfdisTbl> listaCfdisAntes = listaCfdis;
        List<RnGcCfdisTbl> listaCfdisRelacionadosAntes = listaCfdisRelacionados;
        RnGcFirmasTbl firmasAntes = firmas;
        RnGcArchivosTbl archivoAntes = archivo;
        RnGcCfdisTbl complementoPagoAntes = complementoPago;
        Double montoAntes = monto;
        String complementoSeleccionadoAntes = complementoSeleccionado;
        String tipoCartaPorteAntes = tipoCartaPorte;
        boolean confirmacionAntes = confirmacion;
        boolean pdfPendienteAntes = pdfPendiente;
        boolean respuestaPacInciertaAntes = respuestaPacIncierta;
        StreamedContent downLoadFile2Antes = downLoadFile2;
        StreamedContent downLoadFile3Antes = downLoadFile3;
        try {
            cfdisId = datos.cfdi;
            cfdisLineas = datos.lineas == null ? new ArrayList<>() : datos.lineas;
            itemsFactura = cfdisLineas;
            personas = datos.receptor;
            listaImpuestosCfdis = datos.impuestosLocales == null ? new ArrayList<>() : datos.impuestosLocales;
            listaCfdis = datos.pagados == null ? new ArrayList<>() : datos.pagados;
            listaCfdisRelacionados = datos.relacionados == null ? new ArrayList<>() : datos.relacionados;
            firmas = datos.firmas == null ? new RnGcFirmasTbl() : datos.firmas;
            archivo = datos.archivo;
            complementoPago = datos.complementoPago;
            monto = datos.monto == null ? 0.0 : datos.monto;
            // Sin Carta Porte ni complementos de esta pantalla que hayan quedado seleccionados.
            complementoSeleccionado = null;
            tipoCartaPorte = null;
            confirmacion = false;
            return accion.call();
        } finally {
            cfdisId = cfdisIdAntes;
            cfdisLineas = cfdisLineasAntes;
            itemsFactura = itemsFacturaAntes;
            personas = personasAntes;
            listaImpuestosCfdis = listaImpuestosCfdisAntes;
            listaCfdis = listaCfdisAntes;
            listaCfdisRelacionados = listaCfdisRelacionadosAntes;
            firmas = firmasAntes;
            archivo = archivoAntes;
            complementoPago = complementoPagoAntes;
            monto = montoAntes;
            complementoSeleccionado = complementoSeleccionadoAntes;
            tipoCartaPorte = tipoCartaPorteAntes;
            confirmacion = confirmacionAntes;
            pdfPendiente = pdfPendienteAntes;
            respuestaPacIncierta = respuestaPacInciertaAntes;
            downLoadFile2 = downLoadFile2Antes;
            downLoadFile3 = downLoadFile3Antes;
        }
    }

    // CTR-08.6: reglas que se pueden revisar sin el PAC; solo Ingreso y Egreso.
    List<String> erroresReglasCfdi() {
        List<String> errores = new ArrayList<>();
        if (!"P".equals(cfdisId.getTipoComprobante()) && getCfdisLineas().isEmpty()) { // Anexo 20: al menos un concepto
            errores.add("Agregue al menos un concepto antes de timbrar");
        }
        if ("P".equals(cfdisId.getTipoComprobante())) {
            boolean conTipo = cfdisId.getTipoRelacion() != null && !cfdisId.getTipoRelacion().isEmpty();
            if (conTipo == getListaCfdisRelacionados().isEmpty()) { // el XML omitiría la relación sin avisar
                errores.add("Para sustituir un pago elija el tipo de relación 04 y agregue el pago que se sustituye");
            }
            agregarErroresReceptorGenerico(errores);
        }
        if (!"I".equals(cfdisId.getTipoComprobante()) && !"E".equals(cfdisId.getTipoComprobante())) {
            return errores;
        }
        if ("E".equals(cfdisId.getTipoComprobante()) && !relacionDeEgresoCompleta()) {
            errores.add("Una nota de crédito (Egreso) debe relacionarse con su factura: elija el tipo de relación "
                    + "y agregue el CFDI relacionado en «Datos de la Factura». Solo el descuento a ventas futuras "
                    + "va sin relación, con forma de pago 23 (Novación)");
        }
        String formaPago = cfdisId.getFormaPago();
        if ("PPD".equals(cfdisId.getMetodoPago()) && !"99".equals(formaPago)) { // CFDI40105
            errores.add("Con método de pago PPD la forma de pago debe ser 99 (Por definir)");
        }
        if ("PUE".equals(cfdisId.getMetodoPago()) && (formaPago == null || formaPago.isEmpty() || "99".equals(formaPago))) {
            errores.add("Con método de pago PUE la forma de pago debe ser distinta de 99");
        }
        String moneda = cfdisId.getMoneda();
        if (moneda != null && !"MXN".equals(moneda) && !"XXX".equals(moneda)
                && (cfdisId.getTipoCambio() == null || cfdisId.getTipoCambio() <= 0)) { // CFDI40115
            errores.add("La moneda " + moneda + " requiere un tipo de cambio mayor a 0");
        }
        if (personas.getNombre() == null || personas.getNombre().trim().isEmpty()) {
            errores.add("El receptor no tiene nombre");
        }
        String codigoPostal = codigoPostalReceptorSat();
        if (codigoPostal == null || !codigoPostal.matches("\\d{5}")) {
            errores.add("El código postal del receptor debe tener 5 dígitos");
        }
        agregarErroresReceptorGenerico(errores);
        if (isFacturaGlobal()) {
            errores.addAll(FacturaGlobal.errores(cfdisId, cfdisLineas, fechaLocal(fechaDeFactura()).getYear()));
        }
        for (int i = 0; i < cfdisLineas.size(); i++) {
            RnGcCfdisLineasTbl linea = cfdisLineas.get(i);
            String concepto = "Concepto " + (i + 1) + ": ";
            if (linea.getValorUnit() <= 0) { // CFDI40166
                errores.add(concepto + "el valor unitario debe ser mayor a 0");
            }
            if (linea.getDescuento() != null && linea.getDescuento() > linea.getImporte()) {
                errores.add(concepto + "el descuento no puede ser mayor al importe");
            }
            if ("07".equals(objetoImpDeLinea(linea)) && !trasladaIeps(linea)) { // CFDI140227
                errores.add(concepto + "el objeto de impuesto 07 requiere un traslado de IEPS");
            }
            String errorPedimento = Pedimento.error(linea.getNoPedimento());
            if (errorPedimento != null) { // CFDI40194
                errores.add(concepto + errorPedimento);
            }
        }
        return errores;
    }

    private void agregarErroresReceptorGenerico(List<String> errores) {
        if (personas == null || !RfcGenerico.es(personas.getRfc())) {
            return;
        }
        if ("I".equals(cfdisId.getTipoComprobante()) && !RfcGenerico.USO.equals(cfdisId.getUsoCfdi())) {
            errores.add("Con el RFC genérico " + personas.getRfc() + " el uso de la factura es S01 (Sin efectos fiscales)");
        }
        errores.addAll(RfcGenerico.erroresExtranjero(personas.getRfc(), personas.getNombre(), personas.getPais(),
                personas.getNumRegIdTrib()));
    }

    /**
     * El egreso se relaciona con su ingreso; solo el descuento a ventas futuras se emite sin relación, con forma de
     * pago 23 (Anexo 20, guía de llenado, apéndice 5). El tipo de relación queda libre: el de un anticipo lleva 07
     * (apéndice 6).
     */
    private boolean relacionDeEgresoCompleta() {
        if (getListaCfdisRelacionados().isEmpty()) {
            return FORMA_PAGO_NOVACION.equals(cfdisId.getFormaPago());
        }
        return cfdisId.getTipoRelacion() != null && !cfdisId.getTipoRelacion().isEmpty();
    }

    /** Primera regla que no cumple un ingreso o egreso, o el bloqueo por lista negra; null si se puede timbrar. */
    String impedimentoParaTimbrar() {
        if (!"I".equals(cfdisId.getTipoComprobante()) && !"E".equals(cfdisId.getTipoComprobante())) {
            return null;
        }
        List<String> errores = erroresReglasCfdi();
        return errores.isEmpty() ? bloqueoListaNegra() : errores.get(0);
    }

    private void agregarErrorCodigoPostal(List<String> errores, String lugar, String pais, String codigoPostal,
            String estado, String municipio) {
        if (!"MEX".equals(pais)) {
            return;
        }
        String error = MercanciaCartaPorte.errorCodigoPostal(lugar, codigoPostal, estado, municipio,
                codigosPostalesFacade.buscarporCodigo(codigoPostal));
        if (error != null) {
            errores.add(error);
        }
    }

    /** La unidad de la carta porte necesita su peso: sin él no se puede armar PesoBrutoVehicular. */
    private List<String> erroresCartaPorte() {
        List<String> errores = new ArrayList<>();
        boolean llevaCartaPorte = confirmacion
                && ("T".equals(cfdisId.getTipoComprobante()) || "I".equals(cfdisId.getTipoComprobante()));
        if (llevaCartaPorte && cartaPorte != null && cartaPorte.getUnidadId() != null) {
            String error = MercanciaCartaPorte.errorPesoVehicular(cartaPorte.getUnidadId().getPesoVehicular());
            if (error != null) {
                errores.add(error);
            }
            String errorRemolque = MercanciaCartaPorte.errorRemolque(cartaPorte.getUnidadId());
            if (errorRemolque != null) {
                errores.add(errorRemolque);
            }
            String errorPropietario = MercanciaCartaPorte.errorPropietario(cartaPorte.getUnidadId(), cfdisId.getRfcEmisor());
            if (errorPropietario != null) {
                errores.add(errorPropietario);
            }
            List<RnGcCfdisLineasTbl> mercancias = new ArrayList<>(listaprod1);
            mercancias.addAll(listaprod2);
            mercancias.addAll(listaprod3);
            for (RnGcCfdisLineasTbl mercancia : mercancias) {
                String errorPeligroso = mercancia.getProductoId() == null ? null
                        : MercanciaCartaPorte.errorMaterialPeligroso(mercancia.getProductoId());
                if (errorPeligroso != null) {
                    errores.add(errorPeligroso);
                }
            }
            agregarErrorCodigoPostal(errores, "origen", cartaPorte.getClavePais(), cartaPorte.getCodPostal(),
                    cartaPorte.getClaveEstado(), cartaPorte.getClaveMunicipio());
            for (int i = 0; i < destinos.size(); i++) {
                RnGcCpOrigendestinoTbl destino = destinos.get(i);
                agregarErrorCodigoPostal(errores, "destino " + (i + 1), destino.getClavePais(), destino.getCodPostal(),
                        destino.getClaveEstado(), destino.getClaveMunicipio());
            }
            String errorSeguro = MercanciaCartaPorte.errorSeguroAmbiental(cartaPorte.getUnidadId(), mercancias);
            if (errorSeguro != null) {
                errores.add(errorSeguro);
            }
        }
        if (llevaCartaPorte && cartaPorte != null && cartaPorte.getConductorId() != null) {
            String error = MercanciaCartaPorte.errorOperador(cartaPorte.getConductorId().getClaveFigura(),
                    cartaPorte.getConductorId().getNumeroLicencia());
            if (error != null) {
                errores.add(error);
            }
        }
        if (llevaCartaPorte && "I".equals(cfdisId.getTipoComprobante()) && "Traslado".equals(tipoCartaPorte)) {
            // si no, se timbrarían dos CFDI: el traslado y el ingreso
            errores.add("La carta porte de una factura de ingreso debe ser «Carta Porte Ingreso»; "
                    + "para un traslado elija el tipo de comprobante T");
        }
        if (llevaCartaPorte && "I".equals(cfdisId.getTipoComprobante())) {
            List<String> claves = new ArrayList<>();
            for (RnGcCfdisLineasTbl linea : cfdisLineas) {
                claves.add(linea.getClaveProdServ());
            }
            String errorFlete = MercanciaCartaPorte.errorServicioIngreso(claves);
            if (errorFlete != null) {
                errores.add(errorFlete);
            }
        }
        return errores;
    }

    /**
     * La cuenta predial es la del inmueble que ampara el concepto (Anexo 20, guía de llenado, nodo CuentaPredial): con
     * claves del grupo 801315, arrendamiento, solo va en esos conceptos. Si ninguno la usa, va en todos.
     */
    static boolean llevaCuentaPredial(RnGcCfdisLineasTbl linea, List<RnGcCfdisLineasTbl> lineas) {
        return esArrendamiento(linea) || lineas.stream().noneMatch(FacturarController::esArrendamiento);
    }

    private static boolean esArrendamiento(RnGcCfdisLineasTbl linea) {
        return linea.getClaveProdServ() != null && linea.getClaveProdServ().startsWith("801315");
    }

    private boolean trasladaIeps(RnGcCfdisLineasTbl linea) {
        return esTrasladoIeps(linea.getTipoImpuesto(), linea.getImpuesto())
                || esTrasladoIeps(linea.getTipoImpuesto2(), linea.getImpuesto2())
                || esTrasladoIeps(linea.getTipoImpuesto3(), linea.getImpuesto3())
                || esTrasladoIeps(linea.getTipoImpuesto4(), linea.getImpuesto4());
    }

    private boolean esTrasladoIeps(String tipoImpuesto, String impuesto) {
        return "Traslado".equals(tipoImpuesto) && "003".equals(impuesto);
    }

    // CFDI40114 admite 1 con MXN; CFDI40116 prohíbe el atributo con XXX.
    private String tipoCambioSat() {
        if ("XXX".equals(cfdisId.getMoneda())) {
            return null;
        }
        return "MXN".equals(cfdisId.getMoneda()) ? "1" : String.valueOf(cfdisId.getTipoCambio());
    }

    public boolean crearXML() throws Exception {
        System.out.println("crearXML");
        String cadOrig = "";
        boolean valor = false;
        try {
            System.out.println("Probando");
            File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0.xslt"));            //Inicio calcula cadena original
            StreamSource sourceXSL = new StreamSource(xslt);
            System.out.println("Probando2");
            if (cfdisId.getTipoComprobante().equals("I") || cfdisId.getTipoComprobante().equals("E")) {
                valor = crearXmlIngEgre();
            }
            if (cfdisId.getTipoComprobante().equals("P")) {
                valor = crearXmlPago();
            }
            if (cfdisId.getTipoComprobante().equals("T") && confirmacion) {
                valor = crearXMLCartaPorte();
            }

        } catch (NullPointerException ex) {
            System.out.println("Error3: " + ex.getMessage());
            JsfUtil.addErrorMessage("Error al ingresar datos");               //*/
        }
        System.out.println("valor1: " + valor);
        return valor;
    }

    public String leerCfdi(File xml) {
        File archivo1 = xml;
        FileReader fr = null;
        BufferedReader br = null;
        String linea = " ";
        try {
            //fr = new FileReader(archivo1);
            //br = new BufferedReader(fr);
            br = new BufferedReader(new InputStreamReader(new FileInputStream(archivo1), StandardCharsets.UTF_8));

            while ((linea = br.readLine()) != null) {
                System.out.println("Lineas del archivo XML: " + linea);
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
        return linea;
    }

    public String crearCertificado() throws Exception {
        String certificadoB64 = new String(Base64.getEncoder().encode(cfdisId.getCertificados_Id().getCertificadoSelloDigital()));
        System.out.println("certificado: " + certificadoB64);
        return certificadoB64;
    }

    public String crearSello(String xml) throws Exception {
        String xml1 = xml.replace("FILTRO ACEITE", "Filtro Aceite");
        PKCS8Key pkcs8 = new PKCS8Key(cfdisId.getCertificados_Id().getLlavePrivada(), cfdisId.getCertificados_Id().getContraseniaLlavePrivada().toCharArray());
        KeyFactory privateKeyFact = KeyFactory.getInstance("RSA");
        PKCS8EncodedKeySpec pkcs8Encoded = new PKCS8EncodedKeySpec(pkcs8.getDecryptedBytes());
        PrivateKey privateKey = privateKeyFact.generatePrivate(pkcs8Encoded);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        //byte[] cadenaOriginalArray = xml1.getBytes();
        // 🔥 FORZAR UTF-8 (CRÍTICO)
        byte[] cadenaOriginalArray = xml1.getBytes(StandardCharsets.UTF_8); // LO AGREGUE
        System.out.println("Cadena original recibida:");
        System.out.println(xml1);
        signature.update(cadenaOriginalArray);
        String firma = new String(Base64.getEncoder().encode(signature.sign()));
        System.out.println("firma: " + firma);
        return firma;
    }

    public boolean modificarXml(String xml, File xmlAc) throws Exception {
        DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
        docFactory.setNamespaceAware(true); // 🔥 IMPORTANTE
        DocumentBuilder builder = docFactory.newDocumentBuilder();
        Document doc = builder.parse(xmlAc);
        leerCfdi(xmlAc);
        boolean valorModifica = false;
        File tempFile = xmlAc;
        NodeList items = doc.getElementsByTagName("cfdi:Comprobante");
        for (int i = 0; i < items.getLength(); i++) {
            Element element = (Element) items.item(i);
            //if (element.getAttribute("Sello").isEmpty()) {
            element.setAttribute("Sello", crearSello(xml));
            //}
            //if (element.getAttribute("Certificado").isEmpty()) {
            element.setAttribute("Certificado", crearCertificado());
            //}
        }
        Transformer transformer = TransformerFactory.newInstance().newTransformer();

        // Forzar UTF-8 (Muy importante)
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        transformer.setOutputProperty(OutputKeys.METHOD, "xml");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");

        Result output = new StreamResult(tempFile);
        Source input = new DOMSource(doc);
        transformer.transform(input, output);
        if (timbra(tempFile.getPath(), xml)) {
            valorModifica = true;
        }
        return valorModifica;
    }

    /**
     * Manda al PAC el XML sellado del archivo. Solo cuenta como timbrado si regresa un
     * TimbreFiscalDigital con UUID válido (R8). Si no hubo respuesta, o llegó sin error y sin timbre
     * (R17), no se sabe si timbró: el XML enviado queda en el CFDI con estatus
     * {@link TimbradoUtil#SIN_RESPUESTA} para reenviarlo igual (R5).
     */
    public boolean timbra(String nombre, String cadOriginal) {
        boolean valorTimbra = false;
        pdfPendiente = false;
        respuestaPacIncierta = false;
        String xml = null;
        try {
            xml = new String(Files.readAllBytes(Paths.get(nombre)), StandardCharsets.UTF_8);
            cfdisId.setXmlTrama(xml);
            // A1: si el XML no cumple los XSD del SAT, no se manda al PAC ni se gasta un timbre.
            List<String> erroresXsd = ValidadorXsd.revisar(xml);
            if (!erroresXsd.isEmpty()) {
                JsfUtil.addErrorMessage(ValidadorXsd.resumen(erroresXsd, 1000));
                cfdisId.setRespuestaTimbrado(ValidadorXsd.resumen(erroresXsd, 250));
                return false;
            }
            Sefactura sf = PacSimulado.clienteParaTimbrar(); // URL y credenciales: ConfigPac; null con el PAC simulado
            RespuestaTimbrado rt = PacSimulado.pedirTimbreConReenvio(sf, xml);
            String xmlTimbrado = rt.getXml();
            RespuestaPac.Timbre timbre = RespuestaPac.leer(xmlTimbrado);
            if (timbre == null && rt.getResultado() != null && !rt.getResultado().trim().isEmpty()) {
                System.out.println("Error al generar timbrado: " + rt.getResultado());
                JsfUtil.addErrorMessage("Error " + rt.getResultado());
                cfdisId.setRespuestaTimbrado(rt.getResultado());
            } else if (timbre == null) {
                dejarSinRespuesta(xml, "el PAC respondió sin TimbreFiscalDigital");
            } else {
                System.out.println("xmlTimbrado: " + xmlTimbrado);
                cfdisId.setXmlTrama(xmlTimbrado);
                cfdisId.setUuid(timbre.getUuid());
                cfdisId.setEstatus("Timbrado");
                cfdisId.setRespuestaTimbrado("Timbrado de forma correcta");
                archivo.setArchivoXml(xmlTimbrado.getBytes(StandardCharsets.UTF_8));
                // R1: el PAC ya timbró; si falla el QR o el PDF, el CFDI se guarda igual y se avisa.
                valorTimbra = true;
                try {
                    // Si el PAC no manda el QR (o es el simulado), se arma con los datos del CFDI.
                    byte[] codQR = RespuestaPac.qr(rt.getCadenaCodigo(), timbre);
                    archivo.setArchivoQR(codQR);
                    if (!"P".equals(cfdisId.getTipoComprobante())) {
                        crearPDF(timbre.getSelloSat(), timbre.getNoCertificadoSat(), timbre.getFechaTimbrado(), timbre.getUuid(),
                                timbre.getSelloCfd(), codQR, cadOriginal, timbre.getRfcProvCertif());
                    } else {
                        crearPDFPago(timbre.getSelloSat(), timbre.getNoCertificadoSat(), timbre.getFechaTimbrado(), timbre.getUuid(),
                                timbre.getSelloCfd(), codQR, cadOriginal, timbre.getRfcProvCertif());
                    }
                } catch (Exception ePdf) {
                    pdfPendiente = true;
                    Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE,
                            "CFDI timbrado con UUID " + timbre.getUuid() + ", pero no se pudo generar el PDF", ePdf);
                }
            }
        } catch (PacSimulado.SinRespuestaException e) {
            dejarSinRespuesta(xml, e.getMessage());
        } catch (Exception e) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE, "No se pudo timbrar el CFDI", e);
            if (!valorTimbra) {
                cfdisId.setRespuestaTimbrado(SIN_ENVIAR);
            }
        }
        return valorTimbra;
    }

    /** El XML queda también en el log, por si no se puede guardar el CFDI. */
    private void dejarSinRespuesta(String xmlSellado, String motivo) {
        respuestaPacIncierta = true;
        TimbradoUtil.marcarSinRespuesta(cfdisId, xmlSellado, motivo);
        Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE,
                "CFDI sin timbre ({0}). XML sellado enviado: {1}", new Object[]{motivo, xmlSellado});
    }

    /** Imágenes de un impreso con el logo del emisor y, si se da, su código QR. */
    private ImagenesImpreso imagenes(byte[] codigoQR) throws IOException {
        return new ImagenesImpreso(obtenerImagen(), codigoQR);
    }

    public void vistaPreviaPDF() throws Exception {
        if (cfdisId.getTipoComprobante().equals("I") || cfdisId.getTipoComprobante().equals("E")) {
            System.out.println("IngEgre: " + cfdisId.getTipoComprobante());
            verPDF();
        }
    }

    public void vistaPreviaComplemento() {
        System.out.println("Pago: " + cfdisId.getTipoComprobante());
        verPdfPago();
    }

    public void verPdfPago() {
        try (ImagenesImpreso imagenes = imagenes(null)) { // sin timbre no hay QR
            System.out.println("ENTRO A VISUALIZAR LA FACURA PREVIA Pago");
            RnGcUsuariosTbl usuario = new RnGcUsuariosTbl();
            usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            cfdisId.setNombreEmisor(usuario.getNombreCompleto());
            cfdisId.setRfcEmisor(usuario.getRfc());
            System.out.println("Usuario: " + usuario);
            System.out.println("RFCEmisor: " + cfdisId.getRfcEmisor());
            System.out.println("UsoCFDI: " + cfdisId.getUsoCfdi());
            System.out.println("RegimenFiscal: " + cfdisId.getClaveRegimenFiscal());
            //Crea el Map para setear los valores de la factura
            Map<String, Object> parametros = new HashMap<String, Object>();
            parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
            parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
            parametros.put("RFC_Receptor", personas.getRfc());
            parametros.put("Nombre_Receptor", nombreReceptorSat());
            parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
            parametros.put("Folio_Fiscal", cfdisId.getFolio());
            parametros.put("NoSerie_CSD", cfdisId.getSerie());
            parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
            parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            parametros.put("EfectoComprobante", "P - Pago");
            System.out.println("Parametros: " + parametros);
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
            if (cfdisId.getUsoCfdi() != null) {
                switch (cfdisId.getUsoCfdi()) {
                    case "P01":
                        parametros.put("Uso_CFDI", "P01 - Por definir");
                        break;
                    case "S01":
                        parametros.put("Uso_CFDI", "Sin efectos fiscales");
                        break;
                    case "CP01":
                        parametros.put("Uso_CFDI", "CP01 - Pagos");
                        break;
                    default:
                        parametros.put("Uso_CFDI", "-");
                        break;
                }
            }
            List<RnGcRegimenfiscalTbl> listaRegimen = regimenFacade.findAll();
            if (cfdisId.getClaveRegimenFiscal() != null) {
                for (RnGcRegimenfiscalTbl reg : listaRegimen) {
                    if (cfdisId.getClaveRegimenFiscal().equals(String.valueOf(reg.getClaveRegimenFiscal()))) {
                        parametros.put("RegimenFiscal", reg.getClaveRegimenFiscal() + " - " + reg.getDescripcion());
                    }
                }
            }
            ponerTextoImpreso(parametros);
            parametros.put("RegimenFiscalReceptor", regimenReceptorImpreso());
            parametros.put("CodigoPostalReceptor", "" + codigoPostalReceptorSat());
            System.out.println("ListaCfdis: " + listaCfdis);
            parametros.put("fechaPago", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaPago()));
            parametros.put("moneda", cfdisId.getMonedaP());
            parametros.put("monto", cfdisId.getMontoPago());
            parametros.put("Logo", imagenes.getLogo());
            parametros.put("listaCfdis", listaCfdis);
            parametros.put("FormaPago", formaPagoConDescripcion(cfdisId.getFormaPagoP()));
            parametros.put("RFCEmisorCuentaOrdenante", cfdisId.getRfcEmisorCuentaOrigen());
            parametros.put("NombreBancoCuentaOrdenante", cfdisId.getNombreBanco());
            parametros.put("NumeroCuentaOrdenante", cfdisId.getCuentaOrdenante());
            parametros.put("RFCEmisorCuentaBeneficiario", cfdisId.getRfcEmisorCuentaBeneficiaria());
            parametros.put("NumeroCuentaBeneficiario", cfdisId.getCuentaBeneficiaria());

            if (cfdisId.getMonedaP().equals("MXN") || cfdisId.getMonedaP().equals("XXX")) {
                parametros.put("tipoCambio", "1.0");
            } else {
                parametros.put("tipoCambio", cfdisId.getTipoCambioP());
            }

            parametros.put("importeLetra", cfdisId.getImporteLetra());
            ponerImpuestosPagoEnPdf(parametros); // la vista previa muestra los mismos impuestos que llevará el XML
            File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/complementoPago.jasper"));
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());

            byte[] pdf = JasperExportManager.exportReportToPdf(jasperPrint);
            InputStream streamPdf = new ByteArrayInputStream(pdf);

            //downLoadFile = new DefaultStreamedContent(streamPdf, "document/pdf", "Factura_" + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".pdf");
            downLoadFile = new DefaultStreamedContent(streamPdf, "document/pdf", cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".pdf");

        } catch (Exception ex) {
            System.out.println("Ocurrio un error en la descarga del archivo PDF");
        }
    }

    public void verPDF() throws Exception {
        try (ImagenesImpreso imagenes = imagenes(null)) { // sin timbre no hay QR
            System.out.println("ENTRO A VISUALIZAR LA FACURA PREVIA IngreEgre");
            System.out.println("RFCEmisor: " + cfdisId.getRfcEmisor());
            System.out.println("UsoCFDI: " + cfdisId.getUsoCfdi());
            System.out.println("RegimenFiscal: " + cfdisId.getClaveRegimenFiscal());
            //Crea el Map para setear los valores de la factura
            Map<String, Object> parametros = new HashMap<String, Object>();
            parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
            parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
            parametros.put("RFC_Receptor", personas.getRfc());
            parametros.put("Nombre_Receptor", nombreReceptorSat());
            parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
            parametros.put("Folio_Fiscal", cfdisId.getFolio());
            parametros.put("NoSerie_CSD", cfdisId.getSerie());
            parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
            parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            parametros.put("Logo", imagenes.getLogo());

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
                for (RnGcCatalogosusosTbl us : listaUsos) {
                    if (cfdisId.getUsoCfdi().equals(us.getCUsoCFDI())) {
                        parametros.put("Uso_CFDI", us.getCUsoCFDI() + " - " + us.getDescripcion());
                    }
                }
            }
            List<RnGcRegimenfiscalTbl> listaRegimen = regimenFacade.findAll();
            if (cfdisId.getClaveRegimenFiscal() != null) {
                for (RnGcRegimenfiscalTbl reg : listaRegimen) {
                    if (cfdisId.getClaveRegimenFiscal().equals(String.valueOf(reg.getClaveRegimenFiscal()))) {
                        parametros.put("RegimenFiscal", reg.getClaveRegimenFiscal() + " - " + reg.getDescripcion());
                    }
                }
            }
            parametros.put("Moneda", cfdisId.getMoneda());
            parametros.put("monedaTexto", monedaTexto(cfdisId.getMoneda(), cfdisId.getTipoCambio()));
            if (cfdisId.getMoneda() != null) {
                if (cfdisId.getMoneda().equals("MXN") || cfdisId.getMoneda().equals("XXX")) {
                    parametros.put("tipoCambio", 1);
                } else {
                    parametros.put("tipoCambio", cfdisId.getTipoCambio());
                }
            }
            if (complementoSeleccionado != null && !complementoSeleccionado.isEmpty() && complementoSeleccionado.equals("educativo")) {
                parametros.put("alumno", nombreAlumno + ", " + curp + ", " + nivelEducativo + ", " + autRVOE + conRfcPago(rfcPago) + ".");
            } else if (complementoSeleccionado != null && !complementoSeleccionado.isEmpty() && complementoSeleccionado.equals("arrendamiento")) {
                parametros.put("alumno", "Cuenta predial: " + cuentaPredial + ".");
            }
            parametros.put("RegimenFiscalReceptor", regimenReceptorImpreso());
            parametros.put("CodigoPostalReceptor", "" + codigoPostalReceptorSat());
            System.out.println("ListaConceptossss: " + cfdisLineas);
            // La plantilla imprime «Objeto de impuesto» desde este campo; se limpia al terminar.
            for (RnGcCfdisLineasTbl linea : cfdisLineas) {
                if (linea.getProductoId() != null && linea.getProductoId().getObjetoImpId() != null) {
                    linea.setNoCuentaPredial(linea.getProductoId().getObjetoImpId().getClave()
                            + "-" + linea.getProductoId().getObjetoImpId().getDescripcion());
                }
            }
            parametros.put("conceptos", lineasParaImpreso(cfdisLineas));
            parametros.put("CFDIsRelacionados", listaCfdisRelacionados);
            parametros.put("Subtotal", Double.parseDouble(calcularSubtotal()));
            parametros.put("Total", calcularTotal());
            parametros.put("ImpuestosRetenidos", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(retenidosIEPS()) + Double.parseDouble(retenidosISR()) + Double.parseDouble(retenidosIva()) + Double.parseDouble(retenidosLocales()))));
            parametros.put("ImpuestosTrasladados", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(trasladadoIEPS()) + Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()) + Double.parseDouble(trasladosLocales()))));
            parametros.put("totalDescuento", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(calcularDescuento()))));

            if (cfdisId.getFormaPago() != null) {
                parametros.put("FormaPago", formaPagoConDescripcion(cfdisId.getFormaPago()));
            }

            if (cfdisId.getMetodoPago() != null) {
                if (cfdisId.getMetodoPago().equals("PUE")) {
                    parametros.put("MetodoPago", "PUE - Pago en una sola exhibición");
                }
                if (cfdisId.getMetodoPago().equals("PPD")) {
                    parametros.put("MetodoPago", "PPD - Pago en parcialidades o diferido");
                }
            }
            ponerTextoImpreso(parametros);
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

            byte[] pdf = JasperExportManager.exportReportToPdf(jasperPrint);
            InputStream streamPdf = new ByteArrayInputStream(pdf);

            downLoadFile4 = new DefaultStreamedContent(streamPdf, "document/pdf", "CFDI-VistaPrevia-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + personas.getNombre() + ".pdf");
            //downLoadFile4 = new DefaultStreamedContent(streamPdf, "document/pdf", "Factura_VistaPrevia_" + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(new Date()) + ".pdf");
        } catch (Exception ex) {
            System.out.println("Ocurrio un error al descargar la vista previa");
            JsfUtil.addErrorMessage("Ocurrio un error al descargar la vista previa");
        } finally {
            for (RnGcCfdisLineasTbl linea : cfdisLineas) {
                linea.setNoCuentaPredial(null);
            }
        }
    }

    public void crearPDF(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, byte[] codigoQR, String cadenaOrig, String rfcProvCertif) throws JRException, IOException, ParseException {
        try (ImagenesImpreso imagenes = imagenes(codigoQR)) {
            crearPDF(selloSAT, noCertSAT, fechaTimbrado, Uuid, selloCFDI, imagenes, rfcProvCertif);
        }
    }

    private void crearPDF(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, ImagenesImpreso imagenes, String rfcProvCertif) throws JRException, IOException, ParseException {
        System.out.println("Creacion de PDF");
        //Crear Map para setear los valores de la factura
        Map<String, Object> parametros = new HashMap<String, Object>();
        //Parametros
        parametros.put("Logo", imagenes.getLogo());
        parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
        parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
        parametros.put("RFC_Receptor", personas.getRfc());
        parametros.put("Nombre_Receptor", nombreReceptorSat());
        parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
        parametros.put("Folio_Fiscal", cfdisId.getFolio());
        parametros.put("NoSerie_CSD", cfdisId.getSerie());
        parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
        parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
        // En el traslado el receptor es el mismo emisor y los importes van en cero, igual que en el XML.
        boolean traslado = "T".equals(cfdisId.getTipoComprobante());
        parametros.put("importeLetra", traslado ? "" : cfdisId.getImporteLetra());
        parametros.put("rfcProvCertif", rfcProvCertif);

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
            for (RnGcCatalogosusosTbl us : listaUsos) {
                if (cfdisId.getUsoCfdi().equals(us.getCUsoCFDI())) {
                    parametros.put("Uso_CFDI", us.getCUsoCFDI() + " - " + us.getDescripcion());
                }
            }
        }
        List<RnGcRegimenfiscalTbl> listaRegimen = regimenFacade.findAll();
        if (cfdisId.getClaveRegimenFiscal() != null) {
            for (RnGcRegimenfiscalTbl reg : listaRegimen) {
                if (cfdisId.getClaveRegimenFiscal().equals(String.valueOf(reg.getClaveRegimenFiscal()))) {
                    parametros.put("RegimenFiscal", reg.getClaveRegimenFiscal() + " - " + reg.getDescripcion());
                }
            }
        }
        if (traslado || cfdisId.getMoneda().equals("MXN") || cfdisId.getMoneda().equals("XXX")) {
            parametros.put("tipoCambio", 1);
        } else {
            parametros.put("tipoCambio", cfdisId.getTipoCambio());
        }
        parametros.put("RegimenFiscalReceptor", regimenReceptorImpreso());
        parametros.put("CodigoPostalReceptor", "" + codigoPostalReceptorSat());
        parametros.put("Moneda", cfdisId.getMoneda());
        parametros.put("monedaTexto", monedaTexto(cfdisId.getMoneda(), cfdisId.getTipoCambio()));
        List<RnGcCfdisLineasTbl> lista = traslado ? CartaPortePdf.conceptosTraslado(cfdisId.getXmlTrama()) : cfdisLineas;
        for (int i = 0; i < lista.size() && !traslado; i++) {
            lista.get(i).setNoCuentaPredial(lista.get(i).getProductoId().getObjetoImpId().getClave()
                    + "-" + lista.get(i).getProductoId().getObjetoImpId().getDescripcion());
        }
        parametros.put("conceptos", traslado ? lista : lineasParaImpreso(lista));

        parametros.put("CFDIsRelacionados", listaCfdisRelacionados);
        if ((listaCfdisRelacionados != null && !listaCfdisRelacionados.isEmpty()) && listaCfdisRelacionados.get(0).getUuid() != null) {
            parametros.put("uuidRel", listaCfdisRelacionados.get(0).getUuid());
            List<RnGcTiporelacionTbl> listaRel = tipoRelFacade.findAll();
            for (RnGcTiporelacionTbl relac : listaRel) {
                if (cfdisId.getTipoRelacion() != null && relac.getClaveTipoRelacion() != null) {
                    if (cfdisId.getTipoRelacion().equals(relac.getClaveTipoRelacion())) {
                        parametros.put("motivo", relac.getClaveTipoRelacion() + " - " + relac.getDescripcion());
                    }
                }
            }
        }
        if (complementoSeleccionado != null && !complementoSeleccionado.isEmpty() && complementoSeleccionado.equals("educativo")) {
            parametros.put("alumno", nombreAlumno + ", " + curp + ".");
            parametros.put("nivelRFC", nivelEducativo + conRfcPago(rfcPago) + ".");
            parametros.put("rvoe", autRVOE + ".");
        } else if (complementoSeleccionado != null && !complementoSeleccionado.isEmpty() && complementoSeleccionado.equals("arrendamiento")) {
            parametros.put("arrenda", "Cuenta predial: " + cuentaPredial + ".");
        }
        parametros.put("Subtotal", Double.parseDouble(calcularSubtotal()));
        parametros.put("Total", calcularTotal());
        parametros.put("ImpuestosRetenidos", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(retenidosIEPS()) + Double.parseDouble(retenidosISR()) + Double.parseDouble(retenidosIva()) + Double.parseDouble(retenidosLocales()))));
        parametros.put("ImpuestosTrasladados", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(trasladadoIEPS()) + Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()) + Double.parseDouble(trasladosLocales()))));
        parametros.put("totalDescuento", Double.parseDouble(new DecimalFormat("0.00").format(Double.parseDouble(calcularDescuento()))));
        parametros.put("QR", imagenes.getQr());
        if (traslado) {
            parametros.put("RFC_Receptor", cfdisId.getRfcEmisor());
            parametros.put("Nombre_Receptor", cfdisId.getNombreEmisor());
            parametros.put("RegimenFiscalReceptor", parametros.get("RegimenFiscal"));
            parametros.put("CodigoPostalReceptor", codigoPostalFiscalEmisor());
            parametros.put("Uso_CFDI", "S01 - Sin efectos fiscales");
            parametros.put("Moneda", "XXX");
            parametros.put("Subtotal", 0.0);
            parametros.put("Total", 0.0);
            parametros.put("ImpuestosRetenidos", 0.0);
            parametros.put("ImpuestosTrasladados", 0.0);
            parametros.put("totalDescuento", 0.0);
        }

        if (cfdisId.getFormaPago() != null) {
            parametros.put("FormaPago", formaPagoConDescripcion(cfdisId.getFormaPago()));
        }
        if (cfdisId.getMetodoPago() != null) {
            if (cfdisId.getMetodoPago().equals("PUE")) {
                parametros.put("MetodoPago", "PUE - Pago en una sola exhibición");
            }
            if (cfdisId.getMetodoPago().equals("PPD")) {
                parametros.put("MetodoPago", "PPD - Pago en parcialidades o diferido");
            }
        }
        ponerTextoImpreso(parametros);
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
        //String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, byte[] codigoQR, String cadenaOrig
        parametros.put("sello_CFDI", selloCFDI);
        parametros.put("sello_SAT", selloSAT);
        RespuestaPac.ponerEnReporte(parametros, cfdisId.getXmlTrama());
        parametros.put("noCertificadoSAT", noCertSAT);
        parametros.put("fechaCertificacion", fechaTimbrado);
        parametros.put("Uuid", Uuid);

        File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/previo1.3.jasper"));
        JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());
        JasperPrint hojaCartaPorte = CartaPortePdf.hoja(new String(archivo.getArchivoXml(), StandardCharsets.UTF_8),
                FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/cartaPorte31.jasper"));
        byte[] facturaPDF = hojaCartaPorte == null ? JasperExportManager.exportReportToPdf(jasperPrint)
                : CartaPortePdf.unir(jasperPrint, hojaCartaPorte, CartaPortePdf.condiciones(
                        FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/cartaPorteCondiciones.jasper")));
        archivo.setArchivoPdf(facturaPDF);
        System.out.println("Archivo id " + archivo.getId() + " || archivo cfdi_id: " + archivo.getCfdiId());
        //Imprime PDF
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zout = new ZipOutputStream(bos);

        ZipEntry zip = new ZipEntry("CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".pdf");
        zout.putNextEntry(zip);
        zout.write(facturaPDF);
        zout.closeEntry();

        //ZipEntry zip2 = new ZipEntry("Factura_" + cfdisId.getRfcEmisor() + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".xml");
        ZipEntry zip2 = new ZipEntry("CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".xml");
        byte[] xml = archivo.getArchivoXml();
        zout.putNextEntry(zip2);
        zout.write(xml);
        zout.closeEntry();

        zout.finish();
        zout.flush();
        zout.close();

        ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
        InputStream streamPdf = bis;
        downLoadFile3 = new DefaultStreamedContent(streamPdf, "application/zip", "CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".zip");
        System.out.println("PDF guardado");
        for (int i = 0; i < cfdisLineas.size(); i++) {
            cfdisLineas.get(i).setNoCuentaPredial(null);
        }
    }

    /**
     * En el traslado el receptor es el emisor y su DomicilioFiscalReceptor es el código postal de su domicilio
     * fiscal (instructivo de Carta Porte 3.1 para autotransporte, CFDI de traslado, 1.1), aunque se expida desde
     * una sucursal.
     */
    private String codigoPostalFiscalEmisor() {
        return mx.com.rocketnegocios.util.CodigoPostal.formatear(
                usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()).getCodigoPostal());
    }

    public void crearPDFPago(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, byte[] codigoQR, String cadenaOrig, String rfcProvCertif) throws IOException, JRException, ParseException {
        try (ImagenesImpreso imagenes = imagenes(codigoQR)) {
            crearPDFPago(selloSAT, noCertSAT, fechaTimbrado, Uuid, selloCFDI, imagenes, rfcProvCertif);
        }
    }

    private void crearPDFPago(String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, ImagenesImpreso imagenes, String rfcProvCertif) throws IOException, JRException, ParseException {
        System.out.println("ENTRO A VISUALIZAR LA FACURA PREVIA");
        System.out.println("RFCEmisor: " + cfdisId.getRfcEmisor());
        System.out.println("UsoCFDI: " + cfdisId.getUsoCfdi());
        System.out.println("RegimenFiscal: " + cfdisId.getClaveRegimenFiscal());
        //Crea el Map para setear los valores de la factura
        Map<String, Object> parametros = new HashMap<String, Object>();
        parametros.put("RFC_Emisor", cfdisId.getRfcEmisor());
        parametros.put("Nombre_Emisor", cfdisId.getNombreEmisor());
        parametros.put("RFC_Receptor", personas.getRfc());
        parametros.put("Nombre_Receptor", nombreReceptorSat());
        parametros.put("Uso_CFDI", cfdisId.getUsoCfdi());
        parametros.put("Folio_Fiscal", cfdisId.getFolio());
        parametros.put("NoSerie_CSD", cfdisId.getSerie());
        parametros.put("CodigoPostal", cfdisId.getLugarExpedicion());
        parametros.put("FechaHora_Emision", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
        parametros.put("EfectoComprobante", "P - Pago");
        parametros.put("QR", imagenes.getQr());
        List<RnGcCatalogosusosTbl> listaUsos = usosFacade.findAll();
        if (cfdisId.getUsoCfdi() != null) {
            for (RnGcCatalogosusosTbl us : listaUsos) {
                if (cfdisId.getUsoCfdi().equals(us.getCUsoCFDI())) {
                    parametros.put("Uso_CFDI", us.getCUsoCFDI() + " - " + us.getDescripcion());
                }
            }
        }
        if ("CP01".equals(cfdisId.getUsoCfdi())) {
            parametros.put("Uso_CFDI", "CP01 - Pagos"); // el catálogo de usos no la tiene
        }
        List<RnGcRegimenfiscalTbl> listaRegimen = regimenFacade.findAll();
        if (cfdisId.getClaveRegimenFiscal() != null) {
            for (RnGcRegimenfiscalTbl reg : listaRegimen) {
                if (cfdisId.getClaveRegimenFiscal().equals(String.valueOf(reg.getClaveRegimenFiscal()))) {
                    parametros.put("RegimenFiscal", reg.getClaveRegimenFiscal() + " - " + reg.getDescripcion());
                }
            }
        }
        parametros.put("RegimenFiscalReceptor", regimenReceptorImpreso());
        parametros.put("CodigoPostalReceptor", "" + codigoPostalReceptorSat());
        System.out.println("ListaCfdis: " + listaCfdis);
        parametros.put("fechaPago", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaPago()));
        parametros.put("moneda", cfdisId.getMonedaP());
        parametros.put("monto", cfdisId.getMontoPago());
        List<RnGcCfdisLineasTbl> lista = new ArrayList<>();
        String objetoImp = "";
        List<RnGcCfdisTbl> lista1 = listaCfdis;
        for (int i = 0; i < listaCfdis.size(); i++) {
            lista = lineasCfdisFacade.obtenerCfdisLineas(listaCfdis.get(i));
            for (int j = 0; j < lista.size(); j++) {
                if (!lista.get(j).getProductoId().getObjetoImpId().getClave().equals("01")) {
                    objetoImp = lista.get(j).getProductoId().getObjetoImpId().getClave();
                }
            }
        }
        if (!objetoImp.isEmpty()) {
            ponerImpuestosPagoEnPdf(parametros);
            for (int i = 0; i < lista1.size(); i++) {
                lista1.get(i).setProveedorTimbres(objetoImp);
            }
        }
        parametros.put("Logo", imagenes.getLogo());
        parametros.put("listaCfdis", lista1);
        parametros.put("FormaPago", formaPagoConDescripcion(cfdisId.getFormaPagoP()));
        parametros.put("detalleComplemento", PagoPdf.detalle(cfdisId.getXmlTrama()));
        parametros.put("RFCEmisorCuentaOrdenante", cfdisId.getRfcEmisorCuentaOrigen());
        parametros.put("NombreBancoCuentaOrdenante", cfdisId.getNombreBanco());
        parametros.put("NumeroCuentaOrdenante", cfdisId.getCuentaOrdenante());
        parametros.put("RFCEmisorCuentaBeneficiario", cfdisId.getRfcEmisorCuentaBeneficiaria());
        parametros.put("NumeroCuentaBeneficiario", cfdisId.getCuentaBeneficiaria());

        if (cfdisId.getMonedaP().equals("MXN") || cfdisId.getMonedaP().equals("XXX")) {
            parametros.put("tipoCambio", "1.0");
        } else {
            parametros.put("tipoCambio", cfdisId.getTipoCambioP());
        }
        ponerTextoImpreso(parametros);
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

        //String selloSAT, String noCertSAT, String fechaTimbrado, String Uuid, String selloCFDI, byte[] codigoQR, String cadenaOrig
        parametros.put("sello_CFDI", selloCFDI);
        parametros.put("sello_SAT", selloSAT);
        RespuestaPac.ponerEnReporte(parametros, cfdisId.getXmlTrama());
        parametros.put("noCertificadoSAT", noCertSAT);
        parametros.put("fechaCertificacion", fechaTimbrado);
        parametros.put("Uuid", Uuid);
        parametros.put("rfcProvCertif", rfcProvCertif);

        File jasper = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Reports/complementoPago.jasper"));
        JasperPrint jasperPrint = JasperFillManager.fillReport(jasper.getPath(), parametros, new JREmptyDataSource());
        byte[] facturaPDF = JasperExportManager.exportReportToPdf(jasperPrint);
        archivo.setArchivoPdf(facturaPDF);//*/

        //Imprime PDF
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zout = new ZipOutputStream(bos);

        //ZipEntry zip = new ZipEntry("ComplementoPago_" + cfdisId.getRfcEmisor() + "_" + new SimpleDateFormat("dd-MM-yyyy'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()) + ".pdf");
        ZipEntry zip = new ZipEntry("CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".pdf");
        zout.putNextEntry(zip);
        zout.write(facturaPDF);
        zout.closeEntry();

        ZipEntry zip2 = new ZipEntry("CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".xml");
        byte[] xml = archivo.getArchivoXml();
        zout.putNextEntry(zip2);
        zout.write(xml);
        zout.closeEntry();

        zout.finish();
        zout.flush();
        zout.close();

        ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
        InputStream streamPdf = bis;
        downLoadFile2 = new DefaultStreamedContent(streamPdf, "application/zip", "CFDI-" + cfdisId.getSerie() + "-" + cfdisId.getFolio() + "-" + cfdisId.getNombreReceptor() + ".zip");
        System.out.println("PDF guardado");
    }

    /** Clave y descripción de la forma de pago, como se ven en la factura; solo la clave si no está en el catálogo. */
    private String formaPagoConDescripcion(String clave) {
        RnGcFormaspagosTbl forma = clave == null ? null : formaPagoFacade.obtenerFormaPagoXClave(clave);
        return forma == null ? clave : clave + " - " + forma.getDescripcion();
    }

    /** Descripción del objeto de impuesto del concepto que se edita. */
    public String getObjetoLinea() {
        return selectedLinea == null || selectedLinea.getProductoId() == null
                || selectedLinea.getProductoId().getObjetoImpId() == null ? null
                : selectedLinea.getProductoId().getObjetoImpId().getDescripcion();
    }

    /** Asigna al producto otro objeto de impuesto, como «Agregar Concepto»; el catálogo no se modifica. */
    public void setObjetoLinea(String descripcion) {
        if (descripcion == null || descripcion.equals(getObjetoLinea()) || selectedLinea == null
                || selectedLinea.getProductoId() == null) {
            return;
        }
        for (RnGcObjetoimpuestoTbl objeto : objetoImpFacade.findAll()) {
            if (descripcion.equals(objeto.getDescripcion())) {
                cambiarObjeto(getCfdisLineas(), selectedLinea, objeto);
                producServicioFacade.edit(selectedLinea.getProductoId());
                recalcularImpuesto(selectedLinea);
                return;
            }
        }
    }

    /** Todos los conceptos del mismo producto llevan el mismo objeto de impuesto. */
    static void cambiarObjeto(List<RnGcCfdisLineasTbl> conceptos, RnGcCfdisLineasTbl editado, RnGcObjetoimpuestoTbl objeto) {
        RnGcProductserviciosTbl producto = editado.getProductoId();
        producto.setObjetoImpId(objeto);
        for (RnGcCfdisLineasTbl concepto : conceptos) {
            if (producto.equals(concepto.getProductoId())) {
                concepto.getProductoId().setObjetoImpId(objeto);
            }
        }
    }

    /** Un concepto que pasa a declarar impuestos pudo quedar con el importe en 0. */
    static void recalcularImpuesto(RnGcCfdisLineasTbl linea) {
        Double tasa = linea.getTipoTasa();
        if (tasa == null || !objetoDeclaraImpuestos(linea.getProductoId().getObjetoImpId().getClave())) {
            return;
        }
        double base = linea.getCantidad() * linea.getValorUnit() - (linea.getDescuento() == null ? 0 : linea.getDescuento());
        linea.setBase(base);
        linea.setImporteimpuesto(BigDecimal.valueOf(base * (tasa > 1 ? tasa / 100 : tasa))
                .setScale(2, java.math.RoundingMode.HALF_UP).doubleValue());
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
                    // Sin CFDI el concepto solo tiene un Id temporal: se guarda con la factura. Editarlo antes insertaba una línea suelta.
                    if (selectedLinea.getCfdisId() != null) {
                        getLineasCfdisFacade().edit(selectedLinea);
                    }
                    for (RnGcImpuestosCfdisTbl local : getListaImpuestosCfdis()) {
                        if (selectedLinea.equals(local.getCfdisLineasId())) {
                            local.ajustarA(selectedLinea);
                        }
                    }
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

    /** Sin impuestos locales no va su complemento: con la lista vacía salía en ceros. */
    /** {@code xsi:schemaLocation} del CFDI: solo los esquemas de los complementos que lleva. */
    static String esquemasDelCfdi(boolean impuestosLocales, boolean cartaPorte, boolean educativo) {
        StringBuilder esquemas = new StringBuilder("http://www.sat.gob.mx/cfd/4 http://www.sat.gob.mx/sitio_internet/cfd/4/cfdv40.xsd");
        if (impuestosLocales) {
            esquemas.append(" http://www.sat.gob.mx/implocal http://www.sat.gob.mx/sitio_internet/cfd/implocal/implocal.xsd");
        }
        if (cartaPorte) {
            esquemas.append(" http://www.sat.gob.mx/CartaPorte31 http://www.sat.gob.mx/sitio_internet/cfd/CartaPorte/CartaPorte31.xsd");
        } else if (educativo) {
            esquemas.append(" http://www.sat.gob.mx/iedu http://www.sat.gob.mx/sitio_internet/cfd/iedu/iedu.xsd");
        }
        return esquemas.toString();
    }

    /** {@code rfcPago} es opcional en el complemento de escuela: sin dato, el atributo no se escribe. */
    static void ponerRfcPago(Element instEducativas, String rfcPago) {
        if (rfcPago != null && !rfcPago.trim().isEmpty()) {
            instEducativas.setAttribute("rfcPago", rfcPago.trim());
        }
    }

    /** RFC de pago para el impreso, con su coma; vacío si no se capturó. */
    static String conRfcPago(String rfcPago) {
        return rfcPago == null || rfcPago.trim().isEmpty() ? "" : ", " + rfcPago.trim();
    }

    boolean llevaImpuestosLocales() {
        return listaImpuestosCfdis != null && !listaImpuestosCfdis.isEmpty();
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

    public List<RnGcFolioserieTbl> obtenerFolioPorUsuarioSerieYCertificado(String serie, RnGcCertificadosTbl certificadoId) {
        System.out.println("Serie: " + serie);
        if (!serie.isEmpty()) {
            usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            itemsFolio = folioSerieFacade.folioPorUsuarioSerieYCertificado(usuario, serie, certificadoId);
        } else {
            itemsFolio = null;
        }
        return itemsFolio;
    }

    public List<RnGcFolioserieTbl> obtenerFolioPorUsuarioSerieCert(String serie, RnGcCertificadosTbl certificado) {
        System.out.println("Serie: " + serie);
        if (!serie.isEmpty()) {
            usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            itemsFolio = folioSerieFacade.folioPorUsuarioSerieCert(usuario, serie, certificado);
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

    public synchronized void buscarCliente() {
        if (personas2 != null) {
            personas = personas2; //RFC
        } else {
            if (personas3 != null) { //Nombre
                personas = personas3;
            }
        }
        if (!personas.getNombre().equals("-") && !personas.getRfc().equals("-")) {
            /*if (usuarioFirmado.esAdministrador()) {
                JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha aactualizado");
                System.out.println("El cliente " + personas.getRfc() + " se ha aactualizado");
            } else {*/
            if (!obtenerClientes(personas.getRfc().toUpperCase())) {
                //personas.setRfc(personas.getRfc().toUpperCase());
                //personas.setNombre(iniMayusculas(personas.getNombre()));
                personas.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
                personas.setTipoPersona("Cliente");
                personas.setFechaCreacion(new Date());
                personas.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
                personas.setUltimaFechaActualizacion(new Date());
                personas.setTipoPersonaId(tiposPersonasFacade.obtenerTipoPersona("Cliente"));
                personas.setUsuarioId(usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()));
                //personas.setNoInt(personas.getNoInt());
                //personas.setDomicilio(personas.getDomicilio());
                personas = personasFacade.refreshFromDB(personas);
                System.out.println("El cliente " + personas.getRfc() + " se ha guardado");
                JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha guardado");
            } else {
                System.out.println("El cliente " + personas.getRfc() + " se ha actualizado");
                System.out.println("Direccion" + personas.getDomicilio());
                JsfUtil.addSuccessMessage("El cliente " + personas.getRfc() + " se ha actualizado");
                personasFacade.edit(personas);
            }
            //}
        } else {
            System.out.println("No se ha ingresado datos del receptor");
            JsfUtil.addSuccessMessage("No se ha ingresado datos del receptor");
        }
        cfdisId.setRfcEmisor(listaUsuarios.get(0).getRfc());
        cfdisId.setNombreEmisor(listaUsuarios.get(0).getNombreCompleto());
        cfdisId.setPersonaId(personas);
        System.out.println("El emisor es: " + listaUsuarios.get(0).getRfc());
        JsfUtil.addSuccessMessage("El emisor es: " + listaUsuarios.get(0).getRfc());
        personas2 = null;
        personas3 = null;
        avisarListaNegraReceptor();
    }

    //// METODO AGREGADO POR EMMANUEL CM
    public void buscaCliente() {
        System.out.println("Entro a buscar Clientes nuevo metodo");
        if (personas2 != null) {
            personas = personas2; //RFC
        } else {
            if (personas3 != null) { //Nombre
                personas = personas3;
            }
        }
        if (!personas.getNombre().equals("-") && !personas.getRfc().equals("-")) {
            if (!obtenerClientes(personas.getRfc().toUpperCase())) {
                System.out.println("Cliente encontrado");
                JsfUtil.addSuccessMessage("Cliente encontrado");
            } else {
                System.out.println("PERSONA ENCONTRADA" + personas.getNombre());
                // JsfUtil.addSuccessMessage("El cliente encontrado");
                personasFacade.edit(personas);

                cfdisId.setRfcEmisor(listaUsuarios.get(0).getRfc());
                cfdisId.setNombreEmisor(listaUsuarios.get(0).getNombreCompleto());
                cfdisId.setPersonaId(personas);
                // System.out.println("El emisor es: " + listaUsuarios.get(0).getRfc());
                //// JsfUtil.addSuccessMessage("El emisor es: " + listaUsuarios.get(0).getRfc());
            }
            //}
        } else {
            //System.out.println("No se ha ingresado datos del receptor");
            JsfUtil.addErrorMessage("No se ha ingresado datos del receptor");
        }

        personas2 = null;
        personas3 = null;
        avisarListaNegraReceptor();
    }

    //// FINAL DEL METODO AGREGADO POR EMMANUEL CM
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

    public void guardarProdNuevo() {
        RnGcProductserviciosTbl prodSer = new RnGcProductserviciosTbl();
        prodSer.setClaveProductServ(producServicio.getClaveProductServ());
        prodSer.setClaveUnidad(producServicio.getClaveUnidad());
        prodSer.setDescripcion(producServicio.getDescripcion());
        prodSer.setFechaInicioVigencia(producServicio.getFechaInicioVigencia());
        prodSer.setImpuesto(producServicio.getImpuesto());
        prodSer.setNoIdentificacion(producServicio.getNoIdentificacion());
        List<RnGcObjetoimpuestoTbl> lista = objetoImpFacade.findAll();
        for (RnGcObjetoimpuestoTbl lis : lista) {
            if (prodServicio.equals(lis.getDescripcion())) {
                producServicio.setObjetoImpId(lis);
            }
        }
        prodSer.setObjetoImpId(producServicio.getObjetoImpId());
        prodSer.setPeligroso(producServicio.getPeligroso());
        prodSer.setEsFlete(producServicio.isEsFlete());
        prodSer.setPeso(producServicio.getPeso());
        prodSer.setTipofactor(producServicio.getTipofactor());
        prodSer.setTipoImpuesto(producServicio.getTipoImpuesto());
        prodSer.setTipoProdServ(producServicio.getTipoProdServ());
        prodSer.setTipoTasa(producServicio.getTipoTasa());
        prodSer.setUnidad(producServicio.getUnidad());
        prodSer.setValorunitario(lineas.getValorUnit());
        prodSer.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
        prodSer.setFechaCreacion(new Date());
        prodSer.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        prodSer.setUltimaFechaActualizacion(new Date());
        prodSer = producServicioFacade.refreshFromDB(prodSer);
    }

    public void guardarProdEditado() {
        producServicio.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
        producServicio.setUltimaFechaActualizacion(new Date());
        producServicio.setValorunitario(lineas.getValorUnit());
        List<RnGcObjetoimpuestoTbl> lista = objetoImpFacade.findAll();
        for (RnGcObjetoimpuestoTbl lis : lista) {
            if (prodServicio.equals(lis.getDescripcion())) {
                producServicio.setObjetoImpId(lis);
            }
        }

        producServicioFacade.edit(producServicio);
    }

    public void setearLineas() {
        // Si antes se eligió un flete en este concepto, su retención sugerida no debe quedarse.
        mx.com.rocketnegocios.util.RetencionFlete.quitarSugeridas(lineas);
        lineas.setClaveProdServ(producServicio.getClaveProductServ());
        lineas.setNoIdentificacion(producServicio.getNoIdentificacion());
        lineas.setClaveUnidad(producServicio.getClaveUnidad());
        lineas.setUnidad(producServicio.getUnidad());
        lineas.setDescripcion(producServicio.getDescripcion());
        lineas.setTipoImpuesto(producServicio.getTipoImpuesto());
        lineas.setImpuesto(producServicio.getImpuesto());
        lineas.setTipoFactor(producServicio.getTipofactor());
        lineas.setTipoTasa(producServicio.getTipoTasa());
        lineas.setPesoUnitario(producServicio.getPeso());
        lineas.setProductoId(producServicio);
        lineas.setPeligroso(producServicio.getPeligroso());
        System.out.println("lineas.setProductoId: " + lineas.getProductoId() + " Peso: " + lineas.getPesoUnitario() + " Peligroso: " + lineas.getPeligroso());
        System.out.println(lineas.getClaveProdServ() + " | " + lineas.getNoIdentificacion() + " | " + lineas.getClaveUnidad()
                + " | " + lineas.getUnidad() + " | " + lineas.getDescripcion() + " | " + lineas.getValorUnit()
                + " | " + lineas.getTipoImpuesto() + " | " + lineas.getImpuesto() + " | " + lineas.getTipoFactor()
                + " | " + lineas.getTipoTasa());
        if (producServicio.getTipoImpuesto2() != null) {
            lineas.setTipoImpuesto2(producServicio.getTipoImpuesto2());
            lineas.setImpuesto2(producServicio.getImpuesto2());
            lineas.setTipoFactor2(producServicio.getTipoFactor2());
            lineas.setTipoTasa2(producServicio.getTipoTasa2());
            System.out.println(lineas.getTipoImpuesto2() + " | " + lineas.getImpuesto2()
                    + " | " + lineas.getTipoFactor2() + " | " + lineas.getTipoTasa2());
        }
        if (producServicio.getTipoImpuesto3() != null) {
            lineas.setTipoImpuesto3(producServicio.getTipoImpuesto3());
            lineas.setImpuesto3(producServicio.getImpuesto3());
            lineas.setTipoFactor3(producServicio.getTipoFactor3());
            lineas.setTipoTasa3(producServicio.getTipoTasa3());
            System.out.println(lineas.getTipoImpuesto3() + " | " + lineas.getImpuesto3()
                    + " | " + lineas.getTipoFactor3() + " | " + lineas.getTipoTasa3());
        }
        if (producServicio.getTipoImpuesto4() != null) {
            lineas.setTipoImpuesto4(producServicio.getTipoImpuesto4());
            lineas.setImpuesto4(producServicio.getImpuesto4());
            lineas.setTipoFactor4(producServicio.getTipoFactor4());
            lineas.setTipoTasa4(producServicio.getTipoTasa4());
            System.out.println(lineas.getTipoImpuesto4() + " | " + lineas.getImpuesto4()
                    + " | " + lineas.getTipoFactor4() + " | " + lineas.getTipoTasa4());
        }
        sugerirRetencionFlete();
    }

    /**
     * Flete facturado a una persona moral: sugiere la retención del 4% de IVA (y 1.25% de ISR si el
     * emisor es RESICO persona física) en los impuestos adicionales libres. Solo es sugerencia: el
     * usuario la puede quitar o poner en 0.
     */
    private void sugerirRetencionFlete() {
        if (producServicio == null || !producServicio.isEsFlete()) {
            return;
        }
        List<mx.com.rocketnegocios.util.RetencionFlete.Sugerencia> sugerencias = mx.com.rocketnegocios.util.RetencionFlete.sugerir(true,
                personas != null ? personas.getTipoPersonaSat() : null,
                personas != null ? personas.getRfc() : null,
                cfdisId != null ? cfdisId.getClaveRegimenFiscal() : null,
                cfdisId != null ? cfdisId.getRfcEmisor() : null,
                objetoImpDeLinea(lineas));
        if (sugerencias.isEmpty()) {
            return;
        }
        int sinLugar = mx.com.rocketnegocios.util.RetencionFlete.aplicar(lineas, sugerencias);
        if (sinLugar > 0) {
            JsfUtil.addWarningMessage("Flete: no hay impuestos adicionales libres para la retención sugerida; agrégala a mano si aplica.");
        } else {
            JsfUtil.addSuccessMessage("Flete: se sugirió la retención en «Impuestos Adicionales». La puedes quitar o poner en 0.");
        }
    }

    public void buscarProdServ() {
        if (producServicio2 != null) {
            if (producServicio2.getObjetoImpId() != null) {
                prodServicio = producServicio2.getObjetoImpId().getDescripcion();
            }
            producServicio = producServicio2;
            lineas.setValorUnit(producServicio.getValorunitario());
            setearLineas();
        }

    }

    /**
     * R6: el PAC ya timbró, pero falló algo del guardado posterior (carta porte, complementos,
     * pagos, folio, líneas). Vuelve a guardar el CFDI con su UUID y el archivo con su XML, sin
     * tocar el folio, y avisa que no se vuelva a timbrar. Si tampoco se puede guardar, el XML
     * timbrado queda en el log para recuperarlo.
     */
    private void guardarTimbradoTrasError(String uuid) {
        try {
            cfdisId = cfdisFacade.refreshFromDB(cfdisId);
            archivo.setCfdiId(cfdisId);
            archivo = archivosFacade.refreshFromDB(archivo);
            JsfUtil.addErrorMessage("La factura se timbró con UUID " + uuid
                    + ", pero faltó guardar parte de sus datos. No la vuelva a timbrar; avise a soporte.");
        } catch (Exception eGuardar) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE,
                    "CFDI timbrado con UUID " + uuid + " sin guardar. XML timbrado: " + cfdisId.getXmlTrama(), eGuardar);
            JsfUtil.addErrorMessage("La factura se timbró con UUID " + uuid
                    + ", pero no se pudo guardar. No la vuelva a timbrar; avise a soporte.");
        }
    }

    static final String SIN_ENVIAR = "No se pudo enviar al PAC; no se timbró.";
    static final String SIN_RESPUESTA_GUARDADO = "No se recibió la respuesta del PAC. El CFDI quedó guardado como «"
            + TimbradoUtil.SIN_RESPUESTA + "»: selecciónelo en «Emitidos y guardados sin timbrar» y use «Reenviar al PAC». "
            + "No lo capture de nuevo.";

    /** R5: faltó guardar algo de un CFDI sin respuesta; se vuelve a guardar lo que hace falta para reenviarlo. */
    private void guardarSinRespuestaTrasError() {
        try {
            cfdisId = cfdisFacade.refreshFromDB(cfdisId);
            JsfUtil.addErrorMessage(SIN_RESPUESTA_GUARDADO + " Faltó guardar parte de sus datos; avise a soporte.");
        } catch (Exception eGuardar) {
            Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE,
                    "No se pudo guardar el CFDI sin respuesta del PAC; el XML enviado está en este log", eGuardar);
            JsfUtil.addErrorMessage("No se recibió la respuesta del PAC y no se pudo guardar el CFDI. "
                    + "Avise a soporte antes de volver a capturarlo.");
        }
    }

    /**
     * R4: manda el PDF y el XML timbrados al receptor con el servicio único de correo
     * ({@code mail/RNGC}), que respeta {@code rn.gc.correo.redirigir}. Ya no usa la cuenta ni
     * la contraseña del usuario ni archivos fijos de la carpeta web.
     */
    public void enviarCorreo(RnGcArchivosTbl archivoId) {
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
                JsfUtil.addSuccessMessage("Archivos enviados al correo " + personas.getEmail());
            } catch (MessagingException | RuntimeException ex) {
                Logger.getLogger(FacturarController.class.getName()).log(Level.WARNING, "No se pudo enviar el correo de la factura", ex);
                JsfUtil.addWarningMessage("Error al enviar correo");
            }
        } else {
            JsfUtil.addWarningMessage("El correo " + personas.getEmail() + " no es válido");
        }
    }

    public List<RnGcTimbresTbl> obtenerTimbres() {
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        List<RnGcTimbresTbl> lista = timbresFacade.listaTimbresUsuario(usuario);
        listaTimbres = new ArrayList<>();
        for (RnGcTimbresTbl tim : lista) {
            if (tim.getTimbresRestantes() != 0) {
                listaTimbres.add(tim);
            }
        }
        System.out.println("listaTimbres: " + listaTimbres);
        return listaTimbres;
    }

    /**
     * CTR-03: total real de timbres disponibles del usuario en sesion (suma
     * de todos los lotes Activo/con saldo/vigentes por fecha), en vez de
     * exponer el detalle por lote. Alimenta el footer (templateRN.xhtml) y
     * el umbral de alerta.
     */
    public long obtenerTotalTimbresVigentes() {
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return timbresFacade.obtenerTotalTimbresVigentesXUsuario(usuario);
    }

    /**
     * CTR-03: certificados del usuario en sesion a menos de 10 dias de
     * vencer (aun Activos, no confundir con los ya Inactivo por
     * RnGcCertificadosTblFacade.actualizarSiVencido()).
     */
    public List<RnGcCertificadosTbl> obtenerCertificadosPorVencer() {
        usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
        return certificadosTbl.obtenerCertificadosPorVencer(usuario, UMBRAL_ALERTA_TIMBRES_CERT);
    }

    /**
     * CTR-03: umbral unico de alerta (rojo del footer + banner de login),
     * v2.27 — un solo valor para timbres y dias de aviso
     * de certificados.
     */
    public boolean isMostrarAlertaTimbresCert() {
        return obtenerTotalTimbresVigentes() <= UMBRAL_ALERTA_TIMBRES_CERT
                || !obtenerCertificadosPorVencer().isEmpty();
    }

    public List<String> obtenerMensajesAlertaTimbresCert() {
        List<String> mensajes = new ArrayList<>();
        long totalTimbres = obtenerTotalTimbresVigentes();
        if (totalTimbres <= UMBRAL_ALERTA_TIMBRES_CERT) {
            // Los timbres los asigna el administrador (no hay pasarela de compra
            // propia todavia, ver CTR-02): el contacto correcto es el admin.
            mensajes.add("Te quedan " + totalTimbres + " timbres. "
                    + "Contacta al administrador para comprar mas timbres.");
        }
        SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");
        for (RnGcCertificadosTbl certificado : obtenerCertificadosPorVencer()) {
            boolean esFiel = "FIEL".equals(certificado.getTipo());
            mensajes.add("Tu " + (esFiel ? "e.firma (FIEL)" : "sello digital (CSD)")
                    + " está por vencer el " + formatoFecha.format(certificado.getFechaVencimiento()) + ". "
                    + (esFiel ? "Renuévala" : "Renuévalo") + " directamente en el portal del SAT antes de esa fecha.");
        }
        return mensajes;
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
        soltarFacturasDelPago();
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
            soltarFacturasDelPago();
            cfdiRelacionado = new RnGcCfdisTbl();
        } else {
            JsfUtil.addErrorMessage("No se pudo agregar el CFDI");
        }
    }

    /**
     * Facturas PPD que el pago puede cubrir. Si el pago sustituye a otro, se calculan como si el anterior no
     * existiera: así su saldo y su parcialidad son los de antes de ese pago, y se ofrecen aunque las liquidara.
     */
    public List<RnGcCfdisTbl> facturasPorPagar() {
        List<RnGcCfdisTbl> facturas = new ArrayList<>();
        if (personas == null || personas.getRfc() == null) {
            return facturas;
        }
        List<RnGcCfdisTbl> conSaldo = RnGcCfdisTblController.emitidosPor(cfdisFacade.obtenerPPDCliente(personas.getRfc()),
                java.util.Collections.singletonList(obtenerRFCUsuario()));
        if (conSaldo != null) {
            for (RnGcCfdisTbl factura : conSaldo) {
                // varios clientes extranjeros comparten el RFC genérico: solo las del cliente elegido
                if (!RfcGenerico.es(personas.getRfc()) || personas.equals(factura.getPersonaId())) {
                    facturas.add(factura);
                }
            }
        }
        for (RnGcCfdisTbl sustituido : getListaCfdisRelacionados()) {
            List<RnGcPagosRelacionadosTbl> pagos = pagorelacionadoFacade.obtenerPagosRelacionado(sustituido);
            if (pagos == null) {
                continue;
            }
            for (RnGcPagosRelacionadosTbl pago : pagos) {
                RnGcCfdisTbl factura = buscarPorUuid(facturas, pago.getIdDocumento());
                if (factura == null) {
                    factura = cfdisFacade.obtenerPorUuid(pago.getIdDocumento());
                    if (factura == null) {
                        continue; // la factura pagada no está en el sistema
                    }
                    facturas.add(factura);
                }
                quitarPago(factura, pago);
            }
        }
        return facturas;
    }

    private static RnGcCfdisTbl buscarPorUuid(List<RnGcCfdisTbl> facturas, String uuid) {
        for (RnGcCfdisTbl factura : facturas) {
            if (factura.getUuid() != null && factura.getUuid().equalsIgnoreCase(uuid)) {
                return factura;
            }
        }
        return null;
    }

    /** Deja la factura con el saldo que tenía sin ese pago; no la guarda. */
    static void quitarPago(RnGcCfdisTbl factura, RnGcPagosRelacionadosTbl pago) {
        double pagado = pago.getImporteSaldoAnterior() - pago.getImporteInsoluto();
        double abonado = factura.getSaldoPagado() == null ? 0 : factura.getSaldoPagado();
        factura.setSaldoPagado(redondear(abonado - pagado));
        factura.setSaldoInsoluto(redondear(factura.getSaldoInsoluto() + pagado));
        if (pago.getNumeroParcialidad() != null && pago.getNumeroParcialidad().equals(factura.getNumeroParcialidad())) {
            factura.setNumeroParcialidad(pago.getNumeroParcialidad() - 1); // al agregarla al pago se le suma 1
        }
    }

    private static double redondear(double importe) {
        return java.math.BigDecimal.valueOf(importe).setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    /** Al cambiar el pago que se sustituye cambian los saldos: las facturas se vuelven a elegir. */
    private void soltarFacturasDelPago() {
        if ("P".equals(cfdisId.getTipoComprobante()) && listaCfdis != null && !listaCfdis.isEmpty()) {
            listaCfdis = new ArrayList<>();
            JsfUtil.addErrorMessage("Cambió el pago que se sustituye: vuelva a agregar las facturas y sus importes");
        }
    }

    //METODO CREADO POR EMMANUEL CONTIENE VALIDACIONES NUEVAS
    public void agregarComplementoPago() {
        System.out.println("listaPPDsSeleccionado: " + listaPPDsSeleccionado);

        for (RnGcCfdisTbl complemento : listaPPDsSeleccionado) {
            // Verificar si la factura ya está en la listaCfdis
            if (!listaCfdis.contains(complemento)) {
                // La factura no está en la lista, agregarla
                int anteriores = complemento.getNumeroParcialidad() == null ? 0 : complemento.getNumeroParcialidad();
                complemento.setNumeroParcialidad(anteriores + 1);
                listaCfdis.add(complemento);
            } else {
                // La factura ya está en la lista, puedes mostrar un mensaje o simplemente no hacer nada
                System.out.println("La factura con UUID " + complemento.getUuid() + " ya está en la listaCfdis.");
                JsfUtil.addErrorMessage("Alerta", "La factura con UUID " + complemento.getUuid() + " ya está en la lista.");
            }
        }

        listaPPDsSeleccionado = new ArrayList<>();
        System.out.println("listaCfdis: " + listaCfdis);
    }

    //nuevo metodo
    public boolean isFacturaEnLista(RnGcCfdisTbl factura) {
        if (factura == null) {
            return false;
        }
        List<RnGcCfdisTbl> listaCfdis = getListaCfdis();
        System.out.println("Lista de facturas en isFacturaEnLista: " + listaCfdis);
        return listaCfdis.contains(factura);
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
            saldoInsoluto = cfdiRelacionado.getSaldoInsoluto() - cfdiRelacionado.getSaldoPagar() + cfdiRelacionado.getCantidadPagada();
        } else {
            saldoInsoluto = cfdiRelacionado.getSaldoInsoluto() + cfdiRelacionado.getCantidadPagada();
        }
        System.out.println("saldoInsoluto: " + saldoInsoluto);
        return saldoInsoluto;
    }

    /** Impuestos del documento relacionado, proporcionales a lo pagado (solo conceptos con objeto de impuesto 02). */
    private static List<ImpuestosPago20.Impuesto> impuestosDelDocumento(RnGcCfdisTbl documento, List<RnGcCfdisLineasTbl> lineas) {
        List<ImpuestosPago20.Linea> lineasImpuesto = new ArrayList<>();
        for (RnGcCfdisLineasTbl l : lineas) {
            if (!"02".equals(l.getProductoId().getObjetoImpId().getClave())) {
                continue;
            }
            lineasImpuesto.add(new ImpuestosPago20.Linea(l.getTipoImpuesto(), l.getImpuesto(), l.getTipoFactor(), l.getTipoTasa(), l.getBase()));
            lineasImpuesto.add(new ImpuestosPago20.Linea(l.getTipoImpuesto2(), l.getImpuesto2(), l.getTipoFactor2(), l.getTipoTasa2(), l.getBase()));
            lineasImpuesto.add(new ImpuestosPago20.Linea(l.getTipoImpuesto3(), l.getImpuesto3(), l.getTipoFactor3(), l.getTipoTasa3(), l.getBase()));
            lineasImpuesto.add(new ImpuestosPago20.Linea(l.getTipoImpuesto4(), l.getImpuesto4(), l.getTipoFactor4(), l.getTipoTasa4(), l.getBase()));
        }
        double totalDocumento = documento.getImporte() == null ? 0 : documento.getImporte();
        return ImpuestosPago20.delDocumento(lineasImpuesto, totalDocumento, documento.getCantidadPagada());
    }

    /**
     * Pone en el reporte del pago la tabla de impuestos, calculada igual que el XML: un renglón por
     * impuesto, factor y tasa (0% y exento incluidos), proporcional a lo pagado.
     */
    private void ponerImpuestosPagoEnPdf(Map<String, Object> parametros) {
        ImpuestosPago20.Pago pago = new ImpuestosPago20.Pago();
        for (RnGcCfdisTbl documento : listaCfdis) {
            String equivalencia = ImpuestosPago20.equivalencia(documento.getMoneda(), cfdisId.getMonedaP());
            if (equivalencia == null) {
                continue; // el XML no se arma con monedas distintas
            }
            pago.agregar(impuestosDelDocumento(documento, lineasCfdisFacade.obtenerCfdisLineas(documento)), new BigDecimal(equivalencia));
        }
        String[] columnas = ImpuestosPago20.columnasPdf(pago);
        parametros.put("baseImp", columnas[0]);
        parametros.put("impuestoImp", columnas[1]);
        parametros.put("tipoFactorImp", columnas[2]);
        parametros.put("tasaOcuotaImp", columnas[3]);
        parametros.put("importeImp", columnas[4]);
    }

    public boolean crearXmlPago() throws Exception {
        System.out.println("crearXmlPago: " + cfdisLineas.size() + " | " + itemsFactura.size());
        String cadOrig = "";
        boolean valor = false;
        File tempFile = null;
        try {
            System.out.println("crearXML2");
            RnGcUsuariosTbl usuario = new RnGcUsuariosTbl();
            usuario = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            cfdisId.setNombreEmisor(usuario.getNombreCompleto());
            cfdisId.setRfcEmisor(usuario.getRfc());
            System.out.println("usuariocrearXMLPago: " + usuario);
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            //Raiz
            Document doc = docBuilder.newDocument();
            Element rootElement = doc.createElement("cfdi:Comprobante");
            doc.appendChild(rootElement);
            //Atributos Raiz
            Attr version = doc.createAttribute("Version");
            version.setValue("4.0");
            rootElement.setAttributeNode(version);
            Attr exportacion = doc.createAttribute("Exportacion");
            exportacion.setValue("01");
            rootElement.setAttributeNode(exportacion);
            //System.out.println(cfdisId.getSerie());
            if (cfdisId.getSerie() != null) {
                Attr serie = doc.createAttribute("Serie");
                serie.setValue(cfdisId.getSerie());
                rootElement.setAttributeNode(serie);
            }
            if (cfdisId.getFolio() != null) {
                Attr folio1 = doc.createAttribute("Folio");
                folio1.setValue(String.valueOf(cfdisId.getFolio()));
                rootElement.setAttributeNode(folio1);
            }//*/
            Attr fecha = doc.createAttribute("Fecha");
            System.out.println("fecha expedicion: " + cfdisId.getFechaExpedicion());
            fecha.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            rootElement.setAttributeNode(fecha);
            Attr sello = doc.createAttribute("Sello");
            sello.setValue("");
            rootElement.setAttributeNode(sello);
            Attr noCertificado = doc.createAttribute("NoCertificado");
            noCertificado.setValue(cfdisId.getCertificados_Id().getNumeroCertificado());
            rootElement.setAttributeNode(noCertificado);
            Attr certificado1 = doc.createAttribute("Certificado");
            certificado1.setValue("");
            rootElement.setAttributeNode(certificado1);
            if (cfdisId.getCondicionPago() != null && !cfdisId.getCondicionPago().isEmpty()) {
                Attr condicionPago = doc.createAttribute("CondicionesDePago");
                condicionPago.setValue(cfdisId.getCondicionPago());
                rootElement.setAttributeNode(condicionPago);
            }
            Attr subTotal = doc.createAttribute("SubTotal");
            subTotal.setValue("0");
            rootElement.setAttributeNode(subTotal);
            Attr moneda = doc.createAttribute("Moneda");
            moneda.setValue(cfdisId.getMoneda());
            rootElement.setAttributeNode(moneda);
            Attr total = doc.createAttribute("Total");
            total.setValue("0");
            rootElement.setAttributeNode(total);
            Attr tipoCfdi = doc.createAttribute("TipoDeComprobante");
            tipoCfdi.setValue(cfdisId.getTipoComprobante());
            rootElement.setAttributeNode(tipoCfdi);
            Attr lugarExp = doc.createAttribute("LugarExpedicion");
            lugarExp.setValue(mx.com.rocketnegocios.util.CodigoPostal.formatear(cfdisId.getLugarExpedicion()));
            rootElement.setAttributeNode(lugarExp);

            Attr cfdi = doc.createAttribute("xmlns:cfdi");
            cfdi.setValue("http://www.sat.gob.mx/cfd/4");
            rootElement.setAttributeNode(cfdi);
            Attr pago = doc.createAttribute("xmlns:pago20");
            pago.setValue("http://www.sat.gob.mx/Pagos20");
            rootElement.setAttributeNode(pago);
            Attr xsi = doc.createAttribute("xmlns:xsi");
            xsi.setValue("http://www.w3.org/2001/XMLSchema-instance");
            rootElement.setAttributeNode(xsi);
            Attr esquema = doc.createAttribute("xsi:schemaLocation");
            esquema.setValue("http://www.sat.gob.mx/cfd/4 http://www.sat.gob.mx/sitio_internet/cfd/4/cfdv40.xsd http://www.sat.gob.mx/Pagos20 http://www.sat.gob.mx/sitio_internet/cfd/Pagos/Pagos20.xsd");
            rootElement.setAttributeNode(esquema);
            //Nodo CfdiRelacionados
            if (cfdisId.getTipoRelacion() != null && listaCfdisRelacionados.size() > 0) {
                Element relacionados = doc.createElement("cfdi:CfdiRelacionados");
                rootElement.appendChild(relacionados);
                //Attributos CfdiRelacionados
                Attr tipoRelacion = doc.createAttribute("TipoRelacion");
                tipoRelacion.setValue(tipoRelacionSat(cfdisId.getTipoRelacion()));
                relacionados.setAttributeNode(tipoRelacion);
                for (int i = 0; i < listaCfdisRelacionados.size(); i++) {
                    Element relacionado = doc.createElement("cfdi:CfdiRelacionado");//NodoCfdiRelacionado
                    relacionados.appendChild(relacionado);
                    Attr uuid = doc.createAttribute("UUID");
                    uuid.setValue(listaCfdisRelacionados.get(i).getUuid());
                    relacionado.setAttributeNode(uuid);
                }
            }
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
            //nodo receptor
            Element receptor = doc.createElement("cfdi:Receptor");
            rootElement.appendChild(receptor);
            ponerReceptor(receptor);
            System.out.println("Probando1.0");
            System.out.println("Probando2.0");
            //Nodo conceptos
            Element conceptos = doc.createElement("cfdi:Conceptos");
            rootElement.appendChild(conceptos);
            //Atributos conceptos
            Element concepto = doc.createElement("cfdi:Concepto");
            conceptos.appendChild(concepto);
            Attr claveProd = doc.createAttribute("ClaveProdServ");
            claveProd.setValue("84111506");
            concepto.setAttributeNode(claveProd);
            System.out.println("Probando3.0");
            Attr cantidad = doc.createAttribute("Cantidad");
            cantidad.setValue("1");
            concepto.setAttributeNode(cantidad);
            Attr claveUnidad = doc.createAttribute("ClaveUnidad");
            claveUnidad.setValue("ACT");
            concepto.setAttributeNode(claveUnidad);
            System.out.println("Probando4.0");
            Attr descripcion = doc.createAttribute("Descripcion");
            descripcion.setValue("Pago");
            concepto.setAttributeNode(descripcion);
            Attr valorUnit = doc.createAttribute("ValorUnitario");
            valorUnit.setValue("0");
            concepto.setAttributeNode(valorUnit);
            Attr importe = doc.createAttribute("Importe");
            importe.setValue("0");
            concepto.setAttributeNode(importe);
            Attr objetoImp = doc.createAttribute("ObjetoImp");
            objetoImp.setValue("01");
            concepto.setAttributeNode(objetoImp);
            System.out.println("Probando5.0");
            //Nodo Complemento
            Element complemento = doc.createElement("cfdi:Complemento");
            rootElement.appendChild(complemento);
            //Nodo pagos
            Element pagos = doc.createElement("pago20:Pagos");
            complemento.appendChild(pagos);
            //Atributo Pagos
            Attr versionP = doc.createAttribute("Version");
            versionP.setValue("2.0");
            pagos.setAttributeNode(versionP);
            //Nodo Totales
            Element totales = doc.createElement("pago20:Totales");
            pagos.appendChild(totales);
            //Atributos pago
            Attr montoTotalP = doc.createAttribute("MontoTotalPagos");
            montoTotalP.setValue(String.valueOf(cfdisId.getMontoPago()));
            totales.setAttributeNode(montoTotalP);
            List<RnGcCfdisLineasTbl> listaCfd = new ArrayList<>();
            /*String TipoImpuesto = "", TipoImpuesto1 = "", TipoImpuesto2 = "", TipoImpuesto3 = "";
            String Impuesto1 = "", Impuesto2 = "", Impuesto3 = "";
            double TipoTasa = 0.0, TipoTasa1 = 0.0, TipoTasa2 = 0.0, TipoTasa3 = 0.0;
            String retenIVA = "", retenISR = "", retenIEPS = "";
            String ObjetoImpuesto = "";
            for (int a = 0; a < listaCfdis.size(); a++) {
                listaCfd = lineasCfdisFacade.obtenerCfdisLineas(listaCfdis.get(a));
                for (int b = 0; b < listaCfd.size(); b++) {
                    
                }
                ObjetoImpuesto = listaCfd.get(0).getProductoId().getObjetoImpId().getClave();
                TipoImpuesto = listaCfd.get(0).getTipoImpuesto();
                TipoTasa = listaCfd.get(0).getTipoTasa();
                if(listaCfd.get(0).getTipoTasa2() != null){
                    Impuesto1 = listaCfd.get(0).getImpuesto2();
                    TipoImpuesto1 = listaCfd.get(0).getTipoImpuesto2();
                    TipoTasa1 = listaCfd.get(0).getTipoTasa2();
                }
                if(listaCfd.get(0).getTipoTasa3() != null){
                    Impuesto2 = listaCfd.get(0).getImpuesto3();
                    TipoImpuesto2 = listaCfd.get(0).getTipoImpuesto3();
                    TipoTasa2 = listaCfd.get(0).getTipoTasa3();
                }
                if(listaCfd.get(0).getTipoTasa4() != null){
                    Impuesto3 = listaCfd.get(0).getImpuesto4();
                    TipoImpuesto3 = listaCfd.get(0).getTipoImpuesto4();
                    TipoTasa3 = listaCfd.get(0).getTipoTasa4();
                }
            }
            System.out.println("ObjetoImpuesto: " + ObjetoImpuesto);
            if(ObjetoImpuesto.equals("02")){
                System.out.println("TipoImpuesto: " + TipoImpuesto + "   TipoTasa: " + TipoTasa);
                if(TipoImpuesto.equals("Traslado") && TipoTasa == 0.16){    
                    Attr trasBase16 = doc.createAttribute("TotalTrasladosBaseIVA16");
                    trasBase16.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago()/1.16));
                    Attr trasImporte16 = doc.createAttribute("TotalTrasladosImpuestoIVA16");
                    trasImporte16.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/1.16)));
                    totales.setAttributeNode(trasBase16);
                    totales.setAttributeNode(trasImporte16);
                }else if(TipoImpuesto.equals("Traslado") && TipoTasa == 0.8){    
                    Attr trasBase8 = doc.createAttribute("TotalTrasladosBaseIVA8");
                    trasBase8.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago()/1.08));
                    Attr trasImporte8 = doc.createAttribute("TotalTrasladosImpuestoIVA8");
                    trasImporte8.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/1.08)));
                    totales.setAttributeNode(trasBase8);
                    totales.setAttributeNode(trasImporte8);
                } else if(TipoImpuesto.equals("Traslado") && TipoTasa == 0.0){    
                    Attr trasBase0 = doc.createAttribute("TotalTrasladosBaseIVA0");
                    trasBase0.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago()/1.0));
                    Attr trasImporte0 = doc.createAttribute("TotalTrasladosImpuestoIVA0");
                    trasImporte0.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/1.0)));
                    totales.setAttributeNode(trasBase0);
                    totales.setAttributeNode(trasImporte0);
                }
                if((TipoImpuesto1.equals("Retención") && Impuesto1.equals("001")) || 
                        (TipoImpuesto2.equals("Retención") && Impuesto2.equals("001") ||
                        (TipoImpuesto3.equals("Retención") && Impuesto3.equals("001")))){
                    Attr retencionesISR = doc.createAttribute("TotalRetencionesISR");
                    if(Impuesto1.equals("001"))
                        retencionesISR.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa1)));
                    else if(Impuesto2.equals("001"))
                        retencionesISR.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa2)));
                    else if(Impuesto3.equals("001"))
                        retencionesISR.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa3)));
                    totales.setAttributeNode(retencionesISR);
                    retenISR = retencionesISR.getValue();
                }
                if((TipoImpuesto1.equals("Retención") && Impuesto1.equals("002")) || 
                        (TipoImpuesto2.equals("Retención") && Impuesto2.equals("002") ||
                        (TipoImpuesto3.equals("Retención") && Impuesto3.equals("002")))){
                    Attr retencionesIVA = doc.createAttribute("TotalRetencionesIVA");
                    if(Impuesto1.equals("002"))
                        retencionesIVA.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa1)));
                    else if(Impuesto2.equals("002"))
                        retencionesIVA.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa2)));
                    else if(Impuesto3.equals("002"))
                        retencionesIVA.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa3)));
                    totales.setAttributeNode(retencionesIVA);
                    retenIVA = retencionesIVA.getValue();
                }
                if((TipoImpuesto1.equals("Retención") && Impuesto1.equals("003")) || 
                        (TipoImpuesto2.equals("Retención") && Impuesto2.equals("003") ||
                        (TipoImpuesto3.equals("Retención") && Impuesto3.equals("003")))){
                    Attr retencionesIEPS = doc.createAttribute("TotalRetencionesIEPS");
                    if(Impuesto1.equals("003"))
                        retencionesIEPS.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa1)));
                    else if(Impuesto2.equals("003"))
                        retencionesIEPS.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa2)));
                    else if(Impuesto3.equals("003"))
                        retencionesIEPS.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago() - (cfdisId.getMontoPago()/TipoTasa3)));
                    totales.setAttributeNode(retencionesIEPS);
                    retenIEPS = retencionesIEPS.getValue();
                }
            }*/
            //Nodo pago
            Element pago1 = doc.createElement("pago20:Pago");
            pagos.appendChild(pago1);
            //Atributos pago
            Attr fechaPago = doc.createAttribute("FechaPago");
            fechaPago.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaPago()));
            pago1.setAttributeNode(fechaPago);
            Attr formaPagoP = doc.createAttribute("FormaDePagoP");
            formaPagoP.setValue(cfdisId.getFormaPagoP());
            pago1.setAttributeNode(formaPagoP);
            Attr monedaP = doc.createAttribute("MonedaP");
            monedaP.setValue(cfdisId.getMonedaP());
            pago1.setAttributeNode(monedaP);
            Attr monto1 = doc.createAttribute("Monto");
            monto1.setValue(new DecimalFormat("0.00").format(cfdisId.getMontoPago()));
            pago1.setAttributeNode(monto1);
            Attr tipoCambioP = doc.createAttribute("TipoCambioP");
            BigDecimal tipoCambioPago;
            if (monedaP.getValue().equals("MXN")) {
                tipoCambioPago = BigDecimal.ONE;
                tipoCambioP.setValue("1");
            } else {
                try {
                    tipoCambioPago = new BigDecimal(cfdisId.getTipoCambioP().trim());
                } catch (NullPointerException | NumberFormatException ex) {
                    JsfUtil.addErrorMessage("El pago en " + monedaP.getValue() + " necesita su tipo de cambio.");
                    return false;
                }
                tipoCambioP.setValue(cfdisId.getTipoCambioP().trim());
            }
            pago1.setAttributeNode(tipoCambioP);
            System.out.println("Probando6.0");
            ImpuestosPago20.Pago impuestosPago = new ImpuestosPago20.Pago();
            for (int a = 0; a < listaCfdis.size(); a++) {
                listaCfd = lineasCfdisFacade.obtenerCfdisLineas(listaCfdis.get(a));
                //Nodo DocRelacionado
                Element docRelacionado = doc.createElement("pago20:DoctoRelacionado");
                pago1.appendChild(docRelacionado);
                //Atributo DocRelacionados
                if (listaCfdis.get(a).getFolio() != null) {
                    Attr folioP = doc.createAttribute("Folio"); //---------------
                    folioP.setValue(String.valueOf(listaCfdis.get(a).getFolio()));
                    docRelacionado.setAttributeNode(folioP);
                }
                System.out.println("Probando7.0");
                Attr idDoc = doc.createAttribute("IdDocumento"); //-------------
                idDoc.setValue(listaCfdis.get(a).getUuid());
                docRelacionado.setAttributeNode(idDoc);
                Attr impSaldoAnterior = doc.createAttribute("ImpSaldoAnt"); //-------------
                impSaldoAnterior.setValue(new DecimalFormat("0.00").format(listaCfdis.get(a).getSaldoInsoluto() + listaCfdis.get(a).getCantidadPagada()));
                docRelacionado.setAttributeNode(impSaldoAnterior);
                Attr impPagado = doc.createAttribute("ImpPagado"); //-------------
                impPagado.setValue(new DecimalFormat("0.00").format(listaCfdis.get(a).getCantidadPagada()));
                docRelacionado.setAttributeNode(impPagado);
                Attr saldoInsoluto = doc.createAttribute("ImpSaldoInsoluto"); //-------------
                saldoInsoluto.setValue(new DecimalFormat("0.00").format(listaCfdis.get(a).getSaldoInsoluto()));
                docRelacionado.setAttributeNode(saldoInsoluto);
                Attr objetoImpDR = doc.createAttribute("ObjetoImpDR"); //-------------
                System.out.println("Probando8.0");
                Attr moneda2 = doc.createAttribute("MonedaDR"); //-------------
                moneda2.setValue(listaCfdis.get(a).getMoneda());
                docRelacionado.setAttributeNode(moneda2);
                Attr equivalencia = doc.createAttribute("EquivalenciaDR");
                String valorEquivalencia = ImpuestosPago20.equivalencia(moneda2.getValue(), cfdisId.getMonedaP());
                if (valorEquivalencia == null) {
                    // Con monedas distintas hace falta el tipo de cambio acordado a la fecha del pago, que la pantalla aún no pide
                    JsfUtil.addErrorMessage("La factura " + listaCfdis.get(a).getUuid() + " está en " + moneda2.getValue()
                            + " y el pago en " + cfdisId.getMonedaP() + ". Por ahora el pago debe registrarse en la misma moneda que la factura.");
                    return false;
                }
                equivalencia.setValue(valorEquivalencia);
                docRelacionado.setAttributeNode(equivalencia);
                Attr numeroParcialidad = doc.createAttribute("NumParcialidad"); //-------------
                numeroParcialidad.setValue(String.valueOf(listaCfdis.get(a).getNumeroParcialidad()));
                docRelacionado.setAttributeNode(numeroParcialidad);
                if (listaCfdis.get(a).getSerie() != null) {
                    Attr serieP = doc.createAttribute("Serie"); //-------------
                    serieP.setValue(listaCfdis.get(a).getSerie());
                    docRelacionado.setAttributeNode(serieP);
                }
                boolean objImpues = false, impTras = false, impRet = false;
                String objImp = "";
                Double base = 0.0, impues = 0.0, baset = 0.0;
                for (int b = 0; b < listaCfd.size(); b++) {
                    if (listaCfd.get(b).getProductoId().getObjetoImpId().getClave().equals("02")) {
                        objImpues = true;
                    } else {
                        objImp = listaCfd.get(b).getProductoId().getObjetoImpId().getClave();
                    }
                    if (listaCfd.get(b).getTipoImpuesto() != null && listaCfd.get(b).getTipoImpuesto().equals("Traslado")) {
                        impues = listaCfd.get(b).getTipoTasa();
                        impTras = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto2() != null && listaCfd.get(b).getTipoImpuesto2().equals("Traslado")) {
                        impues = listaCfd.get(b).getTipoTasa2();
                        impTras = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto3() != null && listaCfd.get(b).getTipoImpuesto3().equals("Traslado")) {
                        impues = listaCfd.get(b).getTipoTasa3();
                        impTras = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto4() != null && listaCfd.get(b).getTipoImpuesto4().equals("Traslado")) {
                        impues = listaCfd.get(b).getTipoTasa4();
                        impTras = true;
                    }

                    if (listaCfd.get(b).getTipoImpuesto() != null && listaCfd.get(b).getTipoImpuesto().equals("Retención")) {
                        //impues -= listaCfd.get(b).getTipoTasa(); 
                        impRet = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto2() != null && listaCfd.get(b).getTipoImpuesto2().equals("Retención")) {
                        //impues -= listaCfd.get(b).getTipoTasa2(); 
                        impRet = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto3() != null && listaCfd.get(b).getTipoImpuesto3().equals("Retención")) {
                        //impues -= listaCfd.get(b).getTipoTasa3(); 
                        impRet = true;
                    }
                    if (listaCfd.get(b).getTipoImpuesto4() != null && listaCfd.get(b).getTipoImpuesto4().equals("Retención")) {
                        //impues -= listaCfd.get(b).getTipoTasa4(); 
                        impRet = true;
                    }
                }
                base = listaCfdis.get(a).getCantidadPagada() / (1 + impues);
                baset = listaCfdis.get(a).getCantidadPagada();
                if (objImpues) {
                    objetoImpDR.setValue("02");
                } else {
                    objetoImpDR.setValue(objImp);
                }
                docRelacionado.setAttributeNode(objetoImpDR);

                if (objImpues) {
                    // Impuestos del documento proporcionales a lo pagado, uno por impuesto, factor y tasa (0% y exento incluidos)
                    List<ImpuestosPago20.Impuesto> impuestosDocumento = impuestosDelDocumento(listaCfdis.get(a), listaCfd);
                    if (!impuestosDocumento.isEmpty()) {
                        Element impuestosDR = doc.createElement("pago20:ImpuestosDR");
                        docRelacionado.appendChild(impuestosDR);
                        Element retencionesDR = null;
                        Element trasladosDR = null;
                        for (ImpuestosPago20.Impuesto i : impuestosDocumento) {
                            Element nodo;
                            if (i.esRetencion()) {
                                if (retencionesDR == null) {
                                    retencionesDR = doc.createElement("pago20:RetencionesDR");
                                    impuestosDR.appendChild(retencionesDR);
                                }
                                nodo = doc.createElement("pago20:RetencionDR");
                                retencionesDR.appendChild(nodo);
                            } else {
                                if (trasladosDR == null) {
                                    trasladosDR = doc.createElement("pago20:TrasladosDR");
                                    impuestosDR.appendChild(trasladosDR);
                                }
                                nodo = doc.createElement("pago20:TrasladoDR");
                                trasladosDR.appendChild(nodo);
                            }
                            nodo.setAttribute("BaseDR", i.getBase().toPlainString());
                            nodo.setAttribute("ImpuestoDR", i.getImpuesto());
                            nodo.setAttribute("TipoFactorDR", i.getFactor());
                            if (!i.esExento()) {
                                nodo.setAttribute("TasaOCuotaDR", i.tasaTexto());
                                nodo.setAttribute("ImporteDR", i.getImporte().toPlainString());
                            }
                        }
                        impuestosPago.agregar(impuestosDocumento, new BigDecimal(equivalencia.getValue()));
                    }
                }
            }
            // Impuestos del pago y Totales: suma de los documentos relacionados (ver ImpuestosPago20)
            List<ImpuestosPago20.Impuesto> retencionesPago = impuestosPago.retenciones();
            List<ImpuestosPago20.Impuesto> trasladosPago = impuestosPago.traslados();
            if (!retencionesPago.isEmpty() || !trasladosPago.isEmpty()) {
                Element impuestosP = doc.createElement("pago20:ImpuestosP");
                pago1.appendChild(impuestosP);
                if (!retencionesPago.isEmpty()) {
                    Element retencionesP = doc.createElement("pago20:RetencionesP");
                    impuestosP.appendChild(retencionesP);
                    for (ImpuestosPago20.Impuesto r : retencionesPago) {
                        Element retencionP = doc.createElement("pago20:RetencionP");
                        retencionesP.appendChild(retencionP);
                        retencionP.setAttribute("ImpuestoP", r.getImpuesto());
                        retencionP.setAttribute("ImporteP", r.getImporte().toPlainString());
                    }
                }
                if (!trasladosPago.isEmpty()) {
                    Element trasladosP = doc.createElement("pago20:TrasladosP");
                    impuestosP.appendChild(trasladosP);
                    for (ImpuestosPago20.Impuesto t : trasladosPago) {
                        Element trasladoP = doc.createElement("pago20:TrasladoP");
                        trasladosP.appendChild(trasladoP);
                        trasladoP.setAttribute("BaseP", t.getBase().toPlainString());
                        trasladoP.setAttribute("ImpuestoP", t.getImpuesto());
                        trasladoP.setAttribute("TipoFactorP", t.getFactor());
                        if (!t.esExento()) {
                            trasladoP.setAttribute("TasaOCuotaP", t.tasaTexto());
                            trasladoP.setAttribute("ImporteP", t.getImporte().toPlainString());
                        }
                    }
                }
            }
            for (Map.Entry<String, String> totalPago : impuestosPago.totales(cfdisId.getMontoPago(), tipoCambioPago).entrySet()) {
                totales.setAttribute(totalPago.getKey(), totalPago.getValue());
            }
            System.out.println("Probando9.0");
            System.out.println("crearXML3");
            System.out.println("Probando");
            File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0.xslt"));            //Inicio calcula cadena original
            StreamSource sourceXSL = new StreamSource(xslt);
            System.out.println("Probando2");

            DOMSource source = new DOMSource(doc);
            //tempFile = new File("C:\\Users\\Developer1\\Desktop\\XMLs\\probandoXML.xml");
            tempFile = ImagenesImpreso.temporal(".xml");

            //FileWriter writer = new FileWriter(tempFile);
            System.out.println("Probando3");
            StreamResult sourceXml = new StreamResult(tempFile);
            TransformerFactory trasnformerFactory = TransformerFactory.newInstance();
            Transformer trasnformer = trasnformerFactory.newTransformer();
            trasnformer.transform(source, sourceXml);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();   //CadenaOrignal
            StreamResult cadenaOriginal = new StreamResult(baos);
            StreamSource sourceXml2 = new StreamSource(tempFile);
            TransformerFactory tFactory = TransformerFactory.newInstance();
            Transformer trasnformer2 = tFactory.newTransformer(sourceXSL);
            trasnformer2.transform(sourceXml2, cadenaOriginal);
            cadOrig = baos.toString("UTF-8");  // ✅ OBLIGATORIO                                          //CadenaOriginal
            crearSello(cadOrig);
            crearCertificado();
            leerCfdi(tempFile);
            if (modificarXml(cadOrig, tempFile)) {
                valor = true;
            } else {
                valor = false;
            }//*/
        } catch (NullPointerException ex) {
            System.out.println("Error: " + ex.getMessage());
            ex.printStackTrace();
        } catch (TransformerException ex2) {
            System.out.println("Error2: " + ex2.getMessage());
        } finally {
            ImagenesImpreso.borrar(tempFile);
        }
        return valor;
    }

    public boolean crearXmlIngEgre() {
        File tempFile = null;
        System.out.println("Iniciando proceso...");
        System.out.println("crearXmlIngEgre");
        String cadOrig = "";
        double totalPeso = 0.0;
        int totalMerc = 0;
        boolean valor = false;
        try {
            System.out.println("crearXML2");
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            //Raiz
            Document doc = docBuilder.newDocument();
            Element rootElement = doc.createElement("cfdi:Comprobante");
            doc.appendChild(rootElement);
            //Atributos Raiz
            Attr version = doc.createAttribute("Version");
            version.setValue("4.0");
            rootElement.setAttributeNode(version);
            Attr exportacion = doc.createAttribute("Exportacion");
            exportacion.setValue(cfdisId.getExportacionId().getClave());
            rootElement.setAttributeNode(exportacion);

            //System.out.println(cfdisId.getSerie());
            if (cfdisId.getSerie() != null) {
                Attr serie = doc.createAttribute("Serie");
                serie.setValue(cfdisId.getSerie());
                rootElement.setAttributeNode(serie);
            }
            if (cfdisId.getFolio() != null) {
                Attr folio1 = doc.createAttribute("Folio");
                folio1.setValue(String.valueOf(cfdisId.getFolio()));
                rootElement.setAttributeNode(folio1);
            }//*/
            Attr fecha = doc.createAttribute("Fecha");
            fecha.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            rootElement.setAttributeNode(fecha);
            Attr sello = doc.createAttribute("Sello");
            sello.setValue("");
            rootElement.setAttributeNode(sello);
            Attr formaPago = doc.createAttribute("FormaPago");
            formaPago.setValue(cfdisId.getFormaPago());
            rootElement.setAttributeNode(formaPago);
            Attr noCertificado = doc.createAttribute("NoCertificado");
            noCertificado.setValue(cfdisId.getCertificados_Id().getNumeroCertificado());
            rootElement.setAttributeNode(noCertificado);
            Attr certificado1 = doc.createAttribute("Certificado");
            certificado1.setValue("");
            rootElement.setAttributeNode(certificado1);
            if (Double.parseDouble(calcularDescuento()) > 0.0) {
                Attr descuentoRoot = doc.createAttribute("Descuento");
                descuentoRoot.setValue(calcularDescuento());
                rootElement.setAttributeNode(descuentoRoot);
            }
            if (!isFacturaGlobal() && cfdisId.getCondicionPago() != null && !cfdisId.getCondicionPago().isEmpty()) {
                Attr condicionPago = doc.createAttribute("CondicionesDePago");
                condicionPago.setValue(cfdisId.getCondicionPago());
                rootElement.setAttributeNode(condicionPago);
            }
            Attr subTotal = doc.createAttribute("SubTotal");
            subTotal.setValue(calcularSubtotal());
            rootElement.setAttributeNode(subTotal);
            Attr moneda = doc.createAttribute("Moneda");
            moneda.setValue(cfdisId.getMoneda());
            rootElement.setAttributeNode(moneda);
            if (cfdisId.getMoneda().equals("MXN") || cfdisId.getMoneda().equals("XXX")) {
                cfdisId.setTipoCambio(1.0);
            }
            if (tipoCambioSat() != null) {
                Attr tipoCambio = doc.createAttribute("TipoCambio");
                tipoCambio.setValue(tipoCambioSat());
                rootElement.setAttributeNode(tipoCambio);
            }
            Attr total = doc.createAttribute("Total");
            total.setValue(new DecimalFormat("0.00").format(calcularTotal()));
            rootElement.setAttributeNode(total);
            Attr tipoCfdi = doc.createAttribute("TipoDeComprobante");
            tipoCfdi.setValue(cfdisId.getTipoComprobante());
            rootElement.setAttributeNode(tipoCfdi);
            Attr metodoPago = doc.createAttribute("MetodoPago");
            metodoPago.setValue(cfdisId.getMetodoPago());
            rootElement.setAttributeNode(metodoPago);
            Attr lugarExp = doc.createAttribute("LugarExpedicion");
            lugarExp.setValue(mx.com.rocketnegocios.util.CodigoPostal.formatear(cfdisId.getLugarExpedicion()));
            rootElement.setAttributeNode(lugarExp);

            Attr cfdi = doc.createAttribute("xmlns:cfdi");
            cfdi.setValue("http://www.sat.gob.mx/cfd/4");
            rootElement.setAttributeNode(cfdi);
            boolean ingresoConCartaPorte = confirmacion && "Ingreso".equals(tipoCartaPorte);
            if (llevaImpuestosLocales()) {
                Attr impLocal = doc.createAttribute("xmlns:implocal");
                impLocal.setValue("http://www.sat.gob.mx/implocal");
                rootElement.setAttributeNode(impLocal);
            }
            Attr xsi = doc.createAttribute("xmlns:xsi");
            xsi.setValue("http://www.w3.org/2001/XMLSchema-instance");
            rootElement.setAttributeNode(xsi);
            if (ingresoConCartaPorte) {
                Attr cartaPorte3 = doc.createAttribute("xmlns:cartaporte31");
                cartaPorte3.setValue("http://www.sat.gob.mx/CartaPorte31");
                rootElement.setAttributeNode(cartaPorte3);
            }
            Attr esquema = doc.createAttribute("xsi:schemaLocation");
            esquema.setValue(esquemasDelCfdi(llevaImpuestosLocales(), ingresoConCartaPorte, "educativo".equals(complementoSeleccionado)));
            rootElement.setAttributeNode(esquema);
            ponerInformacionGlobal(rootElement);
            //Nodo CfdiRelacionados
            if (cfdisId.getTipoRelacion() != null && listaCfdisRelacionados.size() > 0) {
                Element relacionados = doc.createElement("cfdi:CfdiRelacionados");
                rootElement.appendChild(relacionados);
                //Attributos CfdiRelacionados
                Attr tipoRelacion = doc.createAttribute("TipoRelacion");
                tipoRelacion.setValue(tipoRelacionSat(cfdisId.getTipoRelacion()));
                relacionados.setAttributeNode(tipoRelacion);
                for (int i = 0; i < listaCfdisRelacionados.size(); i++) {
                    Element relacionado = doc.createElement("cfdi:CfdiRelacionado");//NodoCfdiRelacionado
                    relacionados.appendChild(relacionado);
                    Attr uuid = doc.createAttribute("UUID");
                    uuid.setValue(listaCfdisRelacionados.get(i).getUuid());
                    relacionado.setAttributeNode(uuid);
                }
            }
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
            //nodo receptor
            Element receptor = doc.createElement("cfdi:Receptor");
            rootElement.appendChild(receptor);
            ponerReceptor(receptor);

            System.out.println("crearXML3");
            //Nodo conceptos
            Element conceptos = doc.createElement("cfdi:Conceptos");
            rootElement.appendChild(conceptos);
            for (int i = 0; i < cfdisLineas.size(); i++) {
                //Atributos conceptos
                System.out.println("Entro a lineas**");
                Element concepto = doc.createElement("cfdi:Concepto");
                conceptos.appendChild(concepto);
                Attr claveProd = doc.createAttribute("ClaveProdServ");
                claveProd.setValue(String.valueOf(cfdisLineas.get(i).getClaveProdServ()));
                concepto.setAttributeNode(claveProd);
                Attr objetoImp = doc.createAttribute("ObjetoImp");
                objetoImp.setValue(cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave());
                concepto.setAttributeNode(objetoImp);
                if (cfdisLineas.get(i).getNoIdentificacion() != null && !cfdisLineas.get(i).getNoIdentificacion().isEmpty()) {
                    Attr noIdenti = doc.createAttribute("NoIdentificacion");
                    noIdenti.setValue(cfdisLineas.get(i).getNoIdentificacion());
                    concepto.setAttributeNode(noIdenti);
                }
                Attr cantidad = doc.createAttribute("Cantidad");
                cantidad.setValue(cantidadSat(cfdisLineas.get(i).getCantidad()));
                concepto.setAttributeNode(cantidad);
                Attr claveUnidad = doc.createAttribute("ClaveUnidad");
                claveUnidad.setValue(cfdisLineas.get(i).getClaveUnidad());
                concepto.setAttributeNode(claveUnidad);
                if (!isFacturaGlobal() && cfdisLineas.get(i).getUnidad() != null && !cfdisLineas.get(i).getUnidad().isEmpty()) {
                    Attr unidad = doc.createAttribute("Unidad");
                    unidad.setValue(cfdisLineas.get(i).getUnidad());
                    concepto.setAttributeNode(unidad);
                }
                Attr descripcion = doc.createAttribute("Descripcion");
                descripcion.setValue(cfdisLineas.get(i).getDescripcion());
                concepto.setAttributeNode(descripcion);
                Attr valorUnit = doc.createAttribute("ValorUnitario");
                valorUnit.setValue(valorUnitarioSat(cfdisLineas.get(i).getValorUnit()));
                concepto.setAttributeNode(valorUnit);
                Attr importe = doc.createAttribute("Importe");
                importe.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporte()));
                concepto.setAttributeNode(importe);
                if (cfdisLineas.get(i).getDescuento() != null && cfdisLineas.get(i).getDescuento() > 0.0) {
                    Attr descuento = doc.createAttribute("Descuento");
                    descuento.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getDescuento()));
                    concepto.setAttributeNode(descuento);
                }
                String objClave = cfdisLineas.get(i).getProductoId().getObjetoImpId().getClave();
                if (objClave.equals("02") || objClave.equals("06") || objClave.equals("07") || objClave.equals("08")) {
                    //nodo impuestos
                    System.out.println("llego hasta impuestos..");
                    Element impuestos = doc.createElement("cfdi:Impuestos");
                    concepto.appendChild(impuestos);
                    if (!objClave.equals("06") && !objClave.equals("08")) {
                        if ("Traslado".equals(cfdisLineas.get(i).getTipoImpuesto()) || "Traslado".equals(cfdisLineas.get(i).getTipoImpuesto2())
                                || "Traslado".equals(cfdisLineas.get(i).getTipoImpuesto3()) || "Traslado".equals(cfdisLineas.get(i).getTipoImpuesto4())) {
                            //nodo traslados
                            Element traslados = doc.createElement("cfdi:Traslados");
                            impuestos.appendChild(traslados);
                            if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")) {
                                System.out.println("1T");
                                //nodo traslado
                                boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Traslado", cfdisLineas.get(i).getImpuesto());
                                if (validarObjeto) {
                                    Element traslado = doc.createElement("cfdi:Traslado");
                                    traslados.appendChild(traslado);
                                    //atributos traslado
                                    Attr base1 = doc.createAttribute("Base");
                                    base1.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                    traslado.setAttributeNode(base1);
                                    Attr impuesto1 = doc.createAttribute("Impuesto");
                                    impuesto1.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto()));
                                    traslado.setAttributeNode(impuesto1);
                                    Attr factor1 = doc.createAttribute("TipoFactor");
                                    factor1.setValue(cfdisLineas.get(i).getTipoFactor());
                                    traslado.setAttributeNode(factor1);
                                    if (!factor1.getValue().equals("Exento")) {
                                        Attr importeImpuesto1 = doc.createAttribute("Importe");
                                        importeImpuesto1.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteimpuesto()));
                                        traslado.setAttributeNode(importeImpuesto1);
                                        if (cfdisLineas.get(i).getTipoTasa() > 1.0) {
                                            Attr tasa1 = doc.createAttribute("TasaOCuota");
                                            tasa1.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa() / 100));
                                            traslado.setAttributeNode(tasa1);
                                        } else {
                                            Attr tasa1 = doc.createAttribute("TasaOCuota");
                                            tasa1.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa()));
                                            traslado.setAttributeNode(tasa1);
                                        }
                                    }
                                }
                            }
                            System.out.println("dato1");
                            if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")) {
                                System.out.println("2T");
                                //nodo traslado
                                boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Traslado", cfdisLineas.get(i).getImpuesto2());
                                if (validarObjeto) {
                                    Element traslado = doc.createElement("cfdi:Traslado");
                                    traslados.appendChild(traslado);
                                    //atributos traslado
                                    Attr base2 = doc.createAttribute("Base");                       //Base
                                    base2.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                    traslado.setAttributeNode(base2);
                                    Attr impuesto2 = doc.createAttribute("Impuesto");            //Impuesto
                                    impuesto2.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto2()));
                                    traslado.setAttributeNode(impuesto2);
                                    Attr factor2 = doc.createAttribute("TipoFactor");            //TipoFactor
                                    factor2.setValue(cfdisLineas.get(i).getTipoFactor2());
                                    traslado.setAttributeNode(factor2);
                                    if (!factor2.getValue().equals("Exento")) {
                                        if (cfdisLineas.get(i).getTipoTasa2() > 1.0) {
                                            Attr tasa2 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa2.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa2() / 100));
                                            traslado.setAttributeNode(tasa2);
                                        } else {
                                            Attr tasa2 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa2.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa2()));
                                            traslado.setAttributeNode(tasa2);
                                        }
                                        Attr importeImpuesto2 = doc.createAttribute("Importe");     //ImporteImpuesto
                                        importeImpuesto2.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto2()));
                                        traslado.setAttributeNode(importeImpuesto2);
                                    }
                                }
                            }
                            System.out.println("dato2");
                            if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")) {
                                System.out.println("3T");
                                //nodo traslado
                                boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Traslado", cfdisLineas.get(i).getImpuesto3());
                                if (validarObjeto) {
                                    Element traslado = doc.createElement("cfdi:Traslado");
                                    traslados.appendChild(traslado);
                                    //atributos traslado
                                    Attr base3 = doc.createAttribute("Base");                       //Base
                                    base3.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                    traslado.setAttributeNode(base3);
                                    Attr impuesto3 = doc.createAttribute("Impuesto");            //Impuesto
                                    impuesto3.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto3()));
                                    traslado.setAttributeNode(impuesto3);
                                    Attr factor3 = doc.createAttribute("TipoFactor");            //TipoFactor
                                    factor3.setValue(cfdisLineas.get(i).getTipoFactor3());
                                    traslado.setAttributeNode(factor3);
                                    if (!factor3.getValue().equals("Exento")) {
                                        if (cfdisLineas.get(i).getTipoTasa3() > 1.0) {
                                            Attr tasa3 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa3.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa3() / 100));
                                            traslado.setAttributeNode(tasa3);
                                        } else {
                                            Attr tasa3 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa3.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa3()));
                                            traslado.setAttributeNode(tasa3);
                                        }
                                        Attr importeImpuesto3 = doc.createAttribute("Importe");     //ImporteImpuesto
                                        importeImpuesto3.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto3()));
                                        traslado.setAttributeNode(importeImpuesto3);
                                    }
                                }
                            }
                            System.out.println("dato3");
                            if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equals("Traslado")) {
                                System.out.println("4T");
                                //nodo traslado
                                boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Traslado", cfdisLineas.get(i).getImpuesto4());
                                if (validarObjeto) {
                                    Element traslado = doc.createElement("cfdi:Traslado");
                                    traslados.appendChild(traslado);
                                    //atributos traslado
                                    Attr base4 = doc.createAttribute("Base");                       //Base
                                    base4.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                    traslado.setAttributeNode(base4);
                                    Attr impuesto4 = doc.createAttribute("Impuesto");            //Impuesto
                                    impuesto4.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto4()));
                                    traslado.setAttributeNode(impuesto4);
                                    Attr factor4 = doc.createAttribute("TipoFactor");            //TipoFactor
                                    factor4.setValue(cfdisLineas.get(i).getTipoFactor4());
                                    traslado.setAttributeNode(factor4);
                                    if (!factor4.getValue().equals("Exento")) {
                                        if (cfdisLineas.get(i).getTipoTasa4() > 1.0) {
                                            Attr tasa4 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa4.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa4() / 100));
                                            traslado.setAttributeNode(tasa4);
                                        } else {
                                            Attr tasa4 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                            tasa4.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa4()));
                                            traslado.setAttributeNode(tasa4);
                                        }
                                        Attr importeImpuesto4 = doc.createAttribute("Importe");     //ImporteImpuesto
                                        importeImpuesto4.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto4()));
                                        traslado.setAttributeNode(importeImpuesto4);
                                    }
                                }
                            }
                            System.out.println("dato4");
                        }
                    }
                    System.out.println("salto el primer impuesto");
                    if (((cfdisLineas.get(i).getTipoImpuesto() != null) && cfdisLineas.get(i).getTipoImpuesto().equals("Retención"))
                            || ((cfdisLineas.get(i).getTipoImpuesto3() != null) && cfdisLineas.get(i).getTipoImpuesto3().equals("Retención"))
                            || ((cfdisLineas.get(i).getTipoImpuesto2() != null) && cfdisLineas.get(i).getTipoImpuesto2().equals("Retención"))
                            || ((cfdisLineas.get(i).getTipoImpuesto4() != null) && cfdisLineas.get(i).getTipoImpuesto4().equals("Retención"))) {
                        //nodo retenciones
                        Element retenciones = doc.createElement("cfdi:Retenciones");
                        impuestos.appendChild(retenciones);
                        if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Retención")) {
                            System.out.println("1R");
                            //nodo retencion
                            boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Retención", cfdisLineas.get(i).getImpuesto());
                            if (validarObjeto) {
                                Element retencion = doc.createElement("cfdi:Retencion");
                                retenciones.appendChild(retencion);
                                //atributos traslado
                                Attr baseR1 = doc.createAttribute("Base");                       //Base
                                baseR1.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                retencion.setAttributeNode(baseR1);
                                Attr impuestoR1 = doc.createAttribute("Impuesto");            //Impuesto
                                impuestoR1.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto()));
                                retencion.setAttributeNode(impuestoR1);
                                Attr factorR1 = doc.createAttribute("TipoFactor");            //TipoFactor
                                factorR1.setValue(cfdisLineas.get(i).getTipoFactor());
                                retencion.setAttributeNode(factorR1);
                                if (cfdisLineas.get(i).getTipoTasa() > 1.0) {
                                    Attr tasaR1 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR1.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa() / 100));
                                    retencion.setAttributeNode(tasaR1);
                                } else {
                                    Attr tasaR1 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR1.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa()));
                                    retencion.setAttributeNode(tasaR1);
                                }
                                Attr importeR1 = doc.createAttribute("Importe");               //Importe
                                importeR1.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteimpuesto()));
                                retencion.setAttributeNode(importeR1);
                            }
                        }
                        System.out.println("dato5");
                        if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Retención")) {
                            System.out.println("2R");
                            //nodo retencion
                            boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Retención", cfdisLineas.get(i).getImpuesto2());
                            if (validarObjeto) {
                                Element retencion = doc.createElement("cfdi:Retencion");
                                retenciones.appendChild(retencion);
                                //atributos traslado
                                Attr baseR2 = doc.createAttribute("Base");                       //Base
                                baseR2.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                retencion.setAttributeNode(baseR2);
                                Attr impuestoR2 = doc.createAttribute("Impuesto");            //Impuesto
                                impuestoR2.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto2()));
                                retencion.setAttributeNode(impuestoR2);
                                Attr factorR2 = doc.createAttribute("TipoFactor");            //TipoFactor
                                factorR2.setValue(cfdisLineas.get(i).getTipoFactor2());
                                retencion.setAttributeNode(factorR2);
                                if (cfdisLineas.get(i).getTipoTasa2() > 1.0) {
                                    Attr tasaR2 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR2.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa2() / 100));
                                    retencion.setAttributeNode(tasaR2);
                                } else {
                                    Attr tasaR2 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR2.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa2()));
                                    retencion.setAttributeNode(tasaR2);
                                }
                                Attr importeR2 = doc.createAttribute("Importe");               //Importe
                                importeR2.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto2()));
                                retencion.setAttributeNode(importeR2);
                            }
                        }
                        System.out.println("dato6");
                        if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Retención")) {
                            System.out.println("3R");
                            //nodo retencion
                            boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Retención", cfdisLineas.get(i).getImpuesto3());
                            if (validarObjeto) {
                                Element retencion = doc.createElement("cfdi:Retencion");
                                retenciones.appendChild(retencion);
                                //atributos traslado
                                Attr baseR3 = doc.createAttribute("Base");                       //Base
                                baseR3.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                retencion.setAttributeNode(baseR3);
                                Attr impuestoR3 = doc.createAttribute("Impuesto");            //Impuesto
                                impuestoR3.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto3()));
                                retencion.setAttributeNode(impuestoR3);
                                Attr factorR3 = doc.createAttribute("TipoFactor");            //TipoFactor
                                factorR3.setValue(cfdisLineas.get(i).getTipoFactor3());
                                retencion.setAttributeNode(factorR3);
                                if (cfdisLineas.get(i).getTipoTasa3() > 1.0) {
                                    Attr tasaR3 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR3.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa3() / 100));
                                    retencion.setAttributeNode(tasaR3);
                                } else {
                                    Attr tasaR3 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR3.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa3()));
                                    retencion.setAttributeNode(tasaR3);
                                }
                                Attr importeR3 = doc.createAttribute("Importe");               //Importe
                                importeR3.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto3()));
                                retencion.setAttributeNode(importeR3);
                            }
                        }
                        System.out.println("dato7");
                        if (cfdisLineas.get(i).getTipoImpuesto4() != null && cfdisLineas.get(i).getTipoImpuesto4().equalsIgnoreCase("Retención")) {
                            System.out.println("4R");
                            //nodo retencion
                            boolean validarObjeto = declaraImpuestoEnConcepto(objClave, "Retención", cfdisLineas.get(i).getImpuesto4());
                            if (validarObjeto) {
                                Element retencion = doc.createElement("cfdi:Retencion");
                                retenciones.appendChild(retencion);
                                //atributos traslado
                                Attr baseR4 = doc.createAttribute("Base");                       //Base
                                baseR4.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getBase()));
                                retencion.setAttributeNode(baseR4);
                                Attr impuestoR4 = doc.createAttribute("Impuesto");            //Impuesto
                                impuestoR4.setValue(String.valueOf(cfdisLineas.get(i).getImpuesto4()));
                                retencion.setAttributeNode(impuestoR4);
                                Attr factorR4 = doc.createAttribute("TipoFactor");            //TipoFactor
                                factorR4.setValue(cfdisLineas.get(i).getTipoFactor4());
                                retencion.setAttributeNode(factorR4);
                                if (cfdisLineas.get(i).getTipoTasa4() > 1.0) {
                                    Attr tasaR4 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR4.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa4() / 100));
                                    retencion.setAttributeNode(tasaR4);
                                } else {
                                    Attr tasaR4 = doc.createAttribute("TasaOCuota");             //TasaOCuota
                                    tasaR4.setValue("0" + new DecimalFormat(".000000").format(cfdisLineas.get(i).getTipoTasa4()));
                                    retencion.setAttributeNode(tasaR4);
                                }
                                Attr importeR4 = doc.createAttribute("Importe");               //Importe
                                importeR4.setValue(new DecimalFormat("0.00").format(cfdisLineas.get(i).getImporteImpuesto4()));
                                retencion.setAttributeNode(importeR4);
                            }
                        }
                        System.out.println("dato8");
                    }
                    quitarImpuestosVacios(concepto, impuestos);
                }
                ponerPedimento(concepto, cfdisLineas.get(i));
                if (complementoSeleccionado != null && !complementoSeleccionado.isEmpty() && complementoSeleccionado.equals("educativo")) {
                    // Creamos el nodo <cfdi:ComplementoConcepto>
                    Element complementoConcepto = doc.createElement("cfdi:ComplementoConcepto");
                    concepto.appendChild(complementoConcepto);

                    // Añadimos los atributos al elemento <iedu:instEducativas>
                    Element instEducativas = doc.createElement("iedu:instEducativas");
                    complementoConcepto.appendChild(instEducativas);

                    Attr iedu = doc.createAttribute("xmlns:iedu");
                    iedu.setValue("http://www.sat.gob.mx/iedu");
                    instEducativas.setAttributeNode(iedu);

                    Attr alumno = doc.createAttribute("nombreAlumno");
                    alumno.setValue(nombreAlumno);
                    instEducativas.setAttributeNode(alumno);

                    Attr CURP = doc.createAttribute("CURP");
                    CURP.setValue(curp);
                    instEducativas.setAttributeNode(CURP);

                    Attr nivelEducativ = doc.createAttribute("nivelEducativo");
                    nivelEducativ.setValue(nivelEducativo);
                    instEducativas.setAttributeNode(nivelEducativ);

                    Attr RVOE = doc.createAttribute("autRVOE");
                    RVOE.setValue(autRVOE);
                    instEducativas.setAttributeNode(RVOE);

                    ponerRfcPago(instEducativas, rfcPago);

                    Attr versionesc = doc.createAttribute("version");
                    versionesc.setValue("1.0");
                    instEducativas.setAttributeNode(versionesc);
                }
                if ("arrendamiento".equals(complementoSeleccionado) && llevaCuentaPredial(cfdisLineas.get(i), cfdisLineas)) {
                    Element complementoConcepto = doc.createElement("cfdi:CuentaPredial");
                    concepto.appendChild(complementoConcepto);

                    // Añadimos los atributos
                    Attr numero = doc.createAttribute("Numero");
                    numero.setValue(cuentaPredial);
                    complementoConcepto.setAttributeNode(numero);
                }
            }
            System.out.println("Termino Impuestos");
            //nodo impuestos
            System.out.println("crearXML4");
            Element impuestos = doc.createElement("cfdi:Impuestos");
            if (Double.parseDouble(trasladadoISR()) > 0.0 || (Double.parseDouble(trasladadoIva()) > 0.0 || iva0() || Double.parseDouble(trasladadoExento()) > 0.0) || Double.parseDouble(trasladadoIEPS()) > 0.0 || Double.parseDouble(retenidosISR()) > 0.0 || Double.parseDouble(retenidosIva()) > 0.0 || Double.parseDouble(retenidosIEPS()) > 0.0) {
                rootElement.appendChild(impuestos);
            }
            if (Double.parseDouble(retenidosISR()) > 0.0 || Double.parseDouble(retenidosIva()) > 0.0 || Double.parseDouble(retenidosIEPS()) > 0.0) {
                //Atributos impuestos
                System.out.println("Retenidos");
                Attr totalRetenidos = doc.createAttribute("TotalImpuestosRetenidos");
                totalRetenidos.setValue(new DecimalFormat("0.00").format(Double.parseDouble(retenidosISR()) + Double.parseDouble(retenidosIva()) + Double.parseDouble(retenidosIEPS())));
                if (Double.parseDouble(totalRetenidos.getNodeValue()) > 0) {
                    impuestos.setAttributeNode(totalRetenidos);
                }
                //nodo retenciones
                Element retenciones = doc.createElement("cfdi:Retenciones");
                impuestos.appendChild(retenciones);
                //nodo retencion
                if (Double.parseDouble(retenidosISR()) > 0.0) {
                    Element retencionIsr = doc.createElement("cfdi:Retencion");
                    retenciones.appendChild(retencionIsr);
                    //atributos retencion
                    Attr impuestoIsr = doc.createAttribute("Impuesto");
                    impuestoIsr.setValue("001");
                    retencionIsr.setAttributeNode(impuestoIsr);
                    Attr importeIsr = doc.createAttribute("Importe");
                    importeIsr.setValue(retenidosISR());
                    retencionIsr.setAttributeNode(importeIsr);
                }
                if (Double.parseDouble(retenidosIva()) > 0.0) {
                    Element retencionIsr = doc.createElement("cfdi:Retencion");
                    retenciones.appendChild(retencionIsr);
                    //atributos retencion
                    Attr impuestoIsr = doc.createAttribute("Impuesto");
                    impuestoIsr.setValue("002");
                    retencionIsr.setAttributeNode(impuestoIsr);
                    Attr importeIsr = doc.createAttribute("Importe");
                    importeIsr.setValue(retenidosIva());
                    retencionIsr.setAttributeNode(importeIsr);
                }
                if (Double.parseDouble(retenidosIEPS()) > 0.0) {
                    Element retencionIsr = doc.createElement("cfdi:Retencion");
                    retenciones.appendChild(retencionIsr);
                    //atributos retencion
                    Attr impuestoIsr = doc.createAttribute("Impuesto");
                    impuestoIsr.setValue("003");
                    retencionIsr.setAttributeNode(impuestoIsr);
                    Attr importeIsr = doc.createAttribute("Importe");
                    importeIsr.setValue(retenidosIEPS());
                    retencionIsr.setAttributeNode(importeIsr);
                }
            }
            System.out.println("Retenidos2");
            if (Double.parseDouble(trasladadoISR()) > 0.0 || (Double.parseDouble(trasladadoIva()) > 0.0 || iva0() || Double.parseDouble(trasladadoExento()) > 0.0) || Double.parseDouble(trasladadoIEPS()) > 0.0) {
                //Atributos impuestos
                System.out.println("Trasladados");
                Attr totalTrasladado = doc.createAttribute("TotalImpuestosTrasladados");
                totalTrasladado.setValue(new DecimalFormat("0.00").format(Double.parseDouble(trasladadoISR()) + Double.parseDouble(trasladadoIva()) + Double.parseDouble(trasladadoIEPS())));
                if (Double.parseDouble(totalTrasladado.getNodeValue()) > 0) {
                    impuestos.setAttributeNode(totalTrasladado);
                }

                //nodo traslados
                Element traslados = doc.createElement("cfdi:Traslados");
                impuestos.appendChild(traslados);
                if (iva16() > 0.0) {
                    //nodo traslado
                    Element traslado16 = doc.createElement("cfdi:Traslado");
                    traslados.appendChild(traslado16);
                    //atributos traslado
                    Attr base6 = doc.createAttribute("Base");
                    base6.setValue(new DecimalFormat("0.00").format(baseT16));
                    traslado16.setAttributeNode(base6);
                    Attr importe16 = doc.createAttribute("Importe");
                    importe16.setValue(new DecimalFormat("0.00").format(iva16()));
                    traslado16.setAttributeNode(importe16);
                    Attr impuesto16 = doc.createAttribute("Impuesto");
                    impuesto16.setValue("002");
                    traslado16.setAttributeNode(impuesto16);
                    Attr tasa16 = doc.createAttribute("TasaOCuota");
                    tasa16.setValue("0.160000");
                    traslado16.setAttributeNode(tasa16);
                    Attr factor16 = doc.createAttribute("TipoFactor");
                    factor16.setValue("Tasa");
                    traslado16.setAttributeNode(factor16);
                }
                if (iva8() > 0.0) {
                    //nodo traslado
                    Element traslado8 = doc.createElement("cfdi:Traslado");
                    traslados.appendChild(traslado8);
                    //atributos traslado
                    Attr base8 = doc.createAttribute("Base");
                    base8.setValue(new DecimalFormat("0.00").format(baseT8));
                    traslado8.setAttributeNode(base8);
                    Attr importe8 = doc.createAttribute("Importe");
                    importe8.setValue(new DecimalFormat("0.00").format(iva8()));
                    traslado8.setAttributeNode(importe8);
                    Attr impuesto8 = doc.createAttribute("Impuesto");
                    impuesto8.setValue("002");
                    traslado8.setAttributeNode(impuesto8);
                    Attr tasa8 = doc.createAttribute("TasaOCuota");
                    tasa8.setValue("0.080000");
                    traslado8.setAttributeNode(tasa8);
                    Attr factor8 = doc.createAttribute("TipoFactor");
                    factor8.setValue("Tasa");
                    traslado8.setAttributeNode(factor8);
                }
                if (iva0()) {
                    //nodo traslado
                    Element traslado0 = doc.createElement("cfdi:Traslado");
                    traslados.appendChild(traslado0);
                    //atributos traslado
                    Attr base0 = doc.createAttribute("Base");
                    base0.setValue(new DecimalFormat("0.00").format(baseT0));
                    traslado0.setAttributeNode(base0);
                    Attr importe0 = doc.createAttribute("Importe");
                    importe0.setValue(new DecimalFormat("0.00").format(0.0));
                    traslado0.setAttributeNode(importe0);
                    Attr impuesto0 = doc.createAttribute("Impuesto");
                    impuesto0.setValue("002");
                    traslado0.setAttributeNode(impuesto0);
                    Attr tasa0 = doc.createAttribute("TasaOCuota");
                    tasa0.setValue("0.000000");
                    traslado0.setAttributeNode(tasa0);
                    Attr factor0 = doc.createAttribute("TipoFactor");
                    factor0.setValue("Tasa");
                    traslado0.setAttributeNode(factor0);
                }
                if (Double.parseDouble(trasladadoExento()) > 0.0) {
                    //nodo traslado
                    Element traslado0 = doc.createElement("cfdi:Traslado");
                    traslados.appendChild(traslado0);
                    //atributos traslado
                    Attr base0 = doc.createAttribute("Base");
                    base0.setValue(trasladadoExento());
                    traslado0.setAttributeNode(base0);
                    Attr impuesto0 = doc.createAttribute("Impuesto");
                    impuesto0.setValue("002");
                    traslado0.setAttributeNode(impuesto0);
                    Attr factor0 = doc.createAttribute("TipoFactor");
                    factor0.setValue("Exento");
                    traslado0.setAttributeNode(factor0);
                }
                agregarTrasladosIeps(doc, traslados);
            }
            //Complemento
            if (llevaImpuestosLocales() || (confirmacion && tipoCartaPorte.equals("Ingreso"))) {
                Element complemento = doc.createElement("cfdi:Complemento");
                rootElement.appendChild(complemento);
                if (llevaImpuestosLocales()) {
                    //Nodo impuestos locales
                    Element impuestosLocales = doc.createElement("implocal:ImpuestosLocales");
                    complemento.appendChild(impuestosLocales);
                    //Atributo impuestos locales
                    Attr versionLocal = doc.createAttribute("version");
                    versionLocal.setValue("1.0");
                    impuestosLocales.setAttributeNode(versionLocal);
                    Attr totalRetenciones = doc.createAttribute("TotaldeRetenciones");
                    totalRetenciones.setValue(retenidosLocales());
                    impuestosLocales.setAttributeNode(totalRetenciones);
                    Attr totalTraslados = doc.createAttribute("TotaldeTraslados");
                    totalTraslados.setValue(trasladosLocales());
                    impuestosLocales.setAttributeNode(totalTraslados);
                    if (Double.parseDouble(retenidosLocales()) > 0.0) {
                        for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                            if (listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTipoimpuestoId().getTipoImpuesto().equals("Retención")) {
                                //Nodo RetencionesLocales
                                Element retencionLocal = doc.createElement("implocal:RetencionesLocales");
                                impuestosLocales.appendChild(retencionLocal);
                                //Atributos RetencionesLocales
                                Attr retenidoLocal = doc.createAttribute("ImpLocRetenido");
                                retenidoLocal.setValue(listaImpuestosCfdis.get(i).getImpuestosLocalesId().getNombreImpuesto());
                                retencionLocal.setAttributeNode(retenidoLocal);
                                Attr tasaRetencion = doc.createAttribute("TasadeRetencion");
                                tasaRetencion.setValue(tasaLocalEnPorcentaje(listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTasaCuota()));
                                retencionLocal.setAttributeNode(tasaRetencion);
                                Attr importeRetenido = doc.createAttribute("Importe");
                                importeRetenido.setValue(new DecimalFormat("0.00").format(listaImpuestosCfdis.get(i).getImporte()));
                                retencionLocal.setAttributeNode(importeRetenido);
                            }
                        }
                    }
                    if (Double.parseDouble(trasladosLocales()) > 0.0) {
                        for (int i = 0; i < listaImpuestosCfdis.size(); i++) {
                            if (listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTipoimpuestoId().getTipoImpuesto().equals("Traslado")) {
                                //Nodo TrasladosLocales
                                Element trasladadoLocal = doc.createElement("implocal:TrasladosLocales");
                                impuestosLocales.appendChild(trasladadoLocal);
                                //Atributos TrasladosLocales
                                Attr trasladoLocal = doc.createAttribute("ImpLocTrasladado");
                                trasladoLocal.setValue(listaImpuestosCfdis.get(i).getImpuestosLocalesId().getNombreImpuesto());
                                trasladadoLocal.setAttributeNode(trasladoLocal);
                                Attr tasaTraslado = doc.createAttribute("TasadeTraslado");
                                tasaTraslado.setValue(tasaLocalEnPorcentaje(listaImpuestosCfdis.get(i).getImpuestosLocalesId().getTasaCuota()));
                                trasladadoLocal.setAttributeNode(tasaTraslado);
                                Attr importeTraslado = doc.createAttribute("Importe");
                                importeTraslado.setValue(new DecimalFormat("0.00").format(listaImpuestosCfdis.get(i).getImporte()));
                                trasladadoLocal.setAttributeNode(importeTraslado);
                            }
                        }
                    }
                }
                System.out.println("confirmacion: " + confirmacion);
                if (confirmacion && tipoCartaPorte.equals("Ingreso")) {
                    List<RnGcCfdisLineasTbl> itemsEncDetalle = new ArrayList<>();
                    for (RnGcCfdisLineasTbl prod : listaprod1) {
                        itemsEncDetalle.add(prod);
                    }
                    for (RnGcCfdisLineasTbl prod : listaprod2) {
                        itemsEncDetalle.add(prod);
                    }
                    for (RnGcCfdisLineasTbl prod : listaprod3) {
                        itemsEncDetalle.add(prod);
                    }
                    String uuidR = UUID.randomUUID().toString();
                    uuidR = uuidR.toUpperCase();
                    uuidR = "CCC" + uuidR.substring(3);
                    System.out.println("itemsEncDetalle: " + itemsEncDetalle);
                    /*NodeList items = doc.getElementsByTagName("cfdi:Complemento");
                Element complemento = doc.createElement("cfdi:Complemento");
                System.out.println("items.getLength(): " + items.getLength());
                if(items.getLength() == 0){
                    rootElement.appendChild(complemento);
                }*/
                    Element carta = doc.createElement("cartaporte31:CartaPorte");
                    complemento.appendChild(carta);

                    Attr versi = doc.createAttribute("Version");
                    versi.setNodeValue("3.1");
                    carta.setAttributeNode(versi);
                    Attr IdCCP = doc.createAttribute("IdCCP");
                    //IdCCP.setNodeValue("CCCF0A7A-D86C-4CB7-865D-5C016AA640D4");
                    IdCCP.setNodeValue(uuidR);
                    carta.setAttributeNode(IdCCP);
                    Attr transpor = doc.createAttribute("TranspInternac");
                    transpor.setNodeValue(cartaPorte.getTransporteInter());
                    carta.setAttributeNode(transpor);
                    Attr totalDist = doc.createAttribute("TotalDistRec");
                    totalDist.setNodeValue(cartaPorte.getTotalDistancia());
                    carta.setAttributeNode(totalDist);
                    Element ubicaciones = doc.createElement("cartaporte31:Ubicaciones");
                    carta.appendChild(ubicaciones);

                    Element ubicacion = doc.createElement("cartaporte31:Ubicacion");
                    ubicaciones.appendChild(ubicacion);

                    Attr tipoUbicacion = doc.createAttribute("TipoUbicacion");
                    tipoUbicacion.setValue("Origen");
                    ubicacion.setAttributeNode(tipoUbicacion);
                    System.out.println("destinos: " + destinos);
                    if (destinos.size() > 1) {
                        Attr idUbicacion = doc.createAttribute("IDUbicacion");
                        idUbicacion.setValue(destinos.get(0).getOrigen());
                        ubicacion.setAttributeNode(idUbicacion);
                    }
                    Attr rfcRemitente = doc.createAttribute("RFCRemitenteDestinatario");
                    rfcRemitente.setValue(cartaPorte.getRfcRemitente());
                    ubicacion.setAttributeNode(rfcRemitente);
                    Attr nombreRemitente = doc.createAttribute("NombreRemitenteDestinatario");
                    nombreRemitente.setValue(cartaPorte.getNombreRemitente());
                    ubicacion.setAttributeNode(nombreRemitente);
                    Attr fechaSalida = doc.createAttribute("FechaHoraSalidaLlegada");
                    fechaSalida.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cartaPorte.getFechaSalida()));
                    ubicacion.setAttributeNode(fechaSalida);
                    System.out.println("FechaSalida(): " + cartaPorte.getFechaSalida());
                    Element domicilioR = doc.createElement("cartaporte31:Domicilio");
                    ubicacion.appendChild(domicilioR);

                    Attr municipioR = doc.createAttribute("Municipio");
                    municipioR.setValue(cartaPorte.getClaveMunicipio());
                    domicilioR.setAttributeNode(municipioR);
                    Attr estadoR = doc.createAttribute("Estado");
                    estadoR.setValue(cartaPorte.getClaveEstado());
                    domicilioR.setAttributeNode(estadoR);
                    Attr paisR = doc.createAttribute("Pais");
                    paisR.setValue(cartaPorte.getClavePais());
                    domicilioR.setAttributeNode(paisR);
                    Attr codigoPostalR = doc.createAttribute("CodigoPostal");
                    codigoPostalR.setValue(String.valueOf(cartaPorte.getCodPostal()));
                    domicilioR.setAttributeNode(codigoPostalR);
                    Attr calleR = doc.createAttribute("Calle");
                    calleR.setValue(cartaPorte.getCalle());
                    domicilioR.setAttributeNode(calleR);
                    Attr nExteriorR = doc.createAttribute("NumeroExterior");
                    nExteriorR.setValue(cartaPorte.getNoExt());
                    domicilioR.setAttributeNode(nExteriorR);
                    Attr coloniaR = doc.createAttribute("Colonia");
                    coloniaR.setValue(cartaPorte.getClaveColonia());
                    domicilioR.setAttributeNode(coloniaR);

                    for (RnGcCpOrigendestinoTbl od : destinos) {
                        Element ubicacionD = doc.createElement("cartaporte31:Ubicacion");
                        ubicaciones.appendChild(ubicacionD);
                        if (destinos.size() > 1) {
                            Attr idUbicacionD = doc.createAttribute("IDUbicacion");
                            idUbicacionD.setValue(od.getDestino());
                            ubicacionD.setAttributeNode(idUbicacionD);
                        }
                        Attr tipoUbicacionD = doc.createAttribute("TipoUbicacion");
                        tipoUbicacionD.setValue("Destino");
                        ubicacionD.setAttributeNode(tipoUbicacionD);
                        Attr rfcDestinatario = doc.createAttribute("RFCRemitenteDestinatario");
                        rfcDestinatario.setValue(od.getRfcDestinatario());
                        ubicacionD.setAttributeNode(rfcDestinatario);
                        Attr nombreDestinatario = doc.createAttribute("NombreRemitenteDestinatario");
                        nombreDestinatario.setValue(od.getNombreDestinatario());
                        ubicacionD.setAttributeNode(nombreDestinatario);
                        Attr fechaLlegada = doc.createAttribute("FechaHoraSalidaLlegada");
                        fechaLlegada.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(od.getFechaLlegada()));
                        ubicacionD.setAttributeNode(fechaLlegada);
                        Attr distancia = doc.createAttribute("DistanciaRecorrida");
                        distancia.setValue(String.valueOf(od.getDistancia()));
                        ubicacionD.setAttributeNode(distancia);

                        Element domicilioD = doc.createElement("cartaporte31:Domicilio");
                        ubicacionD.appendChild(domicilioD);

                        Attr municipioD = doc.createAttribute("Municipio");
                        municipioD.setValue(od.getClaveMunicipio());
                        domicilioD.setAttributeNode(municipioD);
                        Attr estadoD = doc.createAttribute("Estado");
                        estadoD.setValue(od.getClaveEstado());
                        domicilioD.setAttributeNode(estadoD);
                        Attr paisD = doc.createAttribute("Pais");
                        paisD.setValue(od.getClavePais());
                        domicilioD.setAttributeNode(paisD);
                        Attr codigoPostalD = doc.createAttribute("CodigoPostal");
                        codigoPostalD.setValue(String.valueOf(od.getCodPostal()));
                        domicilioD.setAttributeNode(codigoPostalD);
                        Attr calleD = doc.createAttribute("Calle");
                        calleD.setValue(od.getCalle());
                        domicilioD.setAttributeNode(calleD);
                        Attr nExteriorD = doc.createAttribute("NumeroExterior");
                        nExteriorD.setValue(od.getNoExt());
                        domicilioD.setAttributeNode(nExteriorD);
                        Attr coloniaD = doc.createAttribute("Colonia");
                        coloniaD.setValue(od.getClaveColonia());
                        domicilioD.setAttributeNode(coloniaD);
                    }

                    Element mercancias = doc.createElement("cartaporte31:Mercancias");
                    carta.appendChild(mercancias);

                    Attr pesoTotal = doc.createAttribute("PesoBrutoTotal");
                    Attr unidadPeso = doc.createAttribute("UnidadPeso");
                    unidadPeso.setValue("KGM");
                    mercancias.setAttributeNode(unidadPeso);
                    Attr pesoNeto = doc.createAttribute("PesoNetoTotal");
                    Attr numeroMercancias = doc.createAttribute("NumTotalMercancias");

                    for (RnGcCfdisLineasTbl endDetalle : itemsEncDetalle) {
                        Element mercancia = doc.createElement("cartaporte31:Mercancia");
                        mercancias.appendChild(mercancia);
                        System.out.print("Cantidad: " + endDetalle.getCantidad() + "  Peso " + endDetalle.getProductoId().getPeso());
                        totalMerc++;
                        totalPeso += endDetalle.getCantidad() * endDetalle.getProductoId().getPeso();

                        Attr bienes = doc.createAttribute("BienesTransp");
                        bienes.setValue(endDetalle.getProductoId().getClaveProductServ());
                        mercancia.setAttributeNode(bienes);
                        Attr cantidad = doc.createAttribute("Cantidad");
                        cantidad.setValue(String.valueOf(endDetalle.getCantidad()));
                        mercancia.setAttributeNode(cantidad);
                        Attr claveUnidad = doc.createAttribute("ClaveUnidad");
                        claveUnidad.setValue(endDetalle.getProductoId().getClaveUnidad());
                        mercancia.setAttributeNode(claveUnidad);
                        Attr unidad = doc.createAttribute("Unidad");
                        unidad.setValue(endDetalle.getProductoId().getUnidad());
                        mercancia.setAttributeNode(unidad);
                        Attr descripcion = doc.createAttribute("Descripcion");
                        descripcion.setValue(endDetalle.getProductoId().getDescripcion());
                        mercancia.setAttributeNode(descripcion);
                        Attr peso = doc.createAttribute("PesoEnKg");
                        peso.setValue(new DecimalFormat("0.000").format((endDetalle.getCantidad() * endDetalle.getProductoId().getPeso())));
                        mercancia.setAttributeNode(peso);
                        CartaPorteXml.materialPeligroso(mercancia, endDetalle.getProductoId());
                        if (destinos.size() > 1) {
                            Element cantidadTrans = doc.createElement("cartaporte31:CantidadTransporta");
                            mercancia.appendChild(cantidadTrans);

                            Attr cantidadT = doc.createAttribute("Cantidad");
                            cantidadT.setValue(String.valueOf(endDetalle.getCantidad()));
                            cantidadTrans.setAttributeNode(cantidadT);
                            Attr idDestino = doc.createAttribute("IDDestino");
                            Attr idOrigen = doc.createAttribute("IDOrigen");
                            if (endDetalle.getImpuesto4().equals("1")) {
                                idDestino.setValue(destinos.get(0).getDestino());
                                idOrigen.setValue(destinos.get(0).getOrigen());
                            }
                            if (endDetalle.getImpuesto4().equals("2")) {
                                idDestino.setValue(destinos.get(1).getDestino());
                                idOrigen.setValue(destinos.get(1).getOrigen());
                            }
                            if (endDetalle.getImpuesto4().equals("3")) {
                                idDestino.setValue(destinos.get(2).getDestino());
                                idOrigen.setValue(destinos.get(2).getOrigen());
                            }
                            cantidadTrans.setAttributeNode(idDestino);
                            cantidadTrans.setAttributeNode(idOrigen);

                        }
                    }
                    pesoTotal.setValue(new DecimalFormat("0.000").format((totalPeso)));
                    mercancias.setAttributeNode(pesoTotal);
                    numeroMercancias.setValue(String.valueOf(totalMerc));
                    mercancias.setAttributeNode(numeroMercancias);
                    /*pesoNeto.setValue(new DecimalFormat("000").format((totalPeso)));
                mercancias.setAttributeNode(pesoNeto);*/

                    Element auto = doc.createElement("cartaporte31:Autotransporte");
                    mercancias.appendChild(auto);

                    Attr permiso = doc.createAttribute("PermSCT");
                    permiso.setValue(cartaPorte.getUnidadId().getTipoPermisoId().getClave());
                    auto.setAttributeNode(permiso);
                    Attr numeroPer = doc.createAttribute("NumPermisoSCT");
                    numeroPer.setValue(cartaPorte.getUnidadId().getNumeroPermiso());
                    auto.setAttributeNode(numeroPer);

                    Element identificacion = doc.createElement("cartaporte31:IdentificacionVehicular");
                    auto.appendChild(identificacion);

                    Attr configuracion = doc.createAttribute("ConfigVehicular");
                    configuracion.setValue(cartaPorte.getUnidadId().getConfigVehiculoId().getClave());
                    identificacion.setAttributeNode(configuracion);
                    Attr pesoVehicular = doc.createAttribute("PesoBrutoVehicular");
                    pesoVehicular.setValue(MercanciaCartaPorte.pesoBrutoVehicular(cartaPorte.getUnidadId().getPesoVehicular(), totalPeso));
                    identificacion.setAttributeNode(pesoVehicular);
                    Attr placa = doc.createAttribute("PlacaVM");
                    placa.setValue(cartaPorte.getUnidadId().getPlacas());
                    identificacion.setAttributeNode(placa);
                    Attr modelo = doc.createAttribute("AnioModeloVM");
                    modelo.setValue(String.valueOf(cartaPorte.getUnidadId().getAnio()));
                    identificacion.setAttributeNode(modelo);

                    CartaPorteXml.seguros(auto, cartaPorte.getUnidadId().getSeguroId(), MercanciaCartaPorte.hayMaterialPeligroso(itemsEncDetalle));
                    CartaPorteXml.remolques(auto, cartaPorte.getUnidadId());
                    CartaPorteXml.figuras(carta, cartaPorte.getConductorId(), cartaPorte.getUnidadId());
                }
            }
            if (confirmacion && tipoCartaPorte.equals("Traslado")) {
                crearXMLCartaPorte();
            }

            System.out.println("Trasladados2");
            System.out.println("Probando");
            File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0_ccp_3_1.xslt"));
            /*if (confirmacion)
                xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0.xslt"));
            else
                xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_cartaporte_3_1.xslt"));
             */
            StreamSource sourceXSL = new StreamSource(xslt);
            System.out.println("Probando2");

            DOMSource source = new DOMSource(doc);
            System.out.println("Probando3");
            tempFile = ImagenesImpreso.temporal(".xml");
            //tempFile = new File("C:\\Users\\Developer1\\Desktop\\Nueva carpeta\\NuevoPrueba.xml");
            System.out.println("Probando3.1");
            //FileWriter writer = new FileWriter(tempFile);
            System.out.println("Probando3.2");
            StreamResult sourceXml = new StreamResult(tempFile);
            TransformerFactory trasnformerFactory = TransformerFactory.newInstance();
            Transformer trasnformer = trasnformerFactory.newTransformer();
            trasnformer.transform(source, sourceXml);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();           //CadenaOrignal
            StreamResult cadenaOriginal = new StreamResult(baos);

            StreamSource sourceXml2 = new StreamSource(tempFile);
            TransformerFactory tFactory = TransformerFactory.newInstance();
            Transformer trasnformer2 = tFactory.newTransformer(sourceXSL);
            trasnformer2.transform(sourceXml2, cadenaOriginal);

            cadOrig = new String(baos.toByteArray(), StandardCharsets.UTF_8); // FIX//CadenaOriginal
            //crearSello(cadOrig);
            //crearCertificado();
            System.out.println("============= Datos =============");
            System.out.println("Encoding JVM: " + System.getProperty("file.encoding"));
            System.out.println("Cadena Origen: " + cadOrig);
            leerCfdi(tempFile);
            if (modificarXml(cadOrig, tempFile)) {
                valor = true;
            } else {
                valor = false;
            }//*/
            System.out.println("Probando4");
        } catch (Exception ex) {
            System.out.println("ErrorIngEgrem: " + ex.getMessage() + " | " + ex.getLocalizedMessage());
        } finally {
            ImagenesImpreso.borrar(tempFile);
        }
        return valor;
    }

    public boolean crearXMLCartaPorte() {
        System.out.println("***** crearXML carta porte *****");
        byte[] xml = null;
        File tempFile = null;
        String cadOrig = "";
        int totalMerc = 0;
        double totalPeso = 0.0;
        boolean valor = false;
        double subtot = 0.0, subtott = 0.0;
        double ivatotal = 0.0, ivatot = 0.0;
        List<RnGcCfdisLineasTbl> itemsEncDetalle = new ArrayList<>();
        for (RnGcCfdisLineasTbl prod : listaprod1) {
            itemsEncDetalle.add(prod);
        }
        for (RnGcCfdisLineasTbl prod : listaprod2) {
            itemsEncDetalle.add(prod);
        }
        for (RnGcCfdisLineasTbl prod : listaprod3) {
            itemsEncDetalle.add(prod);
        }

        try {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();

            Document doc = docBuilder.newDocument();
            Element rootElement = doc.createElement("cfdi:Comprobante");
            doc.appendChild(rootElement);
            Attr version = doc.createAttribute("Version");
            version.setValue("4.0");
            rootElement.setAttributeNode(version);
            if (cfdisId.getSerie() != null && !cfdisId.getSerie().isEmpty()) {
                Attr serie = doc.createAttribute("Serie");
                serie.setValue(cfdisId.getSerie());
                rootElement.setAttributeNode(serie);
            }
            if (cfdisId.getFolio() != null) {
                Attr folio = doc.createAttribute("Folio");
                folio.setValue(cfdisId.getFolio().toString());
                rootElement.setAttributeNode(folio);
            }
            Attr fecha = doc.createAttribute("Fecha");
            fecha.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cfdisId.getFechaExpedicion()));
            rootElement.setAttributeNode(fecha);
            Attr sello = doc.createAttribute("Sello");
            sello.setValue("");
            rootElement.setAttributeNode(sello);
            Attr nCertificado = doc.createAttribute("NoCertificado");
            nCertificado.setValue(cfdisId.getCertificados_Id().getNumeroCertificado());
            rootElement.setAttributeNode(nCertificado);
            Attr certificado = doc.createAttribute("Certificado");
            certificado.setValue("");
            rootElement.setAttributeNode(certificado);
            Attr moneda = doc.createAttribute("Moneda");
            moneda.setValue("XXX");
            rootElement.setAttributeNode(moneda);
            Attr comprobante = doc.createAttribute("TipoDeComprobante");
            comprobante.setValue("T");
            rootElement.setAttributeNode(comprobante);
            Attr lugar = doc.createAttribute("LugarExpedicion");
            lugar.setValue(mx.com.rocketnegocios.util.CodigoPostal.formatear(cfdisId.getLugarExpedicion()));
            rootElement.setAttributeNode(lugar);
            Attr xmlcfdi = doc.createAttribute("xmlns:cfdi");
            xmlcfdi.setValue("http://www.sat.gob.mx/cfd/4");
            rootElement.setAttributeNode(xmlcfdi);
            Attr xmlxsi = doc.createAttribute("xmlns:xsi");
            xmlxsi.setValue("http://www.w3.org/2001/XMLSchema-instance");
            rootElement.setAttributeNode(xmlxsi);
            Attr xsischema = doc.createAttribute("xsi:schemaLocation");
            xsischema.setValue("http://www.sat.gob.mx/cfd/4 http://www.sat.gob.mx/sitio_internet/cfd/4/cfdv40.xsd http://www.sat.gob.mx/CartaPorte31 http://www.sat.gob.mx/sitio_internet/cfd/CartaPorte/CartaPorte31.xsd");
            rootElement.setAttributeNode(xsischema);
            Attr cartaPortex = doc.createAttribute("xmlns:cartaporte31");
            cartaPortex.setValue("http://www.sat.gob.mx/CartaPorte31");
            rootElement.setAttributeNode(cartaPortex);
            Attr exportacion = doc.createAttribute("Exportacion");
            exportacion.setValue(cfdisId.getExportacionId().getClave());
            rootElement.setAttributeNode(exportacion);
            Attr subtotal = doc.createAttribute("SubTotal");
            subtotal.setValue("0");
            rootElement.setAttributeNode(subtotal);
            Attr total = doc.createAttribute("Total");
            total.setValue("0");
            rootElement.setAttributeNode(total);

            Element emisor = doc.createElement("cfdi:Emisor");
            rootElement.appendChild(emisor);
            // Atributos Emisor
            Attr rfcE = doc.createAttribute("Rfc");
            rfcE.setValue(cfdisId.getRfcEmisor());
            emisor.setAttributeNode(rfcE);
            Attr regimen = doc.createAttribute("RegimenFiscal");
            regimen.setValue(cfdisId.getClaveRegimenFiscal());
            emisor.setAttributeNode(regimen);
            Attr nombreE = doc.createAttribute("Nombre");
            nombreE.setValue(cfdisId.getNombreEmisor());
            emisor.setAttributeNode(nombreE);

            Element receptor = doc.createElement("cfdi:Receptor");
            rootElement.appendChild(receptor);
            // ATributos Receptor
            Attr rfcR = doc.createAttribute("Rfc");
            rfcR.setValue(cfdisId.getRfcEmisor());
            receptor.setAttributeNode(rfcR);
            Attr uso = doc.createAttribute("UsoCFDI");
            uso.setValue("S01");
            receptor.setAttributeNode(uso);
            Attr nombreR = doc.createAttribute("Nombre");
            nombreR.setValue(cfdisId.getNombreEmisor());
            receptor.setAttributeNode(nombreR);
            Attr regimenReceptor = doc.createAttribute("RegimenFiscalReceptor");
            regimenReceptor.setValue(cfdisId.getClaveRegimenFiscal());
            receptor.setAttributeNode(regimenReceptor);
            Attr domicilioReceptor = doc.createAttribute("DomicilioFiscalReceptor");
            domicilioReceptor.setValue(codigoPostalFiscalEmisor());
            receptor.setAttributeNode(domicilioReceptor);

            Element conceptos = doc.createElement("cfdi:Conceptos");
            rootElement.appendChild(conceptos);
            for (RnGcCfdisLineasTbl endDetalle : itemsEncDetalle) {
                Element concepto = doc.createElement("cfdi:Concepto");
                conceptos.appendChild(concepto);

                Attr claveProd = doc.createAttribute("ClaveProdServ");
                claveProd.setValue(endDetalle.getClaveProdServ());
                concepto.setAttributeNode(claveProd);
                Attr noIdenti = doc.createAttribute("NoIdentificacion");
                noIdenti.setValue(endDetalle.getNoIdentificacion());
                concepto.setAttributeNode(noIdenti);
                Attr cantidad = doc.createAttribute("Cantidad");
                cantidad.setValue(String.valueOf(endDetalle.getCantidad()));
                concepto.setAttributeNode(cantidad);
                Attr claveUnidad = doc.createAttribute("ClaveUnidad");
                claveUnidad.setValue(endDetalle.getClaveUnidad());
                concepto.setAttributeNode(claveUnidad);
                Attr unidad = doc.createAttribute("Unidad");
                unidad.setValue(endDetalle.getUnidad());
                concepto.setAttributeNode(unidad);
                Attr descripcion = doc.createAttribute("Descripcion");
                descripcion.setValue("Traslado de " + endDetalle.getDescripcion());
                concepto.setAttributeNode(descripcion);
                Attr valorUnitario = doc.createAttribute("ValorUnitario");
                valorUnitario.setValue("0");
                concepto.setAttributeNode(valorUnitario);
                Attr importe = doc.createAttribute("Importe");
                importe.setValue("0");
                concepto.setAttributeNode(importe);
                Attr objetoImp = doc.createAttribute("ObjetoImp");
                objetoImp.setValue("01");
                concepto.setAttributeNode(objetoImp);
            }

            Element complemento = doc.createElement("cfdi:Complemento");
            rootElement.appendChild(complemento);

            Element carta = doc.createElement("cartaporte31:CartaPorte");
            complemento.appendChild(carta);

            String uuidR = UUID.randomUUID().toString();
            uuidR = uuidR.toUpperCase();
            uuidR = "CCC" + uuidR.substring(3);

            Attr versi = doc.createAttribute("Version");
            versi.setNodeValue("3.1");
            carta.setAttributeNode(versi);
            Attr IdCCP = doc.createAttribute("IdCCP");
            IdCCP.setNodeValue(uuidR);
            carta.setAttributeNode(IdCCP);
            Attr transpor = doc.createAttribute("TranspInternac");
            transpor.setNodeValue(cartaPorte.getTransporteInter());
            carta.setAttributeNode(transpor);
            Attr totalDist = doc.createAttribute("TotalDistRec");
            totalDist.setNodeValue(cartaPorte.getTotalDistancia());
            carta.setAttributeNode(totalDist);

            Element ubicaciones = doc.createElement("cartaporte31:Ubicaciones");
            carta.appendChild(ubicaciones);

            Element ubicacion = doc.createElement("cartaporte31:Ubicacion");
            ubicaciones.appendChild(ubicacion);

            Attr tipoUbicacion = doc.createAttribute("TipoUbicacion");
            tipoUbicacion.setValue("Origen");
            ubicacion.setAttributeNode(tipoUbicacion);
            System.out.println("destinos: " + destinos);
            if (destinos.size() > 1) {
                Attr idUbicacion = doc.createAttribute("IDUbicacion");
                idUbicacion.setValue(destinos.get(0).getOrigen());
                ubicacion.setAttributeNode(idUbicacion);
            }
            Attr rfcRemitente = doc.createAttribute("RFCRemitenteDestinatario");
            rfcRemitente.setValue(cartaPorte.getRfcRemitente());
            ubicacion.setAttributeNode(rfcRemitente);
            Attr nombreRemitente = doc.createAttribute("NombreRemitenteDestinatario");
            nombreRemitente.setValue(cartaPorte.getNombreRemitente());
            ubicacion.setAttributeNode(nombreRemitente);
            Attr fechaSalida = doc.createAttribute("FechaHoraSalidaLlegada");
            fechaSalida.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(cartaPorte.getFechaSalida()));
            ubicacion.setAttributeNode(fechaSalida);
            System.out.println("FechaSalida(): " + cartaPorte.getFechaSalida());
            Element domicilioR = doc.createElement("cartaporte31:Domicilio");
            ubicacion.appendChild(domicilioR);

            Attr municipioR = doc.createAttribute("Municipio");
            municipioR.setValue(cartaPorte.getClaveMunicipio());
            domicilioR.setAttributeNode(municipioR);
            Attr estadoR = doc.createAttribute("Estado");
            estadoR.setValue(cartaPorte.getClaveEstado());
            domicilioR.setAttributeNode(estadoR);
            Attr paisR = doc.createAttribute("Pais");
            paisR.setValue(cartaPorte.getClavePais());
            domicilioR.setAttributeNode(paisR);
            Attr codigoPostalR = doc.createAttribute("CodigoPostal");
            codigoPostalR.setValue(String.valueOf(cartaPorte.getCodPostal()));
            domicilioR.setAttributeNode(codigoPostalR);
            Attr calleR = doc.createAttribute("Calle");
            calleR.setValue(cartaPorte.getCalle());
            domicilioR.setAttributeNode(calleR);
            Attr nExteriorR = doc.createAttribute("NumeroExterior");
            nExteriorR.setValue(cartaPorte.getNoExt());
            domicilioR.setAttributeNode(nExteriorR);
            Attr coloniaR = doc.createAttribute("Colonia");
            coloniaR.setValue(cartaPorte.getClaveColonia());
            domicilioR.setAttributeNode(coloniaR);

            for (RnGcCpOrigendestinoTbl od : destinos) {
                Element ubicacionD = doc.createElement("cartaporte31:Ubicacion");
                ubicaciones.appendChild(ubicacionD);
                if (destinos.size() > 1) {
                    Attr idUbicacionD = doc.createAttribute("IDUbicacion");
                    idUbicacionD.setValue(od.getDestino());
                    ubicacionD.setAttributeNode(idUbicacionD);
                }
                Attr tipoUbicacionD = doc.createAttribute("TipoUbicacion");
                tipoUbicacionD.setValue("Destino");
                ubicacionD.setAttributeNode(tipoUbicacionD);
                Attr rfcDestinatario = doc.createAttribute("RFCRemitenteDestinatario");
                rfcDestinatario.setValue(od.getRfcDestinatario());
                ubicacionD.setAttributeNode(rfcDestinatario);
                Attr nombreDestinatario = doc.createAttribute("NombreRemitenteDestinatario");
                nombreDestinatario.setValue(od.getNombreDestinatario());
                ubicacionD.setAttributeNode(nombreDestinatario);
                Attr fechaLlegada = doc.createAttribute("FechaHoraSalidaLlegada");
                fechaLlegada.setValue(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(od.getFechaLlegada()));
                ubicacionD.setAttributeNode(fechaLlegada);
                Attr distancia = doc.createAttribute("DistanciaRecorrida");
                distancia.setValue(String.valueOf(od.getDistancia()));
                ubicacionD.setAttributeNode(distancia);

                Element domicilioD = doc.createElement("cartaporte31:Domicilio");
                ubicacionD.appendChild(domicilioD);

                Attr municipioD = doc.createAttribute("Municipio");
                municipioD.setValue(od.getClaveMunicipio());
                domicilioD.setAttributeNode(municipioD);
                Attr estadoD = doc.createAttribute("Estado");
                estadoD.setValue(od.getClaveEstado());
                domicilioD.setAttributeNode(estadoD);
                Attr paisD = doc.createAttribute("Pais");
                paisD.setValue(od.getClavePais());
                domicilioD.setAttributeNode(paisD);
                Attr codigoPostalD = doc.createAttribute("CodigoPostal");
                codigoPostalD.setValue(String.valueOf(od.getCodPostal()));
                domicilioD.setAttributeNode(codigoPostalD);
                Attr calleD = doc.createAttribute("Calle");
                calleD.setValue(od.getCalle());
                domicilioD.setAttributeNode(calleD);
                Attr nExteriorD = doc.createAttribute("NumeroExterior");
                nExteriorD.setValue(od.getNoExt());
                domicilioD.setAttributeNode(nExteriorD);
                Attr coloniaD = doc.createAttribute("Colonia");
                coloniaD.setValue(od.getClaveColonia());
                domicilioD.setAttributeNode(coloniaD);
            }

            Element mercancias = doc.createElement("cartaporte31:Mercancias");
            carta.appendChild(mercancias);

            Attr pesoTotal = doc.createAttribute("PesoBrutoTotal");
            Attr unidadPeso = doc.createAttribute("UnidadPeso");
            unidadPeso.setValue("KGM");
            mercancias.setAttributeNode(unidadPeso);
            Attr numeroMercancias = doc.createAttribute("NumTotalMercancias");

            for (RnGcCfdisLineasTbl endDetalle : itemsEncDetalle) {
                Element mercancia = doc.createElement("cartaporte31:Mercancia");
                mercancias.appendChild(mercancia);
                System.out.print("Cantidad: " + endDetalle.getCantidad() + "  Peso " + endDetalle.getProductoId().getPeso());
                totalMerc++;
                totalPeso += endDetalle.getCantidad() * endDetalle.getProductoId().getPeso();

                Attr bienes = doc.createAttribute("BienesTransp");
                bienes.setValue(endDetalle.getProductoId().getClaveProductServ());
                mercancia.setAttributeNode(bienes);
                Attr cantidad = doc.createAttribute("Cantidad");
                cantidad.setValue(String.valueOf(endDetalle.getCantidad()));
                mercancia.setAttributeNode(cantidad);
                Attr claveUnidad = doc.createAttribute("ClaveUnidad");
                claveUnidad.setValue(endDetalle.getProductoId().getClaveUnidad());
                mercancia.setAttributeNode(claveUnidad);
                Attr unidad = doc.createAttribute("Unidad");
                unidad.setValue(endDetalle.getProductoId().getUnidad());
                mercancia.setAttributeNode(unidad);
                Attr descripcion = doc.createAttribute("Descripcion");
                descripcion.setValue(endDetalle.getProductoId().getDescripcion());
                mercancia.setAttributeNode(descripcion);
                Attr peso = doc.createAttribute("PesoEnKg");
                peso.setValue(new DecimalFormat("0.000").format((endDetalle.getCantidad() * endDetalle.getProductoId().getPeso())));
                mercancia.setAttributeNode(peso);
                CartaPorteXml.materialPeligroso(mercancia, endDetalle.getProductoId());
                if (destinos.size() > 1) {
                    Element cantidadTrans = doc.createElement("cartaporte31:CantidadTransporta");
                    mercancia.appendChild(cantidadTrans);

                    Attr cantidadT = doc.createAttribute("Cantidad");
                    cantidadT.setValue(String.valueOf(endDetalle.getCantidad()));
                    cantidadTrans.setAttributeNode(cantidadT);
                    Attr idDestino = doc.createAttribute("IDDestino");
                    Attr idOrigen = doc.createAttribute("IDOrigen");
                    if (endDetalle.getImpuesto4().equals("1")) {
                        idDestino.setValue(destinos.get(0).getDestino());
                        idOrigen.setValue(destinos.get(0).getOrigen());
                    }
                    if (endDetalle.getImpuesto4().equals("2")) {
                        idDestino.setValue(destinos.get(1).getDestino());
                        idOrigen.setValue(destinos.get(1).getOrigen());
                    }
                    if (endDetalle.getImpuesto4().equals("3")) {
                        idDestino.setValue(destinos.get(2).getDestino());
                        idOrigen.setValue(destinos.get(2).getOrigen());
                    }
                    cantidadTrans.setAttributeNode(idDestino);
                    cantidadTrans.setAttributeNode(idOrigen);

                }
            }
            pesoTotal.setValue(new DecimalFormat("0.000").format((totalPeso)));
            mercancias.setAttributeNode(pesoTotal);
            numeroMercancias.setValue(String.valueOf(totalMerc));
            mercancias.setAttributeNode(numeroMercancias);

            Element auto = doc.createElement("cartaporte31:Autotransporte");
            mercancias.appendChild(auto);

            Attr permiso = doc.createAttribute("PermSCT");
            permiso.setValue(cartaPorte.getUnidadId().getTipoPermisoId().getClave());
            auto.setAttributeNode(permiso);
            Attr numeroPer = doc.createAttribute("NumPermisoSCT");
            numeroPer.setValue(cartaPorte.getUnidadId().getNumeroPermiso());
            auto.setAttributeNode(numeroPer);

            Element identificacion = doc.createElement("cartaporte31:IdentificacionVehicular");
            auto.appendChild(identificacion);

            Attr configuracion = doc.createAttribute("ConfigVehicular");
            configuracion.setValue(cartaPorte.getUnidadId().getConfigVehiculoId().getClave());
            identificacion.setAttributeNode(configuracion);
            Attr pesoVehicular = doc.createAttribute("PesoBrutoVehicular");
            pesoVehicular.setValue(MercanciaCartaPorte.pesoBrutoVehicular(cartaPorte.getUnidadId().getPesoVehicular(), totalPeso));
            identificacion.setAttributeNode(pesoVehicular);
            Attr placa = doc.createAttribute("PlacaVM");
            placa.setValue(cartaPorte.getUnidadId().getPlacas());
            identificacion.setAttributeNode(placa);
            Attr modelo = doc.createAttribute("AnioModeloVM");
            modelo.setValue(String.valueOf(cartaPorte.getUnidadId().getAnio()));
            identificacion.setAttributeNode(modelo);

            CartaPorteXml.seguros(auto, cartaPorte.getUnidadId().getSeguroId(), MercanciaCartaPorte.hayMaterialPeligroso(itemsEncDetalle));
            CartaPorteXml.remolques(auto, cartaPorte.getUnidadId());
            CartaPorteXml.figuras(carta, cartaPorte.getConductorId(), cartaPorte.getUnidadId());

            cfdisId.setSubtotal(subtot);
            cfdisId.setIvaTotal(ivatotal);
            cfdisId.setImporte(subtot + ivatotal);
            datosDeTraslado();

            File xslt = new File(FacesContext.getCurrentInstance().getExternalContext().getRealPath("/resources/Archivos/cadenaoriginal_4_0_ccp_3_1.xslt"));
            tempFile = ImagenesImpreso.temporal(".xml");

            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            DOMSource domSource = new DOMSource(doc);
            StreamResult streamResult = new StreamResult(tempFile);
            transformer.transform(domSource, streamResult);

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            StreamResult cadenaOriginal = new StreamResult(bos);

            StreamSource sourceXML = new StreamSource(tempFile);
            StreamSource sourceXSL = new StreamSource(xslt);

            TransformerFactory tFactory = TransformerFactory.newInstance();
            Transformer transformer2 = tFactory.newTransformer(sourceXSL);
            transformer2.transform(sourceXML, cadenaOriginal);

            cadOrig = bos.toString();
            System.out.println("cadOrig: " + cadOrig);

            leerCfdi(tempFile);

            valor = modificarXml(cadOrig, tempFile);

            return valor;

        } catch (Exception ex) {
            System.out.println("Error crearXML cartaPorte: " + ex.getLocalizedMessage());
            ex.printStackTrace();

            return valor;
        } finally {
            ImagenesImpreso.borrar(tempFile);
        }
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

    // CTR-08.4: criterio único por ObjetoImp para conceptos y totales (matriz del SAT: CFDI40172, CFDI140226 y CFDI140227).
    // 02 declara todo; 06, 07 y 08 solo retención de ISR; 07 además IEPS. Las demás claves no llevan nodo Impuestos.
    private static boolean declaraImpuestoEnConcepto(String objClave, String tipoImpuesto, String impuesto) {
        if ("02".equals(objClave)) {
            return true;
        }
        if ("Retención".equals(tipoImpuesto) && "001".equals(impuesto)
                && ("06".equals(objClave) || "07".equals(objClave) || "08".equals(objClave))) {
            return true;
        }
        return "07".equals(objClave) && "003".equals(impuesto);
    }

    // CTR-08.3: el Traslado de IVA del comprobante solo suma lo que declaran los conceptos.
    private boolean declaraIvaEnConcepto(RnGcCfdisLineasTbl linea) {
        return declaraImpuestoEnConcepto(objetoImpDeLinea(linea), "Traslado", "002");
    }

    /**
     * E4: los campos de impuesto del concepto (tipo, impuesto, factor, tasa e importe) solo son
     * obligatorios si el ObjetoImp del producto declara impuestos en el XML, con la misma regla que
     * {@link #declaraImpuestoEnConcepto}: 02 declara todo y 06, 07 y 08 una parte. Con 01, 03, 04 y 05
     * el concepto no lleva nodo Impuestos y los campos se deshabilitan. Sin ObjetoImp vale 02.
     */
    public boolean declaraImpuestos(RnGcProductserviciosTbl producto) {
        return objetoDeclaraImpuestos(producto == null || producto.getObjetoImpId() == null
                ? null : producto.getObjetoImpId().getClave());
    }

    static boolean objetoDeclaraImpuestos(String claveObjetoImp) {
        String c = claveObjetoImp == null ? "02" : claveObjetoImp.trim();
        return "02".equals(c) || "06".equals(c) || "07".equals(c) || "08".equals(c);
    }

    /** Conceptos para el PDF: cada uno solo con los impuestos que lleva el XML ({@link #declaraImpuestoEnConcepto}). */
    static List<RnGcCfdisLineasTbl> lineasParaImpreso(List<RnGcCfdisLineasTbl> lineas) {
        List<RnGcCfdisLineasTbl> impresas = new ArrayList<>();
        for (RnGcCfdisLineasTbl linea : lineas) {
            impresas.add(lineaParaImpreso(linea));
        }
        return impresas;
    }

    /** Copia de un concepto para el PDF. Sin impuesto no hay tasa: en la entidad es 0 y se imprimiría «0.0». */
    public static class LineaImpresa extends RnGcCfdisLineasTbl {

        @Override
        public Double getTipoTasa() {
            return getImpuesto() == null ? null : super.getTipoTasa();
        }
    }

    private static RnGcCfdisLineasTbl lineaParaImpreso(RnGcCfdisLineasTbl linea) {
        String objeto = objetoImpDeLinea(linea);
        RnGcCfdisLineasTbl copia = new LineaImpresa(); // no se cambia la línea: es la que se guarda
        copia.setClaveProdServ(linea.getClaveProdServ());
        copia.setNoIdentificacion(linea.getNoIdentificacion());
        copia.setCantidad(linea.getCantidad());
        copia.setClaveUnidad(linea.getClaveUnidad());
        copia.setUnidad(linea.getUnidad());
        copia.setDescripcion(linea.getDescripcion());
        copia.setValorUnit(linea.getValorUnit());
        copia.setImporte(linea.getImporte());
        copia.setBase(linea.getBase());
        copia.setDescuento(linea.getDescuento());
        copia.setNoPedimento(Pedimento.normalizar(linea.getNoPedimento())); // el mismo que lleva el XML
        copia.setNoCuentaPredial(linea.getNoCuentaPredial());
        if (declaraImpuestoEnConcepto(objeto, linea.getTipoImpuesto(), linea.getImpuesto())) {
            copia.setTipoImpuesto(linea.getTipoImpuesto());
            copia.setImpuesto(linea.getImpuesto());
            copia.setTipoFactor(linea.getTipoFactor());
            copia.setTipoTasa(linea.getTipoTasa());
            copia.setImporteimpuesto(linea.getImporteimpuesto());
        }
        if (declaraImpuestoEnConcepto(objeto, linea.getTipoImpuesto2(), linea.getImpuesto2())) {
            copia.setTipoImpuesto2(linea.getTipoImpuesto2());
            copia.setImpuesto2(linea.getImpuesto2());
            copia.setTipoFactor2(linea.getTipoFactor2());
            copia.setTipoTasa2(linea.getTipoTasa2());
            copia.setImporteImpuesto2(linea.getImporteImpuesto2());
        }
        if (declaraImpuestoEnConcepto(objeto, linea.getTipoImpuesto3(), linea.getImpuesto3())) {
            copia.setTipoImpuesto3(linea.getTipoImpuesto3());
            copia.setImpuesto3(linea.getImpuesto3());
            copia.setTipoFactor3(linea.getTipoFactor3());
            copia.setTipoTasa3(linea.getTipoTasa3());
            copia.setImporteImpuesto3(linea.getImporteImpuesto3());
        }
        if (declaraImpuestoEnConcepto(objeto, linea.getTipoImpuesto4(), linea.getImpuesto4())) {
            copia.setTipoImpuesto4(linea.getTipoImpuesto4());
            copia.setImpuesto4(linea.getImpuesto4());
            copia.setTipoFactor4(linea.getTipoFactor4());
            copia.setTipoTasa4(linea.getTipoTasa4());
            copia.setImporteImpuesto4(linea.getImporteImpuesto4());
        }
        return copia;
    }

    private static String objetoImpDeLinea(RnGcCfdisLineasTbl linea) {
        if (linea.getProductoId() == null || linea.getProductoId().getObjetoImpId() == null) {
            return "02";
        }
        return linea.getProductoId().getObjetoImpId().getClave();
    }

    // CTR-08.4: con 06, 07 u 08 puede quedar un nodo sin hijos, y el XSD no acepta Traslados ni Retenciones vacíos.
    private void quitarImpuestosVacios(Element concepto, Element impuestos) {
        NodeList hijos = impuestos.getChildNodes();
        for (int i = hijos.getLength() - 1; i >= 0; i--) {
            if (!hijos.item(i).hasChildNodes()) {
                impuestos.removeChild(hijos.item(i));
            }
        }
        if (!impuestos.hasChildNodes()) {
            concepto.removeChild(impuestos);
        }
    }

    // CTR-08.4: el IEPS cuenta en TotalImpuestosTrasladados, así que necesita su Traslado por TipoFactor y TasaOCuota (CFDI40205).
    private void agregarTrasladosIeps(Document doc, Element traslados) {
        Map<String, double[]> grupos = new LinkedHashMap<>();
        for (RnGcCfdisLineasTbl linea : cfdisLineas) {
            acumularIeps(grupos, linea, linea.getTipoImpuesto(), linea.getImpuesto(), linea.getTipoFactor(), linea.getTipoTasa(), linea.getImporteimpuesto());
            acumularIeps(grupos, linea, linea.getTipoImpuesto2(), linea.getImpuesto2(), linea.getTipoFactor2(), linea.getTipoTasa2(), linea.getImporteImpuesto2());
            acumularIeps(grupos, linea, linea.getTipoImpuesto3(), linea.getImpuesto3(), linea.getTipoFactor3(), linea.getTipoTasa3(), linea.getImporteImpuesto3());
            acumularIeps(grupos, linea, linea.getTipoImpuesto4(), linea.getImpuesto4(), linea.getTipoFactor4(), linea.getTipoTasa4(), linea.getImporteImpuesto4());
        }
        for (Map.Entry<String, double[]> grupo : grupos.entrySet()) {
            String[] llave = grupo.getKey().split("\\|");
            Element traslado = doc.createElement("cfdi:Traslado");
            traslados.appendChild(traslado);
            traslado.setAttribute("Base", new DecimalFormat("0.00").format(grupo.getValue()[0]));
            traslado.setAttribute("Impuesto", "003");
            traslado.setAttribute("TipoFactor", llave[0]);
            traslado.setAttribute("TasaOCuota", llave[1]);
            traslado.setAttribute("Importe", new DecimalFormat("0.00").format(grupo.getValue()[1]));
        }
    }

    private void acumularIeps(Map<String, double[]> grupos, RnGcCfdisLineasTbl linea, String tipoImpuesto, String impuesto, String tipoFactor, Double tasa, Double importe) {
        // Exento no lleva TasaOCuota ni Importe, y no suma a TotalImpuestosTrasladados.
        if (!esTrasladoIeps(tipoImpuesto, impuesto) || "Exento".equals(tipoFactor)
                || !declaraImpuestoEnConcepto(objetoImpDeLinea(linea), tipoImpuesto, impuesto)) {
            return;
        }
        // Mismo formato de TasaOCuota que el Traslado del concepto, para que agrupen igual.
        String tasaOCuota = "0" + new DecimalFormat(".000000").format(tasa > 1.0 ? tasa / 100 : tasa);
        double[] acumulado = grupos.computeIfAbsent(tipoFactor + "|" + tasaOCuota, k -> new double[2]);
        acumulado[0] += linea.getBase();
        acumulado[1] += importe;
    }

    // CTR-08.5: la BD guarda 4 y el catálogo c_TipoRelacion usa 04.
    private String tipoRelacionSat(String tipoRelacion) {
        return tipoRelacion.length() > 1 ? tipoRelacion : "0" + tipoRelacion;
    }

    private boolean trasladaIvaConTasa(RnGcCfdisLineasTbl linea, double tasaPorcentaje) {
        return esTrasladoIvaConTasa(linea.getTipoImpuesto(), linea.getImpuesto(), linea.getTipoFactor(), linea.getTipoTasa(), tasaPorcentaje)
                || esTrasladoIvaConTasa(linea.getTipoImpuesto2(), linea.getImpuesto2(), linea.getTipoFactor2(), linea.getTipoTasa2(), tasaPorcentaje)
                || esTrasladoIvaConTasa(linea.getTipoImpuesto3(), linea.getImpuesto3(), linea.getTipoFactor3(), linea.getTipoTasa3(), tasaPorcentaje)
                || esTrasladoIvaConTasa(linea.getTipoImpuesto4(), linea.getImpuesto4(), linea.getTipoFactor4(), linea.getTipoTasa4(), tasaPorcentaje);
    }

    private boolean esTrasladoIvaConTasa(String tipoImpuesto, String impuesto, String tipoFactor, Double tasa, double tasaPorcentaje) {
        return "Traslado".equals(tipoImpuesto) && "002".equals(impuesto) && "Tasa".equals(tipoFactor)
                && tasa != null && (tasa == tasaPorcentaje || tasa == tasaPorcentaje / 100);
    }

    public Double iva16() {
        Double iva16 = 0.0;
        baseT16 = 0.0;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (!declaraIvaEnConcepto(cfdisLineas.get(i))) {
                continue;
            }
            if (trasladaIvaConTasa(cfdisLineas.get(i), 16.0)) {
                baseT16 += cfdisLineas.get(i).getBase();
            }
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
        baseT0 = 0.0;
        Double iva0 = 0.0;
        boolean valor = false;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (!declaraIvaEnConcepto(cfdisLineas.get(i))) {
                continue;
            }
            if (trasladaIvaConTasa(cfdisLineas.get(i), 0.0)) {
                baseT0 += cfdisLineas.get(i).getBase();
            }
            if (cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa() == 0.0) {
                if (cfdisLineas.get(i).getTipoImpuesto() != null && cfdisLineas.get(i).getTipoImpuesto().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto() != null && cfdisLineas.get(i).getImpuesto().equals("002")
                        && cfdisLineas.get(i).getTipoFactor() != null && cfdisLineas.get(i).getTipoFactor().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa() != null && cfdisLineas.get(i).getTipoTasa().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteimpuesto();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2() == 0.0) {
                if (cfdisLineas.get(i).getTipoImpuesto2() != null && cfdisLineas.get(i).getTipoImpuesto2().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto2() != null && cfdisLineas.get(i).getImpuesto2().equals("002")
                        && cfdisLineas.get(i).getTipoFactor2() != null && cfdisLineas.get(i).getTipoFactor2().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa2() != null && cfdisLineas.get(i).getTipoTasa2().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto2();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3() == 0.0) {
                if (cfdisLineas.get(i).getTipoImpuesto3() != null && cfdisLineas.get(i).getTipoImpuesto3().equals("Traslado")
                        && cfdisLineas.get(i).getImpuesto3() != null && cfdisLineas.get(i).getImpuesto3().equals("002")
                        && cfdisLineas.get(i).getTipoFactor3() != null && cfdisLineas.get(i).getTipoFactor3().equals("Tasa")
                        && cfdisLineas.get(i).getTipoTasa3() != null && cfdisLineas.get(i).getTipoTasa3().equals(0.0)) {
                    iva0 += cfdisLineas.get(i).getImporteImpuesto3();
                    valor = true;
                }
            }
            if (cfdisLineas.get(i).getTipoTasa4() != null && cfdisLineas.get(i).getTipoTasa4() == 0.0) {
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
        baseT8 = 0.0;
        for (int i = 0; i < cfdisLineas.size(); i++) {
            if (!declaraIvaEnConcepto(cfdisLineas.get(i))) {
                continue;
            }
            if (trasladaIvaConTasa(cfdisLineas.get(i), 8.0)) {
                baseT8 += cfdisLineas.get(i).getBase();
            }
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
        mostrarLocalesDe(selectedLinea);
        impLocales = new RnGcImpuestosLocalesTbl();
        impLocales2 = new RnGcImpuestosLocalesTbl();
        impuestosCfdis = new RnGcImpuestosCfdisTbl();
    }

    private void mostrarLocalesDe(RnGcCfdisLineasTbl concepto) {
        listaImpuestosCfdisXLinea = new ArrayList<>();
        for (RnGcImpuestosCfdisTbl local : getListaImpuestosCfdis()) {
            if (concepto != null && concepto.equals(local.getCfdisLineasId())) {
                listaImpuestosCfdisXLinea.add(local);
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

    /** Cantidad con hasta seis decimales (Anexo 20), sin ceros de más. */
    static String cantidadSat(double cantidad) {
        BigDecimal valor = BigDecimal.valueOf(cantidad).setScale(6, java.math.RoundingMode.HALF_UP).stripTrailingZeros();
        return valor.toPlainString();
    }

    /** ValorUnitario con dos a seis decimales (Anexo 20): por él se multiplica la cantidad para dar el importe. */
    static String valorUnitarioSat(double valorUnitario) {
        BigDecimal valor = BigDecimal.valueOf(valorUnitario).setScale(6, java.math.RoundingMode.HALF_UP).stripTrailingZeros();
        return (valor.scale() < 2 ? valor.setScale(2) : valor).toPlainString();
    }

    static String tasaLocalEnPorcentaje(Double tasaCuota) {
        return RnGcImpuestosLocalesTbl.tasaEnPorcentaje(tasaCuota);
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
        impuestosCfdis.ligarA(impuestosCfdis.getCfdisLineasId());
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
        if (cfdisId.getPersonaId() != null && cfdisId.getClaveRegimenFiscal() != null && cfdisId.getTipoComprobante() != null
                && cfdisId.getUsoCfdi() != null && cfdisId.getExportacionId() != null && cfdisId.getCertificados_Id() != null
                && cfdisId.getMoneda() != null && cfdisId.getMetodoPago() != null && cfdisId.getFormaPago() != null
                && (isFacturaGlobal() || cfdisId.getCondicionPago() != null && !cfdisId.getCondicionPago().isEmpty())) {
            if (cfdisId.getRfcReceptor() == null || cfdisId.getRfcReceptor().isEmpty()) {
                cfdisId.setRfcReceptor(cfdisId.getPersonaId().getRfc());
                cfdisId.setNombreReceptor(cfdisId.getPersonaId().getNombre().toUpperCase());
            }
            if (cfdisId.getImporte() == null) {
                cfdisId.setImporte(0.0);
                cfdisId.setImporteLetra("-");
                cfdisId.setSaldoPagado(0.0);
                cfdisId.setSaldoInsoluto(0.0);
                cfdisId.setSaldoPagar(0.0);
                cfdisId.setCantidadPagada(0.0);
            }

            cfdisId.setCreadoPor(usuarioFirmado.obtenerIdUsuario());
            cfdisId.setFechaCreacion(new Date());
            cfdisId.setUltimaActualizacionPor(usuarioFirmado.obtenerIdUsuario());
            cfdisId.setUltimaFechaActualizacion(new Date());
            cfdisId.setEstatus("Guardado");
            try {
                cfdisId = cfdisFacade.refreshFromDB(cfdisId);
                for (int i = 0; i < cfdisLineas.size(); i++) {
                    cfdisLineas.get(i).setCfdisId(cfdisId);
                    cfdisLineas.get(i).setFechaCreacion(new Date());
                    cfdisLineas.get(i).setUltimaFechaActualizacion(new Date());
                    // con su id: si se vuelve a guardar tras un fallo, el concepto no se repite
                    guardarConcepto(i);
                }
                lineasCfdisFacade.quitarEliminados(cfdisId, cfdisLineas);
                guardarImpuestosLocales();
                guardarRelacionados();
                guardarComplemento();
            } catch (RuntimeException ex) {
                Logger.getLogger(FacturarController.class.getName()).log(Level.SEVERE, "No se pudo guardar la factura sin timbrar", ex);
                JsfUtil.addErrorMessage("No se guardó completa la factura. La captura se conserva: revise los datos y vuelva a guardarla.");
                return;
            }
            System.out.println("cfdi guardado: " + cfdisId + " de: " + cfdisId.getNombreReceptor());;
            JsfUtil.addSuccessMessage("CFDI guardado correctamente");
            recuperarComplemento(null);
            personas = null;
            cfdisId = null;
            cfdisLineas = new ArrayList<>(); // en null, el concepto de la siguiente factura no se agregaba
            itemsFactura = null;
            listaCfdisRelacionados = null;
            listaImpuestosCfdis = new ArrayList<>();
            listaImpuestosCfdisXLinea = new ArrayList<>();
        } else {
            JsfUtil.addErrorMessage("No se guardó: faltan datos del receptor o de la factura (incluida la condición de pago).");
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
        mostrarLocalesDe(selected);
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
        System.out.println("StrEm: " + new String(array));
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

    public String parseDate(Date fecha1, String formato) {
        return new SimpleDateFormat(formato).format(fecha1);
    }

    public void listaPPDS() {
        cfdiRelacionado.setCantidadPagada(cfdiRelacionado.getSaldoPagar());
        cfdiRelacionado.setSaldoPagar(0.0);
        cfdiRelacionado = new RnGcCfdisTbl();
        System.out.println("inicializarSaldo: " + cfdiRelacionado.getSaldoPagar());
    }

    public boolean filterByFecha(Object value, Object filter, Locale locale) {
        String filterText = (filter == null) ? null : filter.toString().trim();
        if (filterText == null || filterText.isEmpty()) {
            return true;
        }
        if (value == null) {
            return false;
        }

        System.out.println("value: " + value);
        DateFormat df = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        Date filterDate = (Date) value;
        Date dateFrom;
        Date dateTo;

        try {
            String fromPart = filterText.substring(0, filterText.indexOf("-"));
            String toPart = filterText.substring(filterText.indexOf("-") + 1);
            dateFrom = fromPart.isEmpty() ? null : df.parse(fromPart);
            dateTo = toPart.isEmpty() ? null : df.parse(toPart);
        } catch (ParseException ex) {
            Logger.getLogger(RnGcCfdisTblController.class.getName()).log(Level.SEVERE, null, ex);
            return false;
        }

        return (dateFrom == null || filterDate.after(dateFrom)) && (dateTo == null || filterDate.before(dateTo));
    }

    public double calcularImportePagado() {
        Double total = 0.0;
        DecimalFormat format = new DecimalFormat("#.##");
        if (listaCfdis != null) {
            for (RnGcCfdisTbl cfdi : listaCfdis) {
                if (cfdi.getSaldoPagado() != null) {
                    total = total + cfdi.getSaldoPagado();
                }
            }
        }
        return Double.valueOf(format.format(total));
    }

    public double calcularSaldoAnterior() {
        Double total = 0.0;
        DecimalFormat format = new DecimalFormat("#.##");
        if (listaCfdis != null) {
            for (RnGcCfdisTbl cfdi : listaCfdis) {
                if (cfdi.getSaldoPagado() != null) {
                    total = total + cfdi.getCantidadPagada() + cfdi.getSaldoInsoluto();
                }
            }
        }
        return Double.valueOf(format.format(total));
    }

    public double calcularSaldoAPagar() {
        Double total = 0.0;
        DecimalFormat format = new DecimalFormat("#.##");
        if (listaCfdis != null) {
            for (RnGcCfdisTbl cfdi : listaCfdis) {
                if (cfdi.getSaldoPagado() != null) {
                    total = total + cfdi.getCantidadPagada();
                }
            }
        }
        return Double.valueOf(format.format(total));
    }

    public double calcularSaldoInsoluto2() {
        Double total = 0.0;
        DecimalFormat format = new DecimalFormat("#.##");
        if (listaCfdis != null) {
            for (RnGcCfdisTbl cfdi : listaCfdis) {
                if (cfdi.getSaldoPagado() != null) {
                    total = total + cfdi.getSaldoInsoluto();
                }
            }
        }
        return Double.valueOf(format.format(total));
    }

    public RnGcPersonasTbl buscarPersona(RnGcCfdisTbl cfdi) {
        System.out.println("cfdi: " + cfdi);
        if (cfdi != null) {
            this.personas = RfcGenerico.es(cfdi.getRfcReceptor()) && cfdi.getPersonaId() != null
                    ? cfdi.getPersonaId() // varios clientes comparten el RFC genérico
                    : personasFacade.obtenerporRfcCreadoPor(cfdi.getRfcReceptor(), usuarioFirmado.obtenerIdUsuario());
        } else {
            JsfUtil.addErrorMessage("No se ha escogido un CFDI");
        }
        System.out.println("buscarPersona: " + this.personas);
        return this.personas;
    }

    public RnGcFormaspagosTbl obtenerFormPago(String formaPago) {
        System.out.println("formaPago: " + cfdisId.getFormaPagoP() + " | " + formaPago);
        this.formaPago = formaPagoFacade.obtenerFormaPagoXClave(formaPago);
        System.out.println("formaPago2: " + this.formaPago);
        return this.formaPago;
    }

    public void limpiarCampos() {
        System.out.println("datos: " + personas + " | " + cfdisId + " | " + cfdisLineas + " | " + itemsFactura + " | " + listaCfdis + " | " + formaPago);
        personas = new RnGcPersonasTbl();
        cfdisId = new RnGcCfdisTbl();
        cfdisLineas = new ArrayList<>();
        itemsFactura = new ArrayList<>();
        listaCfdis = new ArrayList<>();
        listaCfdisRelacionados = new ArrayList<>();
        listaImpuestosCfdis = new ArrayList<>();
        listaImpuestosCfdisXLinea = new ArrayList<>();
        formaPago = new RnGcFormaspagosTbl();
    }

    public void eliminarRelacionadoComplemento() {
        System.out.println("eliminarRelacionadoComplemento: " + deleteSeleccionado);
        for (RnGcCfdisTbl cfdi : deleteSeleccionado) {
            listaCfdis.remove(cfdi);
        }
        deleteSeleccionado = new ArrayList<>();
        System.out.println("eliminarRelacionadoComplemento: " + deleteSeleccionado);
    }

    public void datosComplemento() {
        cfdisId.setFechaPago(new Date());
        cfdisId.setMonedaP("MXN");
        System.out.println("fecha: " + cfdisId.getFechaPago());
    }

    public void buscarFacturasXCliente() {
        if (personas2 != null) {
            RnGcUsuariosTbl user = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            facturasEncontradas = cfdisFacade.obtenerXRFCReceptorGuardado(personas2.getRfc(), user.getId());
            facturasFiltradas = null;
        }
        personas2 = null;
    }

    /**
     * El emisor es el de la cuenta al facturar, no el que tenía la plantilla o la guardada: el nombre debe ser
     * el que el SAT tiene registrado para ese RFC (CFDI40139) y la cuenta pudo corregirlo después.
     */
    static void emisorDeLaCuenta(RnGcCfdisTbl cfdi, RnGcUsuariosTbl cuenta) {
        cfdi.setRfcEmisor(cuenta.getRfc());
        cfdi.setNombreEmisor(cuenta.getNombreCompleto());
    }

    public void agregarCFDI() {
        cfdisId = cfdiRelacionado;
        emisorDeLaCuenta(cfdisId, usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()));
        RnGcFolioserieTbl registrado = TimbradoUtil.primerFolio(
                obtenerFolioPorUsuarioSerieYCertificado(cfdisId.getSerie(), cfdisId.getCertificados_Id()));
        if (registrado != null) { // sin folio registrado conserva el que tenía guardado
            cfdisId.setFolio(registrado.getFolio());
        }
        cfdisId.setFechaExpedicion(new Date());
        System.out.println("CertificadoId: " + cfdisId.getCertificados_Id().getId());
        RnGcComplementos complemento = complementoDe(cfdisId);
        recuperarComplemento(complemento);
        if (complemento != null) {
            complementoE = complemento; // al volver a guardar se actualiza el mismo registro
        }
        personas = cfdisId.getPersonaId();
        rfcDelUso = personas == null ? null : personas.getRfc(); // «Editar» conserva el uso que ya traía
        cfdisLineas = lineasCfdisFacade.obtenerCfdisLineas(cfdisId);
        String formaPagoGuardada = cfdisId.getFormaPago();
        elegirFormaPago();
        if ("PUE".equals(cfdisId.getMetodoPago())) { // al cambiar de método se vacía; aquí no cambió
            cfdisId.setFormaPago(formaPagoGuardada);
        }
        cfdiRelacionado = null;
        facturasEncontradas = null;
        facturasFiltradas = null;
        listaImpuestosCfdis = impCfdisFacade.deCfdi(cfdisId);
        listaImpuestosCfdisXLinea = new ArrayList<>();
        listaCfdisRelacionados = relacionadosDe(cfdisId);
        if (cfdisId.getTipoRelacion() != null && !cfdisId.getTipoRelacion().isEmpty() && listaCfdisRelacionados.isEmpty()) {
            JsfUtil.addErrorMessage("La factura tiene tipo de relación " + tipoRelacionSat(cfdisId.getTipoRelacion())
                    + ", pero no sus CFDI relacionados: agréguelos en «Datos de la Factura».");
        }
    }

    public void buscarFacturasXClientePlantilla() {
        if (personas2 != null) {
            RnGcUsuariosTbl user = usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario());
            facturasEncontradas = cfdisFacade.obtenerXRFCReceptorPlantilla(personas2.getRfc(), user.getId());
            facturasFiltradas = null;
        }
        personas2 = null;
    }

    public void agregarCFDIPlantilla() {
        System.out.println("Entro a agregar Plantilla: ");
        System.out.println("CFDI RELACIONADO: " + cfdiRelacionado.getId() + " || " + cfdiRelacionado.getImporteLetra());
        cfdisId = new RnGcCfdisTbl();
        emisorDeLaCuenta(cfdisId, usuariosFacade.obtenerUsuarioPorId(usuarioFirmado.obtenerIdUsuario()));
        cfdisId.setCertificados_Id(cfdiRelacionado.getCertificados_Id());
        cfdisId.setClaveRegimenFiscal(cfdiRelacionado.getClaveRegimenFiscal());
        cfdisId.setCondicionPago(cfdiRelacionado.getCondicionPago());
        cfdisId.setCreadoPor(cfdiRelacionado.getCreadoPor());
        cfdisId.setExportacionId(cfdiRelacionado.getExportacionId());
        cfdisId.setFormaPago(cfdiRelacionado.getFormaPago());
        cfdisId.setLugarExpedicion(cfdiRelacionado.getLugarExpedicion());
        cfdisId.setMetodoPago(cfdiRelacionado.getMetodoPago());
        cfdisId.setMoneda(cfdiRelacionado.getMoneda());
        cfdisId.setNombreReceptor(cfdiRelacionado.getNombreReceptor());
        cfdisId.setPersonaId(cfdiRelacionado.getPersonaId());
        cfdisId.setRfcReceptor(cfdiRelacionado.getRfcReceptor());
        cfdisId.setSerie(cfdiRelacionado.getSerie());

        recuperarComplemento(complementoDe(cfdiRelacionado));

        //cfdisId.setFolio(obtenerFolioPorUsuarioSerieCert(cfdisId.getSerie(),cfdisId.getCertificados_Id()).get(0).getFolio());
        List<RnGcFolioserieTbl> listaFolioss = obtenerFolioPorUsuarioSerieCert(cfdisId.getSerie(), cfdisId.getCertificados_Id());
        // Verifica si la lista devuelta no es nula y no está vacía
        if (listaFolioss != null && !listaFolioss.isEmpty()) {
            // Obtiene el primer elemento de la lista y establece su folio en cfdisId
            cfdisId.setFolio(listaFolioss.get(0).getFolio());
        }
        cfdisId.setTipoCambio(cfdiRelacionado.getTipoCambio());
        cfdisId.setTipoComprobante(cfdiRelacionado.getTipoComprobante());
        cfdisId.setUltimaActualizacionPor(cfdiRelacionado.getUltimaActualizacionPor());
        cfdisId.setUsoCfdi(cfdiRelacionado.getUsoCfdi());
        personas = cfdiRelacionado.getPersonaId();
        rfcDelUso = personas == null ? null : personas.getRfc(); // «Editar» conserva el uso que ya traía

        System.out.println("Termino de agregar el cdfi relacionado a cfdi id: ");
        List<RnGcCfdisLineasTbl> listaLineas = lineasCfdisFacade.obtenerCfdisLineas(cfdiRelacionado);
        System.out.println("lineas: " + listaLineas);
        cfdisLineas = new ArrayList<>();
        for (int i = 0, tamaño = listaLineas.size(); i < tamaño; i++) {
            RnGcCfdisLineasTbl linea = new RnGcCfdisLineasTbl();
            linea.setId((int) (Math.random() * 999999999));
            linea.setClaveProdServ(listaLineas.get(i).getClaveProdServ());
            linea.setNoIdentificacion(listaLineas.get(i).getNoIdentificacion());
            linea.setCantidad(listaLineas.get(i).getCantidad());
            linea.setClaveUnidad(listaLineas.get(i).getClaveUnidad());
            linea.setUnidad(listaLineas.get(i).getUnidad());
            linea.setDescripcion(listaLineas.get(i).getDescripcion());
            linea.setValorUnit(listaLineas.get(i).getValorUnit());
            linea.setImporte(listaLineas.get(i).getImporte());
            linea.setBase(listaLineas.get(i).getBase());
            linea.setDescuento(listaLineas.get(i).getDescuento());
            linea.setTipoImpuesto(listaLineas.get(i).getTipoImpuesto());
            linea.setImpuesto(listaLineas.get(i).getImpuesto());
            linea.setTipoFactor(listaLineas.get(i).getTipoFactor());
            linea.setTipoTasa(listaLineas.get(i).getTipoTasa());
            linea.setTipoImpuesto2(listaLineas.get(i).getTipoImpuesto2());
            linea.setImpuesto2(listaLineas.get(i).getImpuesto2());
            linea.setTipoFactor2(listaLineas.get(i).getTipoFactor2());
            linea.setTipoTasa2(listaLineas.get(i).getTipoTasa2());
            linea.setTipoImpuesto3(listaLineas.get(i).getTipoImpuesto3());
            linea.setImpuesto3(listaLineas.get(i).getImpuesto3());
            linea.setTipoFactor3(listaLineas.get(i).getTipoFactor3());
            linea.setTipoTasa3(listaLineas.get(i).getTipoTasa3());
            linea.setTipoImpuesto4(listaLineas.get(i).getTipoImpuesto4());
            linea.setImpuesto4(listaLineas.get(i).getImpuesto4());
            linea.setTipoFactor4(listaLineas.get(i).getTipoFactor4());
            linea.setTipoTasa4(listaLineas.get(i).getTipoTasa4());
            linea.setImporteimpuesto(listaLineas.get(i).getImporteimpuesto());
            linea.setImporteImpuesto2(listaLineas.get(i).getImporteImpuesto2());
            linea.setImporteImpuesto3(listaLineas.get(i).getImporteImpuesto3());
            linea.setImporteImpuesto4(listaLineas.get(i).getImporteImpuesto4());
            linea.setCreadoPor(listaLineas.get(i).getCreadoPor());
            linea.setFechaCreacion(new Date());
            linea.setUltimaActualizacionPor(listaLineas.get(i).getUltimaActualizacionPor());
            linea.setUltimaFechaActualizacion(new Date());
            linea.setProductoId(listaLineas.get(i).getProductoId());
            linea.setNoPedimento(listaLineas.get(i).getNoPedimento());
            linea.setNoCuentaPredial(listaLineas.get(i).getNoCuentaPredial());
            linea.setPeligroso(listaLineas.get(i).getPeligroso());
            linea.setPesoUnitario(listaLineas.get(i).getPesoUnitario());
            cfdisLineas.add(linea);
        }
        listaImpuestosCfdis = localesDePlantilla(cfdiRelacionado, listaLineas, cfdisLineas);
        listaImpuestosCfdisXLinea = new ArrayList<>();
        cfdiRelacionado = null;
        facturasEncontradas = null;
        facturasFiltradas = null;
        listaCfdisRelacionados = new ArrayList<>(); // la relación es de aquella factura
    }

    public void limpiarBusqueda() {
        personas2 = null;
        cfdiRelacionado = null;
        facturasEncontradas = null;
        facturasFiltradas = null;
    }

    private String complementoSeleccionado;
    private String nombreAlumno;
    private String curp;
    private String nivelEducativo;
    private String autRVOE;
    private String rfcPago;
    private String cuentaPredial;
    private String seccionComplemento = "0";
    private RnGcDatosalumnoTbl alumno;

    public RnGcDatosalumnoTbl getAlumno() {
        return alumno;
    }

    public void setAlumno(RnGcDatosalumnoTbl alumno) {
        this.alumno = alumno;
    }

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public void setNombreAlumno(String nombreAlumno) {
        this.nombreAlumno = nombreAlumno;
    }

    public String getCurp() {
        return curp;
    }

    public void setCurp(String curp) {
        this.curp = curp;
    }

    public String getNivelEducativo() {
        return nivelEducativo;
    }

    public void setNivelEducativo(String nivelEducativo) {
        this.nivelEducativo = nivelEducativo;
    }

    public String getAutRVOE() {
        return autRVOE;
    }

    public void setAutRVOE(String autRVOE) {
        this.autRVOE = autRVOE;
    }

    public String getRfcPago() {
        return rfcPago;
    }

    public void setRfcPago(String rfcPago) {
        this.rfcPago = rfcPago;
    }

    public String getComplementoSeleccionado() {
        return complementoSeleccionado;
    }

    public void setComplementoSeleccionado(String complementoSeleccionado) {
        this.complementoSeleccionado = complementoSeleccionado;
    }

    /** Abre la sección del complemento elegido, en el orden de la pantalla. */
    public void onComplementoChange() {
        if ("arrendamiento".equals(complementoSeleccionado)) {
            seccionComplemento = "1";
        } else if ("mantenimiento".equals(complementoSeleccionado)) {
            seccionComplemento = "2";
        } else {
            seccionComplemento = "0";
        }
    }

    public void confirmarComplemento() {
        //System.out.println("Complemento guardado");
        complementoSeleccionado = "";
    }

    /** Sección abierta de la ventana de complementos; PrimeFaces la lee y la escribe como texto. */
    public String getSeccionComplemento() {
        return seccionComplemento;
    }

    public void setSeccionComplemento(String seccionComplemento) {
        this.seccionComplemento = seccionComplemento;
    }

    public String getCuentaPredial() {
        return cuentaPredial;
    }

    public void setCuentaPredial(String cuentaPredial) {
        this.cuentaPredial = cuentaPredial;
    }

    public void asignarAlumno() {
        nombreAlumno = alumno.getNombre();
        curp = alumno.getCurp();
        nivelEducativo = alumno.getNivelEducativo();
        autRVOE = alumno.getAutRVOE();
        rfcPago = alumno.getRfcPago();
    }
}
