package mx.com.rocketnegocios.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.faces.application.Application;
import javax.faces.application.FacesMessage;
import javax.faces.component.UIViewRoot;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.faces.context.ResponseStream;
import javax.faces.context.ResponseWriter;
import javax.faces.render.RenderKit;

import mx.com.rocketnegocios.beans.RnGcCertificadosTblFacade;
import mx.com.rocketnegocios.entities.RnGcCertificadosTbl;
import org.primefaces.component.fileupload.FileUpload;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.UploadedFile;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Diálogos de alta y edición de certificados (FIEL y CSD): si un archivo se
 * rechaza se debe ver el motivo, y cancelar no debe validar el formulario.
 */
public class DialogosCertificadosTest {

    @DataProvider
    public Object[][] dialogos() {
        return new Object[][]{{"Create"}, {"Edit"}};
    }

    @Test(dataProvider = "dialogos")
    public void laSubidaMuestraElMotivoDelRechazo(String dialogo) throws IOException {
        String subida = etiqueta(dialogo, "<p:fileUpload\\b[^>]*>");
        assertTrue(Arrays.asList(atributo(subida, "update").split("[ ,]+")).contains("archivosInfo"), subida);
        String info = etiqueta(dialogo, "(?s)<p:panelGrid id=\"archivosInfo\".*?</p:panelGrid>");
        assertTrue(info.contains("value=\"#{rnGcCertificadosTblController.avisoCer}\""), info);
        assertTrue(info.contains("value=\"#{rnGcCertificadosTblController.avisoKey}\""), info);
    }

    @Test
    public void unCerYaRegistradoSeRechazaConSuMotivoAunqueElKeySeCargueDespues() throws Exception {
        RnGcCertificadosTbl registrado = new RnGcCertificadosTbl();
        registrado.setId(7);
        RnGcCertificadosTblController controller = controlador(registrado);

        controller.fileUpload(evento("csd.cer", cerDePrueba()));
        controller.fileUpload(evento("csd.key", new byte[]{0x30, 0x01}));

        assertNull(controller.getNombreArchivoCer());
        assertTrue(controller.getAvisoCer().startsWith("csd.cer no se cargó: el certificado "), controller.getAvisoCer());
        assertTrue(controller.getAvisoCer().endsWith(" ya está registrado"), controller.getAvisoCer());
        assertNull(controller.getSelected().getCertificadoSelloDigital(), "no debe quedar el .cer rechazado");
        assertEquals(controller.getNombreArchivoKey(), "csd.key");
        assertNull(controller.getAvisoKey());
    }

    @Test
    public void unCerNuevoSeCargaYQuitaElAvisoAnterior() throws Exception {
        RnGcCertificadosTblController controller = controlador(null);

        controller.fileUpload(evento("malo.cer", "no es un certificado".getBytes(StandardCharsets.UTF_8)));
        assertEquals(controller.getAvisoCer(), "malo.cer no se cargó: no es un certificado X.509 válido");

        controller.fileUpload(evento("csd.cer", cerDePrueba()));
        assertNull(controller.getAvisoCer());
        assertEquals(controller.getNombreArchivoCer(), "csd.cer");
        assertEquals(controller.getSelected().getCertificadoSelloDigital(), cerDePrueba());
    }

    @Test
    public void unKeyInvalidoSeRechazaConSuMotivo() throws Exception {
        RnGcCertificadosTblController controller = controlador(null);

        controller.fileUpload(evento("malo.key", new byte[]{0x01}));

        assertNull(controller.getNombreArchivoKey());
        assertNull(controller.getSelected().getLlavePrivada());
        assertEquals(controller.getAvisoKey(), "malo.key no se cargó: no es una llave privada válida");
    }

    /** Sin .cer no hay tipo que determinar: al guardar se dice por qué falta el archivo. */
    @Test
    public void guardarConElCerRechazadoRepiteElMotivoDelRechazo() throws Exception {
        RnGcCertificadosTbl registrado = new RnGcCertificadosTbl();
        registrado.setId(7);
        RnGcCertificadosTblController controller = controlador(registrado);
        controller.fileUpload(evento("fiel.cer", cerDePrueba()));
        controller.fileUpload(evento("fiel.key", new byte[]{0x30, 0x01}));

        assertEquals(mensajesAlGuardar(controller), Arrays.asList(controller.getAvisoCer()));
    }

    @Test
    public void guardarSinElegirArchivosDiceCualFalta() throws Exception {
        RnGcCertificadosTblController controller = controlador(null);
        assertEquals(mensajesAlGuardar(controller), Arrays.asList("Falta cargar el archivo .cer"));

        controller.fileUpload(evento("fiel.cer", cerDePrueba()));
        assertEquals(mensajesAlGuardar(controller), Arrays.asList("Falta cargar el archivo .key"));
    }

