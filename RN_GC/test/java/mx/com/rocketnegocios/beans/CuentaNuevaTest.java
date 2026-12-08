package mx.com.rocketnegocios.beans;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.testng.annotations.Test;

/**
 * Alta de cuentas: la cuenta que se registra sola queda como «Matriz» (el tipo que pide Usuarios >
 * Editar y que sale en el lugar de expedición), y los formularios de usuarios ya no piden la
 * contraseña del e-mail. Tampoco llevan comentarios HTML: dentro de un {@code p:panelGrid} Facelets
 * pinta el comentario como una celda y recorre cada etiqueta junto al campo que no es.
 */
public class CuentaNuevaTest {

    @Test
    public void laCuentaRegistradaQuedaComoMatriz() {
        RnGcUsuariosTbl cuenta = RegistroPublicoController.cuentaNueva("a@b.mx", "XAXX010101000", "Nombre", 64000,
                "CONTRIBUYENTE", "cifrada");
        assertEquals(cuenta.getProveedorId(), "Matriz");
        assertEquals(cuenta.getTipoUsuario(), "CO");
        assertEquals(cuenta.getUsuarioClave(), "a@b.mx");
        assertEquals(cuenta.getEmail(), "a@b.mx");
        assertEquals(cuenta.getContrasenia(), "cifrada");
        assertEquals(cuenta.getEstado(), "A");
    }

    @Test
    public void elDespachoTambienQuedaComoMatriz() {
        RnGcUsuariosTbl cuenta = RegistroPublicoController.cuentaNueva("d@b.mx", "XAXX010101000", "Despacho", 64000,
                "DESPACHO", "cifrada");
        assertEquals(cuenta.getProveedorId(), "Matriz");
        assertEquals(cuenta.getTipoUsuario(), "DE");
    }

    @Test
    public void losFormulariosDeUsuariosNoPidenLaContraseniaDelEmail() throws Exception {
        for (String forma : new String[]{"Create", "Edit"}) {
            String xhtml = new String(Files.readAllBytes(Paths.get("RN_GC/web/serv/rnGcUsuariosTbl/" + forma + ".xhtml")),
                    StandardCharsets.UTF_8);
            assertFalse(xhtml.contains("passwordEmail"), forma + ".xhtml todavía pide la contraseña del e-mail");
        }
    }

    @Test
    public void losFormulariosDeUsuariosNoTienenComentariosQueRecorranLasCeldas() throws Exception {
        for (String forma : new String[]{"Create", "Edit"}) {
            String xhtml = new String(Files.readAllBytes(Paths.get("RN_GC/web/serv/rnGcUsuariosTbl/" + forma + ".xhtml")),
                    StandardCharsets.UTF_8);
            assertFalse(xhtml.contains("<!--"), forma + ".xhtml tiene un comentario HTML dentro del formulario");
        }
    }
}