    @Test
    public void guardarConLosDosArchivosSigueValidandoLaContrasenia() throws Exception {
        RnGcCertificadosTblController controller = controlador(null);
        controller.fileUpload(evento("fiel.cer", cerDePrueba()));
        controller.fileUpload(evento("fiel.key", new byte[]{0x30, 0x01}));
        controller.getSelected().setContraseniaLlavePrivada("incorrecta");

        assertEquals(mensajesAlGuardar(controller), Arrays.asList("La contraseña de la llave privada es incorrecta"));
    }

    /** En paralelo, la respuesta de un archivo puede pisar en pantalla la del otro. */
    @Test(dataProvider = "dialogos")
    public void elCerYElKeySeSubenUnoTrasOtro(String dialogo) throws IOException {
        assertEquals(atributo(etiqueta(dialogo, "<p:fileUpload\\b[^>]*>"), "sequential"), "true");
    }

    @Test(dataProvider = "dialogos")
    public void cancelarSoloCierraElDialogo(String dialogo) throws IOException {
        String cancelar = etiqueta(dialogo, "<p:commandButton\\b[^>]*bundle\\.Cancel[^>]*>");
        assertEquals(atributo(cancelar, "type"), "button");
        assertEquals(atributo(cancelar, "onclick"), "PF('RnGcCertificadosTbl" + dialogo + "Dialog').hide()");
    }

    private static RnGcCertificadosTblController controlador(RnGcCertificadosTbl registrado) throws Exception {
        RnGcCertificadosTblController controller = new RnGcCertificadosTblController();
        Field facade = RnGcCertificadosTblController.class.getDeclaredField("ejbFacade");
        facade.setAccessible(true);
        facade.set(controller, new RnGcCertificadosTblFacade() {
            @Override
            public RnGcCertificadosTbl obtenerPorNumeroCertificado(String numeroCertificado) {
                return registrado;
            }
        });
        controller.setSelected(new RnGcCertificadosTbl());
        return controller;
    }

    /** Pulsa Guardar en el alta y devuelve los mensajes que vería el usuario. */
    private static List<String> mensajesAlGuardar(RnGcCertificadosTblController controller) {
        ContextoConMensajes contexto = new ContextoConMensajes();
        contexto.activar();
        try {
            controller.create();
        } finally {
            contexto.release();
        }
        return contexto.textos;
    }

    /** FacesContext mínimo: solo guarda los mensajes. */
    private static class ContextoConMensajes extends FacesContext {

        private final List<String> textos = new ArrayList<>();

        void activar() {
            setCurrentInstance(this);
        }

        @Override
        public void addMessage(String clientId, FacesMessage mensaje) {
            textos.add(mensaje.getSummary());
        }

        @Override
        public void release() {
            setCurrentInstance(null);
        }

        @Override public Application getApplication() { return null; }
        @Override public Iterator<String> getClientIdsWithMessages() { return null; }
        @Override public ExternalContext getExternalContext() { return null; }
        @Override public FacesMessage.Severity getMaximumSeverity() { return null; }
        @Override public Iterator<FacesMessage> getMessages() { return null; }
        @Override public Iterator<FacesMessage> getMessages(String clientId) { return null; }
        @Override public RenderKit getRenderKit() { return null; }
        @Override public boolean getRenderResponse() { return false; }
        @Override public boolean getResponseComplete() { return false; }
        @Override public ResponseStream getResponseStream() { return null; }
        @Override public void setResponseStream(ResponseStream salida) { }
        @Override public ResponseWriter getResponseWriter() { return null; }
        @Override public void setResponseWriter(ResponseWriter salida) { }
        @Override public UIViewRoot getViewRoot() { return null; }
        @Override public void setViewRoot(UIViewRoot raiz) { }
        @Override public void renderResponse() { }
        @Override public void responseComplete() { }
    }

    private static FileUploadEvent evento(String nombre, byte[] contenido) {
        UploadedFile archivo = (UploadedFile) Proxy.newProxyInstance(UploadedFile.class.getClassLoader(),
                new Class<?>[]{UploadedFile.class}, (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "getFileName":
                            return nombre;
                        case "getInputstream":
                            return new ByteArrayInputStream(contenido);
                        default:
                            throw new UnsupportedOperationException(metodo.getName());
                    }
                });
        return new FileUploadEvent(new FileUpload(), archivo);
    }

    private static byte[] cerDePrueba() throws IOException {
        return Files.readAllBytes(Paths.get("RN_GC/web/resources/Archivos/CSD_EWE1709045U0.cer"));
    }

    private static String etiqueta(String dialogo, String patron) throws IOException {
        String vista = new String(Files.readAllBytes(
                Paths.get("RN_GC/web/serv/rnGcCertificadosTbl/" + dialogo + ".xhtml")), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile(patron).matcher(vista);
        assertTrue(m.find(), "no se encontró " + patron + " en " + dialogo);
        return m.group();
    }

    private static String atributo(String etiqueta, String nombre) {
        Matcher m = Pattern.compile("\\b" + nombre + "=\"([^\"]*)\"").matcher(etiqueta);
        return m.find() ? m.group(1) : "";
    }
}
